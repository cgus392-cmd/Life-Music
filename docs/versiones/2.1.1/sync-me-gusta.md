# Blindaje de los «me gusta» con YouTube Music · análisis (14-11-2026)

Pedido de CG el 14-11: los «me gusta» tardan o nunca llegan, aparecen y al volver a entrar ya no están, y en «Tus me gusta» salen arriba canciones viejísimas en lugar de las que se marcaron en la app. Análisis hecho antes de tocar código (regla de plan por bloques).

## Cómo funciona hoy

1. **Al tocar el corazón**, la app marca la canción en su base y manda el «me gusta» a YouTube **dos veces en paralelo**:
   - `SongEntity.toggleLike()` lanza `YouTube.likeVideo` suelto;
   - además, `SyncUtils.likeSong`.
2. **Al abrir «Tus me gusta»**, siempre, y al abrir la app, cada cierto tiempo, se baja la lista «LM» de YouTube con `YouTube.playlist("LM").completed()`. Con esa lista:
   - se quitan de la app las que estaban en la foto anterior y ya no vienen (`EspejoDeSync`, 2.0.2);
   - se vuelven a marcar las que vienen de YouTube y en la app no estaban marcadas, con fecha `ahora − posición` en segundos.

## Las cinco fallas

| # | Falla | Qué ve la persona |
|---|---|---|
| 1 | **Los envíos fallan en silencio.** `YouTube.likeVideo` devuelve un `Result` (usa `runCatching`). El `withRetry` de SyncUtils lo toma como éxito aunque adentro haya un error, así que no anota nada ni avisa. *Corrección del 14-11:* sí hay reintentos parciales. InnerTube reintenta 3 veces los errores de red, pero no un rechazo 401/403, y la siguiente sincronización vuelve a subir un «me gusta» que no estaba en la foto anterior. Un «ya no me gusta» fallido no se reintenta nunca. | El «me gusta» puede no llegar a YouTube Music sin aviso. |
| 2 | **YouTube tarda en reflejar los cambios y la app le cree al instante.** La lista «LM» de YouTube se demora minutos y a veces una respuesta trae la canción y la siguiente no. La sincronización pisa lo que la persona acaba de hacer: | |
| | — si quitaste un «me gusta» y YouTube todavía lo lista, la app lo vuelve a poner; | «Lo quité y volvió». |
| | — si una respuesta llega sin una canción que la foto anterior sí traía, la app lo quita. | «Apareció y al volver a entrar ya no estaba». |
| 3 | **Una lista a medias cuenta como completa.** `completed()` corta en silencio si falla una página de continuación y devuelve lo que lleve. La protección de 2.0.2 solo frena si llega menos de la mitad. Si llegan 300 de 400, se quitan los «me gusta» de las 100 que faltaron. | Se pierden «me gusta» en bloque. |
| 4 | **Las fechas se reescriben.** Cada canción que vuelve a quedar marcada desde YouTube recibe fecha `ahora − posición`, aunque sea un «me gusta» de hace años. Con el orden «Fecha añadida» quedan encima de lo que se marcó en la app. | «Me salen las viejísimas y no las nuevas». |
| 5 | **Se sincroniza demasiado.** Cada vez que se abre «Tus me gusta» hay una sincronización completa, y cada una es otra oportunidad para las fallas 2 y 3. | Inestable: a veces bien, a veces no. |

## Qué está probado y qué no (14-11, pedido de CG)

**Confirmado leyendo el código**, con el archivo y la línea de cada caso:
- `YouTube.kt:1127` `likeVideo` es `runCatching`. `SyncUtils.kt:399-403` lo envuelve en un `withRetry` que nunca ve la excepción. `InnerTube.kt:67` usa `expectSuccess = true`, así que un 401 o 403 queda dentro del `Result`.
- `SyncUtils.kt:429-432` y `:1122`: quita el «me gusta» si estaba en la foto anterior y no viene ahora.
- `SyncUtils.kt:455-463`: vuelve a marcar, con fecha `ahora − posición`, todo lo que YouTube trae y en la app no está marcado.
- `innertube/utils/Utils.kt:25`: si falla una página, corta y devuelve lo que lleve como éxito.
- `SyncUtils.kt:1120`: solo se frena con menos de la mitad.
- `AutoPlaylistScreen.kt:211-222`: sincroniza cada vez que se abre la pantalla.
- `SongEntity.kt:62-70` y `SongMenu.kt:326-330`: cada «me gusta» se envía dos veces.

**Sin probar:**
- que en el teléfono de CG pase justo esto;
- que YouTube tarde minutos en reflejar los cambios. Es lo conocido de la API no oficial, pero no lo he medido.

