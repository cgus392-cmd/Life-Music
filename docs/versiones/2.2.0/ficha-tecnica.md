# Life Music 2.2.0 · Ficha técnica (fase 2 de 4)

**07-12-2026.** Borrador para que CG decida. **Sin código hasta su orden** (ciclo de versión en 4 fases: ideas → técnico → ejecución → pruebas).
Es una versión grande (x.y.0): la app empieza a hablar con nuestro servidor por su cuenta. Eso cambia la política
de datos y lo que dice en público lifemusic.app/privacidad.

## 1. Qué trae (4 funciones)

| # | Función | Para qué | Pedido de |
|---|---|---|---|
| 1 | **Canal de avisos** | CG escribe en la Sala y la app lo muestra (tarjeta en Inicio y notificación). Sin sacar APK | CG, 04-12 (tras el cambio de reglas del Aguinaldo) |
| 2 | **Reporte de fallas** | Cuando la app se cierra sola, el reporte llega a la Sala: con botón y también automático (si la persona lo permite) | Probadores 24-11; CG 04-12 |
| 3 | **Estadísticas de uso** | Tiempo de uso, teléfonos, versiones de Android y qué funciones se usan, para mejorar | CG 04-12 (encuesta en redes: 79 % de acuerdo) |
| 4 | **Registro en línea** | Quién usa la app, quién está en línea ahora y cómo la usa, con el nombre que cada persona escribió (si dice que sí) | CG 07-12 |
| 5 | **Optimización completa** | La gente reporta la app lenta: medir dónde (abrir, que suene, moverse entre pantallas) y arreglar con datos | CG 10-12 |

Las cuatro comparten la misma tubería (la app ↔ el servidor de la comunidad), la misma pantalla de permiso y un
solo cambio de política. Por eso van juntas.

## 2. Reglas que no se negocian

1. **Nada de terceros.** Ni Firebase, ni Crashlytics, ni Google Analytics. Todo va a nuestro servidor en
   Cloudflare. Cloudflare se nombra en la política como el proveedor que guarda, no como quien usa los datos.
2. **Permiso antes de enviar (Ley 1581).** Hay una pantalla, una sola vez tras actualizar, con dos interruptores
   **prendidos de entrada** (decisión de CG, 10-12: son datos de la app, sin datos personales, y la gente ya lo sabe
   por el comunicado): «Enviar fallos solos» y «Estadísticas de uso». Se apagan con un toque, ahí y en Ajustes →
   Privacidad. El del nombre (§6) también sale **prendido** (decisión de CG, 10-12: sirve para ver si alguien está
   vulnerando o alterando el uso de la app). La encuesta no reemplaza el sí de cada
   persona. El canal de avisos no necesita permiso, porque la app solo *lee*.
3. **Datos personales, solo con su propio sí.** De entrada no se manda nombre, correo, cuenta, canciones, búsquedas
   ni ubicación: la app se identifica con un número al azar de instalación, que la persona puede borrar. El nombre
   viaja solo si la persona prende «Aparecer con mi nombre» (§6). Nunca se toma el nombre ni el correo de la cuenta de
   Google/YouTube o de Spotify con que la persona inició sesión.
4. **Ver antes de mandar.** En Ajustes → Privacidad, «Ver qué se envía» muestra el paquete tal cual.
5. **Gratis y sin caídas.** Lección del 06-12: el cupo gratis de Cloudflare es de **toda la cuenta**, y una consulta
   repetida tumbó el concurso y la Sala. Nada que la app pida seguido toca la base sin caché.

## 3. Canal de avisos

**En la Sala (dueño):** una sección «Avisos» con:
- título (hasta 60 letras), texto (hasta 280), tipo (Novedad / Evento / Concurso / Actualización);
- un enlace opcional, que solo puede llevar a lifemusic.app o a una pantalla de la app;
- desde y hasta cuándo, a quién va (todos / quienes están en el concurso / desde cierta versión);
- «¿Notificar?» sí o no;
- **vista previa** de la tarjeta y la notificación antes de publicar, y «Retirar».

**En la app:**
- revisa al abrirse y en el mismo trabajo de fondo que ya busca actualizaciones (cada 6 horas);
- muestra una tarjeta arriba en Inicio, que se cierra con una X y no vuelve;
- manda una sola notificación por aviso, en un canal propio «Avisos de Life Music» que se puede silenciar.

**Textos remotos (de regalo):** el mismo paquete trae textos que el servidor puede cambiar sin APK. Por ejemplo, el
mensaje del tope de amigos, que hoy dice «No se pudo», y las reglas cortas del concurso.

**Servidor:**
- tabla `avisos` en la base del equipo, publicada desde la Sala;
- la app lee un JSON pequeño en `lifemusic.app/api/avisos`, servido con **caché de 5 minutos** en el borde de
  Cloudflare. Con miles de teléfonos, la base casi no se toca.

