# Life Music 2.3.0 · Ficha técnica

**13-12-2026.** En ejecución. **14-12:** compilada y en pruebas en el S25 (2.3.0-prueba.16), sin commit.

Versión de la app: **43 / 2.3.0**. La de Car no se toca (3 / 0.3.0-prueba.1).

Orden acordado el 13-12:

| # | Función | Estado al 14-12 |
|---|---|---|
| 1 | Cambiar de canción con el volumen, pantalla apagada | Compilada |
| 2 | Esto no va conmigo | Compilada, con el gesto en la carátula de Gota y en los dos menús. Pruebas: 2 pasan |
| 3 | Editor de canción local | Compilado; el `.lrc` ya guarda sus tiempos. Pruebas: 4 pasan |
| 4 | Ficha de la canción | Hecha (A «La hoja»), probada por CG. Pruebas: 7 pasan |
| 5 | El pulso del año | Pantalla (2c-1) e imagen para compartir (2c-2) hechas y probadas por CG. Pruebas: 6 pasan |

**15-12 · Ajustes B «La portada por grupos»:** hecha (prueba.17). Arriba la cuenta con el tema (Sistema, Claro, Oscuro);
debajo «Cómo se ve» y «Cómo suena» con sus partes como botoncitos, y «Lo que escuchas», «Tu teléfono» y «La app».
Las descripciones y «Enlaces compatibles» ya salen en español. Pódcasts no entran.

**15-12 · Últimos pendientes (prueba.18):**
- **Un solo menú de la cuenta también sin Aurora.** La barra clásica abría la hoja vieja en inglés (`SettingDialoge`);
  ahora abre `MenuDeLaCuenta`, el mismo de Aurora, con la tarjeta del pulso. El archivo `SettingDialoge.kt` quedó sin
  uso.
- **Las comillas de «Tus me gusta».** El teléfono de CG está en **español de EE. UU.** (`es-US`), y `values-es-rUS`
  manda sobre `values-es`. Allí `liked` decía `Tus "me gusta"`; ahora dice «Tus me gusta», como en la Biblioteca, y las
  demás comillas rectas de ese idioma pasaron a «». Revisado: ningún texto de `es-rUS` tapa los nuevos.
- **El «Source error» (ERROR 7) del 14-12:** no se repitió en el registro del 15-12. Sin verificar la causa.

### 14-12 · Los 4 parches de estabilidad de Echo