Por eso el primer paso es el rastro `LifeMusicSync`: con él se confirma desde el teléfono, con datos, cuál de las fallas está pasando.

## Resultados de la tanda 0 (14-11, 21:46-22:00, S25 de CG, prueba.5)

**Confirmado con el registro:**
- **Al abrir la app se piden 4 sincronizaciones completas en 5 s.** Cada una se ejecuta entera, y la de «me gusta» tarda 38-46 s; buena parte de eso son pausas de 50 ms por canción.
  - Causa: `tryAutoSync` se llama desde `HomeViewModel.kt:666,684` y `LibraryViewModels.kt:301`, y el enfriamiento (`SyncUtils.kt:223`) solo se guarda al terminar.
  - Esta es la falla 6, nueva.
- **Los envíos de la cola tardan 2,5-3,4 minutos.** Esperan detrás de esas sincronizaciones: «La Rueda» se tocó a las 21:48:37 y su envío de la cola salió a las 21:51:58.
  - El envío suelto sí sale en 0,3-0,6 s y YouTube responde OK.
  - Si el suelto falla, el «me gusta» tarda minutos o se pierde al cerrar la app, porque la cola vive en memoria.
- **YouTube reflejó rápido.** Los «me gusta» nuevos aparecieron en la lista LM en segundos. El «ya no me gusta» de «Triste y Vacía» ya no venía en la siguiente sincronización.
  - En esta prueba no hubo quitadas ni remarcadas: 5 sincronizaciones con 0/0, y la app quedó igual a YouTube (648).
- **YouTube trae 648, pero la lista dice tener 721.** Faltan 73 «me gusta» que YouTube cuenta y no envía. Ninguna página falló: llegaron 7 páginas completas. Esas 73 nunca llegan a la app.
  - Hipótesis sin verificar: videos borrados, privados o bloqueados en la región, que YouTube cuenta pero no lista.

**No reproducido en esta prueba:**
- Lo de «apareció y luego ya no estaba».
- Las viejísimas arriba.

Las fallas 2, 3 y 4 siguen confirmadas en el código, pero hoy no se activaron. Para atraparlas, el rastro queda en las próximas pruebas: si a CG le vuelve a pasar, «revisa log» lo muestra con nombres y fechas.

## Blindaje propuesto, en tres bloques

### Bloque 1 · Que lo que haces en la app mande (lo más importante)
- **Bandeja de pendientes guardada en el teléfono.** Cada «me gusta» o «ya no me gusta» se anota (canción, valor, hora, intentos) y se envía **una sola vez**, mirando de verdad si YouTube respondió bien. Si falla, reintenta con espera creciente, también después de cerrar la app.
- **Ventana de respeto.** Mientras un cambio esté pendiente, y hasta 30 minutos después de confirmado, la sincronización **no toca esa canción**.
- Se quita el envío suelto de `toggleLike()`; queda un solo camino.

### Bloque 2 · Que la sincronización no rompa nada
- **Lista completa o nada.** Si falla cualquier página, esa sincronización no quita ni reescribe nada.
- **Quitar con doble confirmación.** Solo se quita un «me gusta» si falta en **dos sincronizaciones seguidas**, con unos minutos de diferencia, y la persona no lo tocó hace poco.
- **Fechas respetadas.**
  - Una canción que vuelve conserva su fecha de antes; la foto guarda también las fechas.
  - Las nuevas que vienen de YouTube se ubican según el orden de YouTube, sin pasar por encima de lo marcado en la app.

### Bloque 3 · Que se vea y se pueda revisar
- Sincronizar «Tus me gusta» como máximo cada 10 minutos al abrir la pantalla. Arrastrar hacia abajo fuerza la sincronización.
- **Una línea de estado sencilla** en «Tus me gusta», sin pastillas ni puntos:
  - «Sincronizado hace 2 min»;
  - «3 esperando subir a YouTube Music»;
  - «Tu sesión de YouTube venció: vuelve a entrar».
- **Rastro `LifeMusicSync` en el registro**, para diagnosticar desde el teléfono de quien reporte, como el de las pistas.

## Cómo probarlo

1. Marcar 5, quitar 2 y cerrar y abrir la pantalla varias veces: no cambia nada.
2. Modo avión al marcar: queda «esperando subir» y sube sola al volver la red.
3. Marcar desde YouTube Music web: aparece en la app en la siguiente sincronización, sin mover las demás.
4. Quitar desde la web: desaparece después de la doble confirmación.
5. Revisar en el registro que no haya envíos fallidos sin reintento.

Para CG: falta decidir si entra en la 2.1.1, antes del martes 17, o abre la 2.1.2.