**Cómo quedó en la app (07-12, bloque 3):** `app/.../comunidad/AvisosApp.kt` y `TarjetaDeAviso.kt`.
- Lee `lifemusic.app/equipo/api/app/avisos` al ver Inicio (como mucho cada 15 min) y en **su propio** trabajo de fondo
  cada 6 h (`LectorDeAvisos`). No va en el comprobador de actualizaciones, porque ese se apaga con «Buscar
  actualizaciones» y se llevaría los avisos.
- Guarda el último paquete: sin red, la tarjeta y los textos remotos siguen.
- Filtra con su propio reloj (desde/hasta) y por «para»: todos, concurso (inscrito en el Aguinaldo) o desde:N.
  Vuelve a revisar el enlace: solo `pantalla:<nombre>` conocida o `https://lifemusic.app`.
- La tarjeta va arriba en Inicio, con el molde de la tarjeta de Bandas en vivo y la forma de la vista previa de la
  Sala. La X la cierra para siempre; si hay otro aviso, sale el siguiente. **El diseño final es de «Diseño y marca».**
- La notificación sale UNA vez por aviso, en el canal «Avisos de Life Music», solo desde el trabajo de fondo y solo
  con la app cerrada (si está abierta, el aviso ya está en Inicio). Como mucho 3 a la vez.
- «mixed-editor» lleva a la mesa si algo suena; si no, a la Biblioteca (el Mixed Editor no tiene pantalla propia).
- Textos remotos conectados: `aguinaldo-tope-amigos` (solo con el error `tope`), `aguinaldo-escucha`,
  `aguinaldo-saldo` y `aguinaldo-ya-cobras`. Sin texto en la Sala, sale el de siempre.
- Pruebas: `app/src/test/.../comunidad/AvisosTest.kt`. Para probar contra el servidor local, solo una compilación
  debug acepta `-PAVISOS_URL=…`.

## 4. Reporte de fallas

**Qué se manda:**
- el error con su pila, ya limpio (sin rutas de archivos, correos, cookies ni tokens). *Corrección 07-12:*
  `CrashActivity` hoy no limpia nada, solo copia el texto. La app limpiará antes de enviar y el servidor vuelve a
  limpiar todo lo que llega (`equipo/src/fallas.js`, `limpiarTexto`);
- versión de la app, modelo del teléfono, versión de Android y la última pantalla abierta;
- memoria libre y la hora.

**Cómo:**
- **Con botón:** «Enviar a CG LABS» en la ventana de cierre inesperado (`CrashActivity`, que hoy solo copia y
  comparte) y en Ajustes → Acerca de. Antes de enviar se ve el texto.
- **Automático:** si el interruptor está prendido, la próxima vez que la app abre manda el reporte guardado.

**Límites:** hasta 32 KB por reporte y 5 por teléfono al día. Se agrupan por «firma», así que el mismo error
repetido suma un contador en vez de llenar la tabla. Se borran a los 90 días.

**Cómo quedó el servidor (07-12, probado en local):**
- La app manda `POST lifemusic.app/equipo/api/app/fallas`. Se guarda en una base aparte, `lifemusic-uso`, que crea CG.
- Cupos: 5 reportes por teléfono al día, 20 por conexión (con huella, nunca la IP) y 1.500 en total al día. Así un
  error que tumbe la app en miles de teléfonos no se gasta el cupo de D1.
- La firma junta versión, tipo de error y los 4 primeros marcos. De cada grupo se guardan hasta 50 ejemplos; el
  resto solo suma al contador.
- Las pilas de la versión publicada vienen ofuscadas por R8. Se leen con el mapping de esa versión (retrace), que
  queda en el PC, nunca en el servidor. Por eso la firma es por versión.
- Cron diario a las 3 a. m.: borra lo de más de 90 días y los cupos viejos.

**En la Sala:** una sección «Fallas» con la lista agrupada (cuántas veces, en qué versiones y teléfonos), el
detalle y «Marcar resuelta en la x.y.z».

## 5. Estadísticas de uso

**Un paquete al día por teléfono**, solo si la persona lo permitió:
- minutos con la app abierta y minutos escuchando;
- cuántas veces se usó cada función: Mixed Editor, Bandas, transmitir al TV, letras, descargas, Gota, modo DJ…
- **qué se comparte, en números:** cuántas veces se compartió una canción, una lista o un enlace (nunca cuál);
- modelo del teléfono, versión de Android, versión de la app, idioma y país (el país lo da Cloudflare, sin GPS).