| Parche | Qué arregla | Aquí |
|---|---|---|
| `1690396c` (#926) | La app se cerraba si la red se caía en un hilo de fondo | **Portado** en `CrashHandler.kt` |
| `eb06f492` (#966) | ANR al tocar play en el audífono, el Bluetooth o el carro con la app sin sonar | **Portado**: `LifeMediaButtonReceiver.kt` y `MusicService.puedeAtenderBotonDeMusica`. La parte de la duración no aplica: aquí no existe `PlaybackCutoffGuard` |
| `d4b1f6c4` (#974) | Al cambiar la calidad, lo ya guardado seguía en la calidad vieja | **Portado a nuestra manera** (`marcarCalidadDelCache`, porque aquí no hay `claimPlayerCache`). Pruebas: 3 pasan. `bypassCacheForQualityChange` nunca se llenaba |
| `65201cb9` (#975) | Echo cambió a «parar la música al cerrar la app» de fábrica | **No aplica**: aquí el ajuste y el código dicen lo mismo (apagado), y seguir sonando es a propósito |

Diseño dentro de la app: Material You Expressive. No se pidieron maquetas nuevas para la ficha ni para el pulso.

## 1. Cambiar de canción con el volumen

Adaptado de Echo `ScreenOffVolumeKeyController` (commit `a35b079e`).

- Apagado de fábrica. Interruptor en Reproductor y audio.
- El texto avisa que, mientras está prendido, el botón de silencio deja de funcionar.
- Pantalla apagada y música sonando: mantener volumen + = siguiente, volumen − = anterior. Un toque corto sigue siendo volumen.
- No toma el mando con Bluetooth, en el carro, o si hay un teclado con tecla de silencio.
- Prueba: `ControlesPantallaApagadaTest`. No corrida.

## 2. Esto no va conmigo

- Desde el menú del reproductor se aparta la canción, el artista o el álbum, cada uno por su lado.
- Ajustes → Contenido los lista. Un toque los devuelve.
- Ni el Automix ni el Inicio (15-12) vuelven a poner lo apartado.
- **14-12 · El gesto:** mantener presionada la carátula de Gota la apaga con un velo oscuro de su misma forma; encima,
  dos botones de cristal: apartar la canción o al artista. Los dos pasan a la siguiente. Tocar fuera cancela. Vibra al
  abrirse y tiene acción de accesibilidad. No sale si eres invitado en «Escuchar juntos».
- **14-12 · Menú de Gota:** Grok lo había puesto solo en `PlayerMenu`; Gota usa `OldPlayerMenu`. Ya está en los dos.
- Prueba: `NoVaConmigoTest`, 2 pasan.

## 3. Editor de canción local

Solo si la canción está en el teléfono (`isLocal`). Sale en el menú de la canción, en la biblioteca.

- Cambia el título.
- Cambia el nombre del artista local. Si ese artista está en otras canciones locales, el nombre cambia en todas.
- Elige una portada. Si el enlace no es el de la carátula del teléfono, se usa como funda.
- Pega una letra o un `.lrc`. **14-12:** con un `.lrc` se guardan los tiempos, escritos como los lee la app
  (`[mm:ss.cc]`), y la letra sale sincronizada; se van las etiquetas (`[ar:]`, `[ti:]`…) y las líneas sin texto.
  Con letra normal quedan las líneas, como antes. El regex lleva `\]` escapado (ICU).
- Prueba: `EditorDeCancionLocalTest`. No corrida.

## 4. Ficha de la canción

En el menú del reproductor y en Detalles. Colores de Material You.

- Lee la descripción oficial: Interpreta, Compuso, Produjo, Sello, Salió el.
- Si no hay créditos, dice «Esta canción no trae créditos» y no inventa.
- La historia sale de Wikipedia, primero en español y luego en inglés, con la fuente y CC BY-SA.
- No aplica a un archivo del teléfono.
- Prueba: `FichaDeCancionTest`. No corrida.

## 5. El pulso del año

Arriba en Estadísticas. Doce barras, una por mes, con el color de la app. Al tocar un mes sale la canción que más sonó. «Compartir esta frase» abre el compartir del teléfono: no sube nada por su cuenta.

- Prueba: `PulsoDelAnioTest`. No corrida.
- No es una imagen dibujada para redes. Es la frase del mes.

## Ideas anotadas (sin código hasta que CG lo pida)

- **14-12 · De dónde viene el Canvas (idea de CG).** Algo mínimo que diga «Canvas de Spotify» o «Canvas de Apple
  Music», según de dónde salió el video. Propuesta: una línea en la ficha de la canción o en Detalles, no encima del
  reproductor. Técnico: `buscarCanvas` (BusquedaDeCanvas.kt) y la búsqueda de Thumbnail.kt ya saben qué fuente
  respondió; falta guardarlo junto al `CanvasArtwork` y mostrarlo.
- **14-12 · Para la 2.4 (propuesta):** mejorar «Crear desde tu gusto» (ver el Taste Mix / LocalTasteEngine de Echo,
  idea #14), Audio Lab (reverb, 8D, Signal Path, idea #7) y averiguar por qué Apple no da video de álbum.
- **14-12 · El Mix de Echo pasa a la 2.5 en adelante** (decisión de CG). Plan guardado en
  `docs/planeacion/2026-12-14-mix-y-canvas-de-echo.md`.

## 5b. La pantalla del pulso (bloque 2c) · PROPUESTA, espera el sí de CG

Decisión del 13-12: sin maquetas nuevas, con Material You, y la estructura se aprueba antes del código. La idea es la
del 10-12, «El pulso de tu año», y no las 18 diapositivas del Wrapped de Echo (unas 9.000 líneas).

Una sola pantalla que se baja con el dedo, abierta desde la tarjeta del aro («Ver mi pulso»):

1. **Arriba:** «Tu pulso de 2026» y cuánto escuchaste en el año, en horas.
2. **La línea del pulso:** los 12 meses como un latido, más alto o más bajo según lo escuchado. Se dibuja una vez.
   Al tocar un mes sale la canción que más sonó ese mes, con su carátula y un botón para ponerla.
3. **Tu canción del año:** la carátula grande, cuántas veces sonó y el botón para ponerla.
4. **Tus 5 artistas y tus 5 canciones** del año.
5. **Un dato tuyo, en una frase:** a qué hora del día escuchas más, por ejemplo «Eres de noche». Es la idea del
   «Sound Status» de Echo, a nuestra manera.
6. **Compartir:** una imagen de 1080×1920, en claro y en oscuro, con el logo de CG LABS. Sale por el compartir del
   teléfono. Nada sube solo.

Datos: el historial del teléfono, que es lo mismo que usa Estadísticas (`StatsScreen.kt`, fusionar antes de
agregar). Las doce barras de Grok (`PulsoDelAnioBarra.kt`) se vuelven la línea del punto 2.

Bloques: 2c-1, la pantalla con los puntos 1 a 5; 2c-2, la imagen para compartir.

## 15-12 · Recomendaciones del Inicio y radio (prueba.19 a .22)

Análisis y evidencia: `docs/investigacion/2026-12-15-recomendaciones-echo.md`. CG aprobó los cuatro bloques en orden.

| Bloque | Qué hace | Archivos | Estado |
|---|---|---|---|
| 1 · Carrusel | 20 canciones de lo reciente, la biblioteca con la cuenta, y lo nuevo; una tarjeta grande que avanza cada 5 s | `contenido/CarruselDeInicio.kt`, `HomeViewModel.kt`, `HomeScreen.kt`, `DatabaseDao.kt` | Probado por CG (prueba.19) |
| 2 · Speed dial y aleatorio | Semillas al azar entre lo escuchado; una conocida y una relacionada por turnos; el aleatorio saca sobre todo de lo nuevo | `contenido/VariedadDeInicio.kt`, `quickPicksVariadas` | Probado por CG (prueba.20) |
| 3 · Radio sin repetidas | Filtro entre páginas, protección de la página repetida, salto de páginas sin nada nuevo | `playback/queues/PaginasDeRadio.kt`, `YouTubeQueue.kt`, `MusicService.kt` | Probado por CG (prueba.21) |
| 4 · Orden del Inicio | Carrusel y Speed dial, tres secciones de YouTube Music, las tuyas, y el resto de YouTube Music; «Esto no va conmigo» en todo el Inicio | `ui/screens/OrdenDelInicio.kt`, `contenido/SeccionesDeInicio.kt`, `contenido/NoVaConmigo.kt`, `innertube/pages/HomePage.kt` | Escrito, 18 pruebas; falta CG (prueba.22) |

- **Un solo HomeViewModel:** la barra de arriba, el Inicio y los ajustes de la cuenta creaban uno cada uno, y cada uno
  cargaba todo. Ahora los tres usan el de la actividad.
- **Página pedida dos veces (confirmado leyendo el código):** con 5 canciones o menos por delante, cada salto pedía la
  página siguiente sin mirar si ya venía una en camino, y sus canciones quedaban repetidas. También podían caer en la
  cola nueva las canciones de la anterior. Ahora hay una sola carga, atada a su cola.
- **Un corte de red ya no acaba la radio:** antes, tras tres fallas, la cola se quedaba sin página siguiente para siempre.
- **Sin hacer:** una radio que se guarda al cerrar la app vuelve como lista fija (`QueueExt.kt`, `toQueue`) y se acaba.
  Echo lo resuelve con `extendQueueWithRelated`.
- **Secciones que se perdían (confirmado con una respuesta real del 15-12):** YouTube Music manda algunas secciones en
  lista («Mixes de canciones», «Selecciones rápidas») y la app las descartaba enteras, porque solo leía las tarjetas.
  El recorte de esa respuesta quedó como prueba en `innertube/src/test/resources/inicio/`.
- **Artista sin enlace:** en esas listas, leer la fila como en la búsqueda pondría «32 M reproducciones» como artista.
  Echo lo lee así; aquí queda corregido y con prueba.
- **No salen** «Volver a escuchar», las estaciones en vivo ni los episodios de pódcast. «Volver a escuchar» se reconoce
  por el nombre de la cuenta encima del título; falta confirmarlo con una cuenta real (**probable**).
- **«Parecido a…»** pasa de hasta nueve filas a dos, como en Echo. Las demás siguen alimentando el carrusel y el
  aleatorio.
- **Con una píldora elegida** (Relax, Energía…) se ve solo su página, y al refrescar se refresca esa página.
- **«Ocultar videos»** no reconocía los videos del Inicio de YouTube Music; ahora sí.
- «Cambiar el orden del Inicio» solo mueve las secciones propias, y ya está en español.
- **Sin hacer:** «Esto no va conmigo» se marca solo desde el reproductor, no desde los menús del Inicio. La radio ya lo
  respeta (prueba.23, abajo).

## 15-12 · Audio Lab (entra en la 2.3.0 por decisión de CG)

La 2.3.0 es la última del año. CG pidió el Audio Lab de Echo, mejorado a nuestro estilo, con la ecualización como centro.

**Lo que ya hay aquí, leído en el código:** ecualizador de 10 bandas, sonido envolvente propio (amplitud, crossfeed y
sala, `SurroundAudioProcessor`), karaoke y medidor de nivel. Está repartido entre el menú del reproductor y Ajustes.

**Fallas encontradas (confirmadas leyendo el código, falta oírlas):**
- El ecualizador sube bandas sin dejar margen (`preamp = 0.0`, `AxionEqViewModel.kt`) y recorta de golpe
  (`coerceIn`, `CustomEqualizerAudioProcessor.kt`): con los graves arriba puede distorsionar.
- El número de cada banda está mal: muestra `valor / 10` y lo que suena es `valor / 50`. Con +12 dB dice «60,0»
  (`AxionEqScreen.kt:541`).
- Dos grupos de ajustes listos se llaman «Dolby Atmos» y «Dirac Audio». Son marcas ajenas y los ajustes son nuestros.

| Bloque | Qué | De dónde |
|---|---|---|
| 1 · Motor | Limitador de picos y cambio suave entre ajustes en el ecualizador; órbita 8D y dos salas más dentro de nuestro envolvente | Echo `PeakLimiter`, `CustomEqualizerAudioProcessor`, `SpatialReverbAudioProcessor` |
| 2 · Pantalla | «Audio Lab»: el camino del sonido con las etapas de verdad, el ecualizador, la sala y el 8D en un solo lugar; nuestro: mantener presionado para oír el original | Echo `AudioLabScreen` |
| 3 · Tus audífonos | Buscar el modelo y aplicar su corrección (AutoEq) | Echo `AutoEqBottomSheet` y `autoeq_index.json` |

No entra: salida directa a DAC USB, velocidad variable ni el motor en Rust.

**Estado (15-12):**
- **Bloque 1 · Motor: hecho, falta oírlo.** Limitador de 5 ms y fundido de 30 ms (Echo, con su cabecera GPL); margen
  automático propio según la curva (`margenDb`); 8D con sombra al pasar por detrás; espacios Placa y Catedral; freno
  de picos en el envolvente. Pruebas: ecualizador 10, servicio 3, envolvente 13, todas pasan.
- **Mover una banda ya no salta en la canción.** `MusicService` hacía `seekTo` al mismo punto con cada cambio.
- **Bloque 2 · Pantalla: hecha y probada por CG el 15-12 («todo funciona»).** Ruta `settings/audio_lab`. El envolvente se mudó allí
  desde Ajustes y el menú del reproductor abre Audio Lab. Mantener presionado quita ecualizador, envolvente, 8D y
  karaoke sin borrar nada.
- El ecualizador quedó en español y los números de las bandas, corregidos (±12 dB). Fuera los nombres Dolby y Dirac.
- **Bloque 3 · Tus audífonos: sin hacer.** Por ahora se abre un archivo con el ajuste. Buscar el modelo en línea
  consulta a GitHub y necesita su línea en la política de privacidad, con el sí de CG.

**Canvas: qué pide cuenta y qué no (15-12, registro del S25, confirmado).**
- **Spotify sin cuenta: no los entrega.** «NUEVAYoL» con la cuenta de CG, 17:31: «Canvas encontrado». La misma canción sin
  cuenta, 18:04: el permiso anónimo entra, la búsqueda encuentra la canción y Spotify contesta sin Canvas.
- **Apple Music sin cuenta: sí, cuando el álbum lo tiene.** «NO ME QUIERO CASAR», 18:02: «found editorialVideo». El álbum
  de «NUEVAYoL» respondió sin video.
- Muchas canciones no tienen Canvas ni con cuenta («Tu Cariñito», «OJITOS ROJOS», «El Aguinaldo»).
- **Idea para enero:** un Canvas propio, hecho con la carátula, para cuando no hay video. Sin cuenta y para todas.

## 15-12 · La radio respeta «Esto no va conmigo» (prueba.23)

Pedido de CG. Se filtra la primera página y las siguientes; si una página se queda sin nada pide otra, hasta tres. Al
apartar algo con la radio sonando, sale de lo que sigue. No toca la canción que pusiste ni el álbum que elegiste. CG,
15-12: «todo funciona». Límite: Nova todavía no respeta la lista.

## 15-12 · Gota: lenta en gama media y fuera al mezclar

**Reporte** de un usuario, por medio de CG: Redmi Note 14 4G, 6 GB, 8 núcleos. Gota va muy lenta.

**Causa, confirmada en el código:** sin clase de rendimiento declarada, `aguante` mira memoria y núcleos y da 0,52 =
medio. En medio el agua se pinta con el shader AGSL en cada cuadro, y los golpes la mantienen viva toda la canción, al
ritmo de la pantalla. La versión de 8 GB del mismo teléfono habría salido **completo**. No se reprodujo: no tenemos ese
teléfono.

**Cambio** (`NivelGota.kt`, `EstadoGota.kt`):
- Sin clase declarada: menos de 6,5 GB, ligero (sin shader); menos de 10 GB, medio como mucho; el resto, como la app.
- `VigiaDeCuadros` cuenta los cuadros de más de 24 ms con Gota a la vista. Dos tandas de 40 con una cuarta parte tarde
  bajan un nivel, que se recuerda hasta la próxima versión.
- Gota obedece el calor y el ahorro de batería, como el resto de la app.
- En medio, el agua va a 60 cuadros aunque la pantalla sea de 120.

**«Mezclar» sacaba a Gota:** `gotaActiva` exigía `!mezclandoAhora`. Ahora la mezcla vive en Gota (`MezclaGota.kt`): el
tocadiscos en el lugar de la carátula, las ondas en el de los botones (mismo alto, nada brinca) y «MIX» en la fila de
abajo, con la hoja de estilo y el ensayo en toque largo. El menú de Gota suma «Ver álbum» y «Recargar Canvas».

Pruebas: `NivelGotaTest`, 9 pasan. CG lo probó en el S25; en el Redmi Note 14 está sin verificar.

## 15-12 · Entrar a Spotify con Google, y Spotify en el recorrido

**Reporte de CG:** al entrar a Spotify con una cuenta de Google, Google responde que el navegador no es seguro. En Echo sí
deja.

**Diferencia con Echo, confirmada en el código** (su `SpotifyLoginWebView.kt`, arreglo #922 del 08-12):
- Nuestra hoja se presentaba como un Chrome 131 de Windows escrito a mano. Echo usa la versión real del WebView del
  teléfono, sin las marcas `; wv` y `Version/4.0`.
- Nuestra hoja mandaba el nombre de la app en `X-Requested-With`. Echo no lo manda.

**Cambio** (`SpotifyImportScreen.kt`): las dos cosas como en Echo, y el deslizamiento mueve la página y no la hoja. La
ayuda de «Crear contraseña en Spotify» se queda, por si Google vuelve a cerrar la puerta. **Probado por CG el 15-12** en el
emulador, con su cuenta de Google: la app nueva entra; la de pruebas del 14-12, con el código viejo, recibe «No puedes
acceder». También confirmado por CG en su S25 («sí sirve»).

**Lo que sacó esa prueba (corregido y probado en el emulador de 4 GB; CG: «funciona»):**
- **Canvas apagado sin remedio en gama baja.** `ModoLigero` lo apaga la primera vez (menos de 4,5 GB o sin clase y con
  menos de 8 núcleos) y, desde el 27-10, el interruptor solo estaba en Estudio, que lo esconde si el teléfono «No da».
  Vuelve a Apariencia, y conectar Spotify lo prende en esos teléfonos.
- **Cambiar el ícono en el recorrido reiniciaba la bienvenida.** Android cierra la app al cambiar el ícono y el recorrido
  no quedaba anotado. Que se cierre es normal; ahora, al abrirla, sigue en la misma pantalla (`RecorridoPasoKey`).

**Recorrido:** pantalla nueva «Conecta tu Spotify», la segunda de siete, con el botón para conectar ahí mismo y sin
obligar. La ven las instalaciones nuevas y quien viene de la 1.x; quien ya hizo el recorrido se entera por «Lo nuevo».