**Servidor:**
- base nueva `lifemusic-uso`, aparte, para poder borrarla o vaciarla sin tocar lo demás;
- una tarea diaria (Cron) resume el día en una tabla pequeña. La Sala lee solo el resumen;
- los paquetes crudos se borran a los 90 días. El resumen no tiene datos de nadie.

**En la Sala:** una sección «Uso de la app» con usuarios activos por día, versiones, teléfonos, funciones más usadas
y lo que se comparte.

**«Borrar mis datos»** en Ajustes → Privacidad: borra en el servidor todo lo de ese número de instalación y crea
uno nuevo.

## 6. Registro en línea (pedido de CG, 07-12)

CG quiere ver quién usa la app, quién está en línea y cómo la usa, con el nombre que cada persona escribió.

**Se puede, con una condición.** El nombre y la actividad de una persona son datos personales (Ley 1581). Van con un
interruptor propio que sale **prendido de entrada** (decisión de CG, 10-12) y se apaga con un toque.

**En la app.** La pantalla de permiso trae un tercer interruptor: «Aparecer con mi nombre en el registro de CG LABS».
- **Decisión de CG (10-12):** quien se inscribió en el Aguinaldo aparece con su **apodo** (no con su nombre), sin
  preguntarle. A quien nunca participó, la pantalla de permiso le pregunta el nombre.
- Sin ese sí, la persona sale como «Anónimo · 4F2A» si prendió Estadísticas, y si no, no sale.
- **Menores de edad:** el nombre de un menor requiere la autorización de su representante. En la primera versión,
  quien diga ser menor sale anónimo.
- En Ajustes → Privacidad: «Ver qué se envía», «Quitar mi nombre» y «Borrar mis datos».

**Qué se manda (la señal de vida).** Al abrir la app y cada 15 minutos mientras está abierta o sonando:
- número de instalación, nombre (solo con el sí);
- qué parte de la app se está usando: Inicio, reproductor, Mixed Editor, Bandas, TV…
- versión, modelo del teléfono, Android y país (este lo da Cloudflare).

Nunca la canción, la búsqueda ni la ubicación exacta.

**En la Sala: «Personas en la app».** **Solo la ve el dueño**; el equipo no, igual que las descargas.
- Arriba: en línea ahora (señal en los últimos 15 minutos), activas hoy y esta semana.
- La lista: nombre o «Anónimo», teléfono, versión, país, primera vez, última vez, minutos de hoy y de la semana, y lo
  que más usa.
- La ficha de cada persona: sus días y funciones, y «Borrar a esta persona» por si lo pide por correo.
- Filtros: en línea, hoy, semana, con nombre, versión.

**Servidor.**
- Una tabla `instalaciones` en `lifemusic-uso`, con una fila por teléfono. La señal actualiza esa misma fila, sin crear
  filas nuevas, y solo si pasaron 10 minutos desde la anterior.
- La Sala lee «en línea» con caché de 1 minuto.
- Si el cupo aprieta, el servidor sube los 15 minutos a 30 sin sacar APK.
- La fila de un teléfono que no vuelve en 12 meses se borra.

**Lo que ya existe hoy.** De quien se inscribió en el Aguinaldo, el concurso guarda nombre, apodo, correo y minutos
escuchados por día. Eso es para supervisar el concurso. No se puede volver registro general, porque la gente lo dio
para otra cosa (principio de finalidad de la Ley 1581).

**Desde cuándo.** El registro empieza cuando cada persona instale la 2.2.0 y diga que sí. La 2.1.2 no manda nada de
esto.

**Cómo quedó el servidor (07-12, probado en local).** Estadísticas (§5) y registro van por **una sola tubería**: la
señal de vida. Ya no hay un «paquete diario» aparte.
- La señal trae los totales del día: minutos, funciones usadas y veces que compartió algo.
- El servidor guarda una fila por teléfono (`instalaciones`). Cuando cambia el día, el anterior pasa a `uso_dia`.
- `POST lifemusic.app/equipo/api/app/senal` solo se guarda si el permiso dice `estadisticas: true`. El nombre entra
  solo con `nombre: true` y si la persona no es menor.
- Para la prueba de la autorización (Ley 1581) se guardan la versión de la política aceptada y la fecha del sí.
- Cupo: una escritura cada 10 minutos por teléfono (salvo que cambie el día o el nombre) y un tope de 50.000
  escrituras al día para todas las señales juntas.
- La respuesta le dice a la app cuándo volver: 15 minutos, o 30 y 60 si el día se está llenando.
- `POST /app/borrar` es «Borrar mis datos»: borra el registro, los días de uso y las fallas de ese teléfono.
- El Cron, cada hora, deja los totales para la Sala (activas hoy y en la semana, con nombre, versiones, países y lo
  más usado). «En línea ahora» sale de un índice. Así la Sala no recorre la tabla.
- Lo que borra solo: los días de uso a los 90 días y el teléfono que no vuelve en 12 meses.
- Para la app: tiene que guardar los totales del día en el teléfono. Si se reinicia a mitad del día, no puede
  volver a contar desde cero.

## 7. Cuánto cuesta en Cloudflare (todo dentro de lo gratis)

Cuenta para **5.000 teléfonos activos**, con todos dando permiso:

| Qué | Por día | Cupo gratis por día (toda la cuenta) |
|---|---|---|
| Avisos | ~0 lecturas de la base (caché de 5 min) | 5 millones de filas leídas |
| Estadísticas | 5.000 escrituras + 1 resumen | 100.000 filas escritas |
| Fallas | unas decenas | — |
| Señal de vida (registro) | si cada teléfono usa la app 1 hora: ~4 señales, unas 20.000 escrituras | (el mismo de 100.000) |
| Sala leyendo resúmenes y «en línea» | unos miles de filas | — |

Hoy el concurso gasta ~1,2 millones de lecturas al día; la 2.2.0 casi no suma. Las escrituras quedan en unas
25.000 de 100.000. Son cuentas supuestas: el número real de teléfonos se sabrá cuando la gente prenda los interruptores.

## 8. Textos legales (antes de publicar el APK)

- **Dejará de ser verdad «sin analítica»** en `/privacidad`, la landing, los pies de página y el README. Se reescriben
  con la regla de CG: solo datos de la app, para mejorar y analizar el comportamiento en distintos teléfonos, nada de
  terceros, Cloudflare como proveedor que guarda.
- La política dentro de la app y la pantalla de permiso dicen lo mismo, palabra por palabra.
- Por el registro, la política dice además: quién es el responsable (CG LABS y su correo), para qué se usa el nombre
  (saber quién usa la app y cómo, para mejorarla), quién lo ve (solo CG), cuánto dura y cómo pedir que lo corrijan o
  lo borren.
- Comunicaciones anuncia el cambio cuando salga.

## 9. Bloques de trabajo (tandas cortas)

| Bloque | Qué | Dónde |
|---|---|---|
| 1 | Servidor: tablas (con `instalaciones`), rutas con caché, límites, Cron del resumen y borrados | `equipo/`, `comunidad/` |
| 2 | Sala: Avisos (con vista previa), Fallas, Uso de la app y Personas en la app | `sala/` |
| 3 | App: receptor de avisos + textos remotos | `app/` (en el trabajo de actualizaciones) |
| 4 | App: pantalla de permiso (3 interruptores), Ajustes → Privacidad, fallas, estadísticas y señal de vida | `app/` |
| 5 | Textos legales y anuncio | `web/`, README, Comunicaciones |
| 6 | Pruebas: emulador, S25 y probadores; ritual de publicación | — |

El orden pone primero los avisos: son lo más útil y no necesitan cambiar la política. Los bloques 1 a 3 podrían
salir solos como una **2.1.3** si CG quiere el canal antes.

## 10. Lo que tiene que decidir CG

**Decidido por CG el 10-12:** los tres interruptores (fallas, estadísticas y nombre) salen **prendidos** de entrada. Todo va en la 2.2.0 (no hay 2.1.3): avisos, fallas, estadísticas, registro en línea y, nuevo, la optimización completa de la app. El canal de avisos ya se probó en el emulador (la tarjeta sale en Inicio).

1. **¿Las cuatro funciones juntas en la 2.2.0**, o primero el canal de avisos solo, en una 2.1.3, y después fallas,
   estadísticas y registro? *Recomendación: avisos primero (2.1.3), porque no toca la política y sirve ya.*
2. **¿Los interruptores arrancan apagados?** *Recomendación: sí, apagados y con una pantalla clara que invite a
   prenderlos.* Es lo que pide la Ley 1581 (sí previo, expreso e informado).
3. **Menores de edad:** las estadísticas no llevan datos personales, pero el permiso de un menor lo da su
   representante. *Recomendación: en la pantalla, «Si eres menor de edad, pídele a un adulto que lo decida contigo».*
4. **«Nombre» del teléfono:** ¿se refería al modelo (Samsung S25) o al nombre que la persona le puso al teléfono
   («El cel de Camilo»)? *Recomendación: solo el modelo; el nombre puesto por la persona es dato personal.*
5. **¿Los avisos pueden traer imagen?** *Recomendación: en la primera versión, solo texto; la imagen después.*
6. **¿El registro en línea va en la 2.2.0?** *Recomendación: sí, junto con Estadísticas, porque usan la misma señal.*
7. **¿Cada cuánto la señal de vida?** *Recomendación: 15 minutos. Más seguido gasta cupo y batería sin ganar mucho.*
