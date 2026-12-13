# Echo Music original: qué hizo desde septiembre (análisis del 09-12-2026)

> Solo análisis. No se tocó código de la app, no hubo commits ni push.
> Base: `0ee08bd5` (2026-09-18, «bump version to 1.3.0»). Punta del original: `1be767ce` (2026-12-08).
> Método: `git fetch upstream`, `git log`/`git diff`/`git show` sobre `upstream/main` y `gh release view` en modo lectura. Nada se compiló ni se ejecutó.
> Marcas: **[confirmado]** = lo vi en el código o en las notas; **[probable]** = lo deduzco de nombres o mensajes de commit; **[sin verificar]** = no lo revisé a fondo.

---

## Resumen en 5 líneas

1. El original sacó 12 versiones (1.3.0 → 1.4.11) y 615 commits; tocó 1.251 archivos (unas 106 mil líneas nuevas). [confirmado: `git diff --shortstat`]
2. Lo grande: podcasts completos, un «Wrapped» anual con historias, Music Flow (un carrete vertical tipo Reels) y Echo Connect (pasar la música entre aparatos en la misma wifi). [confirmado: notas de 1.4.4, 1.4.5, 1.4.9]
3. En sonido: salida directa a DAC USB, AutoEQ, reverb y 8D en un «Audio Lab», y transiciones «Smart Crossmix». [confirmado: notas de 1.4.2 y 1.4.11]
4. Se abrió a fuentes de fuera de YouTube: biblioteca de Spotify en vivo, Jellyfin/Navidrome, extensiones de terceros y dos fuentes «sin cuenta» (Monochrome FLAC y JioSaavn). [confirmado]
5. El 08-12 pasó partes nativas a Rust (DSP, USB, limpieza de títulos) y metió `.so` precompilados en el repo. [confirmado: `9a1a52d2`]

---

## Tabla de novedades

Esfuerzo: S = un bloque corto · M = varios bloques · L = una versión entera.

| # | Novedad | Para qué le sirve a quien escucha | Dónde está en el original | ¿Life Music la tiene? | Esfuerzo | Riesgos |
|---|---|---|---|---|---|---|
| 1 | **Echo Wrapped** (resumen del año en 18 diapositivas, «edad musical», tarjeta para compartir) | Ver y compartir su año musical | `9e750d85`, `1dc806c8`, `ui/screens/Wrapped*.kt` | **No la tenemos.** Tenemos `StatsScreen.kt` con estadísticas por rango de fechas [confirmado] | L | Usa el historial local; nada sale del teléfono salvo la imagen que la persona comparta [probable] |
| 2 | **Podcasts** de YouTube Music (inicio propio, seguir programas, progreso, video en horizontal, pestaña propia) | Escuchar podcasts sin otra app | `925a2206`…`b01d4c44`, `e73302cc`, `PodcastsScreen.kt` | **No la tenemos.** Nuestro `HomeScreen.kt:1006` incluso filtra la sección «Podcasts» [confirmado] | L | Mucha lógica de InnerTube que se rompe cuando YouTube cambia |
| 3 | **Music Flow** (carrete vertical de canciones con letra sincronizada) | Descubrir música deslizando | `173dbef6`, `6683406e`, carpeta `musicflow/` | **No la tenemos** [confirmado: 0 resultados] | L | Pesa en batería y red; mezcla video (Canvas) |
| 4 | **Song DNA** (hoja con biografía, historia de la canción y créditos, con Wikipedia de respaldo) | Saber quién escribió y produjo la canción | `323f3022`, `7e620f2f`, `SongDnaBottomSheet.kt` | **La tenemos distinta**: hay `utils/Wikipedia.kt`, pero solo lo usa `AlbumViewModel.kt` [confirmado] | M | Ninguno fuerte; Wikipedia es CC BY-SA, hay que citarla |
| 5 | **Echo Connect** (pasar la reproducción a otro aparato en la wifi, control remoto, emparejar con código de 6 cifras) | Seguir la canción en otro equipo | `bd3c0d90`, `b118a9a8`, `lansync/LanSyncManager.kt` | **No la tenemos** (tenemos Cast/DLNA y el relevo del TV, que es otra cosa) [confirmado] | L | **Privacidad:** sincroniza la sesión de la cuenta de Google entre aparatos cada 5 min [confirmado: notas 1.4.9]; servidor HTTP abierto en la red local |
| 6 | **Smart Crossmix** (planea la transición con estilos, largos y «trucos de DJ») | Transiciones más musicales | `17c7efa8`, `playback/smart/CrossmixPlanner.kt` | **La tenemos distinta**: nuestro Automix ya tiene modo DJ, estilos y cierre (`PreferenceKeys.kt:181-245`) [confirmado] | — | Nada que tomar; el nuestro es más completo [probable] |
| 7 | **Audio Lab** (reverb estéreo con presets, 8D, «Signal Path» que dibuja la cadena de sonido) | Jugar con el sonido y ver qué efectos están activos | `17c7efa8`, `c6a8c2ec`, `AudioLabScreen.kt`, `SpatialReverbAudioProcessor.kt` | **La tenemos distinta**: hay audio espacial (`PreferenceKeys.kt:1021`), ecualizador y Estudio; no hay reverb ni vista de cadena [confirmado] | M | Consumo de CPU en teléfonos de gama baja (A04s) |
| 8 | **AutoEQ** (más de 8.850 perfiles de audífonos) | Ecualizar según el audífono exacto | `1d3c57e6`, `AutoEqBottomSheet.kt` | **No la tenemos** [confirmado: 0 resultados] | M | Base de datos de AutoEQ: revisar su licencia antes [sin verificar] |
| 9 | **Salida bit-perfect a DAC USB** | Audiófilos con DAC externo | `0d496522`…`6a1b5c02`, módulo `usbaudio`, luego Rust | **No la tenemos** | L | Código nativo grande; avisos falsos de permiso USB que ellos mismos tuvieron que arreglar (`4edcf228`) |
| 10 | **Controles con pantalla apagada** (mantener volumen + / − para cambiar de canción) | Saltar canción con el teléfono en el bolsillo | `a35b079e`, `playback/ScreenOffVolumeKeyController.kt` | **No la tenemos** [confirmado: 0 resultados] | S–M | Android deja de pasar la tecla de silencio; ellos lo dejan apagable [confirmado: comentario del archivo, líneas 31-35] |
| 11 | **Descargas automáticas** según lo que escuchas y lo que te gusta, con límite y reintentos | Tener música sin conexión sin pensarlo | `a35b079e` | **La tenemos distinta**: solo «descargar al dar me gusta» (`PreferenceKeys.kt:172`) [confirmado] | M | Espacio en disco; hay que mostrar el límite claro |
| 12 | **Editor de canción** (cambiar título/artista, portada propia, letra local `.lrc/.srt/.ttml/.txt`) | Arreglar canciones mal etiquetadas y poner letras propias | `17c7efa8`, carpeta `songedit/` | **No la tenemos** [confirmado: 0 resultados] | M | Ninguno fuerte; solo música local |
| 13 | **«No me gusta» en el reproductor, bloquear artistas, excluir álbum de recomendaciones, «no recomendar más»** | Que la app deje de poner lo que no quieres | `b987a41a`, `9af642ed`, `0dd6f28f` | **No la tenemos** (el «dislike» nuestro es solo quitar el me gusta en selección) [confirmado: `YouTubeSelectionSongMenu.kt:385`] | M | Ninguno |
| 14 | **Motor de gusto local + «Taste Mix» diario** | Una lista que se arma sola cada día con tu historial | `25305489`, `generate/LocalTasteEngine.kt` | **La tenemos distinta**: existe `api/FlowNeuroengineApi.kt` (otra idea) [probable] | M–L | Trabajo en segundo plano diario; batería |
| 15 | **Barra de abajo que se recoge al hacer scroll** con el miniplayer al lado | Más pantalla para la lista | `c5e0532b`, `cff1d2e4`, `8560f48a`, `0f6e0f1a` (opción para apagarla) | **No la tenemos** [confirmado: 0 resultados] | M | Les dio un cierre inesperado (NPE) en el primer cuadro; lo arreglaron en `8560f48a` |
| 16 | **Calidad distinta en wifi y en datos**, con gasto estimado por hora | Cuidar el plan de datos | `f9c363bf` | **No la tenemos** como dos topes separados [confirmado: 0 resultados] | S–M | No inventar el gasto por hora: debe salir del bitrate real |
| 17 | **Búsqueda rediseñada** con cuadrícula de categorías y barra tipo píldora | Explorar géneros más rápido | `31485b51` | **La tenemos distinta** (Explorar, Ánimos y géneros) | M | Ninguno |
| 18 | **Voz** («Pon X» desde Gemini/Asistente y en Android Auto) | Pedir música sin tocar | `80f74dc3`, `039b4658` | **No la tenemos** en el teléfono [confirmado: 0 resultados de `onPlayFromSearch`]; el carro va en su sesión | M | Ninguno |
| 19 | **Letras**: motor `accompanist-lyrics-core`, palabra por palabra a 120 cuadros, «compartir como imagen» mejorado | Letras más suaves | `7253b3c9`, `56e5a728`, `ea7f9d51` | **La tenemos distinta**: ya tenemos `LyricsImageCard.kt` para compartir [confirmado] | M | Dependencia nueva (revisar licencia) [sin verificar] |
| 20 | **Recortador de tonos** rediseñado (forma de onda, presets de 15/20/30 s) | Hacer tonos más fácil | `391658cb` | **La tenemos distinta**: `RingtoneTrimmerDialog.kt` existe [confirmado] | S | Ninguno |
| 21 | **Ajustes con chips por categoría** | Encontrar ajustes rápido | `c6a8c2ec` | **La tenemos distinta**: subcategorías aprobadas el 27-10 (`AjustesIndice.kt`) [confirmado] | — | Nada que tomar |
| 22 | **Hápticos por niveles** (suave/medio/fuerte, por tipo de toque) | Ajustar la vibración | `8be2a061`, `399e6bcb` | **La tenemos distinta**: un solo interruptor (`PreferenceKeys.kt:27`) [confirmado] | S | Ninguno |
| 23 | **Letra en la pantalla de bloqueo de ColorOS** (lyricInfo) | Ver letra con el teléfono bloqueado en OPPO/OnePlus | `e21836db`, `OplusLyricInfo.kt` | **No la tenemos** | S | Solo sirve en esas marcas |
| 24 | **Spotify en vivo** (biblioteca, playlists, reproducir) | Usar su cuenta de Spotify | `cb827849`, `a1cd757b`, `spotify/` | **La tenemos distinta**: solo importación (`SpotifyImportScreen.kt`) [confirmado] | L | Inicio de sesión por WebView con cookies; contra las reglas de Spotify [probable] |
| 25 | **Jellyfin / Navidrome / Subsonic** | Oír su propio servidor | `b9383cc1`, carpeta `cloud/` | **No la tenemos** | M | Bajo; es música propia |
| 26 | **Extensiones de terceros** (URLs de addons y código JS con QuickJS) | Sumar fuentes | `8f81fdcf`, `quickjs-kt-android:1.0.14` en `app/build.gradle.kts:371` | **No la tenemos** | L | **Seguridad:** ejecuta código bajado de internet |
| 27 | **Fuentes «Monochrome» (FLAC) y «JioSaavn» (AAC 320)** | Más calidad | `17c7efa8`, `ExtraAudioSources.kt:41-43` | **No la tenemos** | M | **Legal:** servidores de terceros sin cuenta ni pago (`tracks.monochrome.st`) |
| 28 | **Rendimiento**: arranque en segundo plano, vidrio solo si está activo, desenfoque con imagen más chica, reintentos 429/503, timeouts de 30 s | Abre y desliza más rápido | `57f05a32`, `258a4353` | **Sin verificar** cuánto ya hacemos (hay `ModoLigero.kt`) | S | Ninguno |
| 29 | **Estabilidad**: «Detener música al cerrar» que no se respetaba, calidad que no se aplicaba a lo ya guardado, ANR del botón multimedia, no caerse al perder red | Menos cierres y sorpresas | `65201cb9`, `d4b1f6c4`, `eb06f492`, `1690396c` | **Sin verificar** si nos pasa lo mismo | S c/u | Ninguno; vale revisar uno por uno |
| 30 | Íconos de app con caras de famosos, animación de confeti por el cumpleaños del autor, aviso del cliente de escritorio | — | `ee10c5c8`, `31b5de18`, `1db0fbcc`, `c155fe50` | No | — | Derechos de imagen; no aplica a nosotros |

**Dependencias nuevas del original** [confirmado en `upstream/main`]: módulos `usbaudio`, `metadata`, `dsp-core`, `audio-dsp`, `domain` (`settings.gradle.kts`); `konfetti-compose 2.2.0`, `quickjs-kt-android 1.0.14`, `compose-shimmer`, `media3-datasource-cronet`; espacio de trabajo Rust en `rust/` con `.so` ya compilados dentro del repo (`9a1a52d2`).

---

## Cambios de interfaz (en palabras)

- **Reproductor:** arriba lleva una píldora con tres modos (Canción, Video, Music Flow). Primero era de vidrio esmerilado (`323f3022`); el 08-12 la cambiaron por una píldora con borde que se abre, puesta encima del título (`244f5d41`). El menú del reproductor quedó estilo Apple Music, con «Song DNA» y «Echo Connect». Botones opcionales de ±10 s. Mantener «anterior» vuelve a la canción de atrás. Botón de «no me gusta». Fondo con Canvas (video corto en bucle) que buscan en Apple Music, Spotify y YouTube.
- **Navegación:** la barra flotante en píldora se usa también en horizontal. Al bajar en una lista, la barra se encoge a una píldora con la pestaña activa y el miniplayer se acomoda al lado. Podcasts tiene pestaña propia. Reconocer música pasó al menú «Más».
- **Inicio:** carrusel grande arriba (estilo Apple Music), luego secciones en el mismo orden de YouTube Music; quitaron «Volver a escuchar» y los atajos. Las filas de canciones van directo sobre el fondo, sin tarjeta.
- **Búsqueda:** cuadrícula de dos columnas con categorías en degradado y barra en píldora con voz.
- **Biblioteca:** dos secciones separadas (en la app / Spotify), botones en píldora, cuadrícula de dos columnas.
- **Ajustes:** chips de categoría arriba (Todo, Audio, Cuenta, Personalizar, Biblioteca, Sistema) y grupos con título; pantallas propias para Hápticos, Fuente de la app, Vidrio, Modo Ambiente, Audio Lab.
- **Widgets:** rehicieron los 11 con diseño adaptable (`fe1468b2`).
- **Estilo general:** mezcla de Material 3 «Expressive», «Nothing OS» y Apple Music. Es justo lo que nuestra regla de diseño no quiere: copiar la piel de otra app.

---

## Las 5 ideas que recomiendo, «a nuestra manera»

Ninguna se programa hasta que CG lo pida. Todas con la identidad Pulso, el vidrio con `liquidGlass` (`GlassEffect.kt`) y sin punto de color, sin punto que titila, sin filas de cifras y sin tarjetas idénticas.

1. **«El pulso de tu año»** (en vez de Wrapped). Partimos del `StatsScreen.kt` que ya existe (fusionar antes de agregar). En lugar de 18 diapositivas iguales, una sola línea de pulso que recorre el año: cada mes es un latido más alto o más bajo según lo que escuchaste, y al tocar un pico sale la canción de ese momento. Una frase en rojo `#C8321A` por pantalla, como en los comunicados. Imagen para compartir en claro **y** oscuro, con el lockup de CG LABS. Nada sale del teléfono salvo la imagen. Esfuerzo L, así que sería de la próxima x.y.0. Llega tarde para este diciembre; mejor pensarla para 2027.
2. **«Ficha de la canción»** (en vez de Song DNA). Reusar `utils/Wikipedia.kt` y los créditos que da YouTube Music. Se abre desde el menú del reproductor como una hoja de vidrio `liquidGlass`. Cada bloque distinto: quién la escribió como firma a mano, la producción como una pista de mezcla, la historia como un párrafo corto con la cita de Wikipedia (CC BY-SA). Esfuerzo M.
3. **Cambiar de canción con la pantalla apagada.** Mantener volumen + = siguiente, volumen − = anterior; un toque corto sigue siendo volumen. Apagado por defecto y con el aviso honesto de que el botón de silencio deja de funcionar mientras está activo. No tiene interfaz nueva, solo un interruptor en Reproductor. Esfuerzo S–M. Hay que probarlo en el S25 y en el A04s.
4. **Editor de canción para música local.** Encaja con Estudio y con el Mixed Editor (que ya trabajan solo con archivos locales). Cambiar título/artista, poner portada propia y cargar o escribir la letra `.lrc`. La portada nueva se muestra como «funda» del tocadiscos que ya está aprobado. Esfuerzo M.
5. **«Esto no va conmigo»** (no me gusta, bloquear artista, sacar un álbum de las recomendaciones). Un solo lugar en Ajustes → Contenido para ver y deshacer lo bloqueado. En el reproductor, en vez de un botón más, un gesto en la portada que la «apaga» un instante con el vidrio. Esfuerzo M. Ayuda a que el Automix y las mezclas no repitan lo que la persona no quiere.

Como bloque corto extra (no cuenta como idea): revisar uno por uno los arreglos de estabilidad del punto 29 de la tabla, por si nos pasa lo mismo. Eso es solo leer código y probar.

---

## Lo que NO conviene tomar, y por qué

- **Fuentes Monochrome y JioSaavn** (#27): sacan audio de servidores de terceros sin cuenta ni pago. Choca con nuestra regla de «nada de Tidal/Qobuz sin pagar».
- **Extensiones con QuickJS** (#26): ejecutan código bajado de internet dentro de la app. Es un riesgo de seguridad grande para un proyecto educativo.
- **Spotify en vivo** (#24): inicia sesión por WebView y guarda la sesión. Es frágil y probablemente va contra las reglas de Spotify. Nuestro importador basta.
- **Echo Connect tal cual** (#5): copia la sesión de Google entre aparatos. Si algún día se hace algo parecido, que sea sin pasar credenciales. Y ya tenemos el relevo del TV.
- **Paso a Rust y `.so` dentro del repo** (`9a1a52d2`): necesita otra cadena de compilación. El PC de CG no aguanta más carga, y un `.so` precompilado no se puede revisar.
- **DAC USB bit-perfect** (#9): mucho código nativo para pocas personas; les causó avisos falsos de permisos.
- **Smart Crossmix y chips de Ajustes** (#6, #21): ya tenemos algo igual o mejor.
- **Perfiles con PIN:** lo metieron en `17c7efa8` y lo quitaron el mismo día en `c6a8c2ec` [confirmado]. Señal de que no estaba listo.
- **Íconos con caras de famosos y el confeti del cumpleaños** (#30): derechos de imagen, y no es nuestro.
- **La piel de la interfaz** (píldoras tipo Apple Music, menús Nothing OS): va contra «diseño nunca genérico».

---

## Decisiones para CG

1. ¿Cuál de las 5 ideas entra primero? Mi orden sería 3 → 5 → 4 → 2 → 1, de la más corta a la más larga.
2. ¿«El pulso de tu año» va para la próxima versión grande (x.y.0) o se queda en la Mesa de Ideas para diciembre de 2027?
3. ¿Mandamos a «Diseño y marca» un brief para las maquetas de la Ficha de la canción y del Pulso del año? (Las maquetas no se hacen en General.)
4. ¿Abrimos un bloque corto solo para revisar los arreglos de estabilidad del original (#29)?
5. ¿Podcasts (#2) se descarta del todo o se anota como idea lejana? Hoy nuestro Inicio los esconde a propósito.
6. ¿Repetimos este análisis cada cierto tiempo (por ejemplo, cada versión del original), o fue una sola vez?

### Decisiones tomadas (13-12-2026)

- **Regla transversal de diseño en la app:** todo lo nuevo sigue **Material You Expressive** (colores dinámicos de la app), no la paleta fija editorial de Pulso.
- **1. Orden de las 5 ideas:** **Aprobado `3 → 5 → 4 → 2 → 1`** (1.º pantalla apagada con volumen · 2.º «Esto no va conmigo» · 3.º editor de canción local · 4.º ficha de la canción · 5.º resumen anual).
- **2. Cuándo entra el resumen anual:** **Para ahora**, dentro de la actualización grande de cierre de este año (lo que también activa de una vez el aro A elegido por el equipo).
- **3. Maquetas de Ficha y Resumen anual:** **Opción A aprobada** — sin esperar maquetas nuevas; se arman directo con los componentes **Material You Expressive** de la app (sobre `StatsScreen.kt` y hoja de créditos), detallando su estructura en la ficha técnica para aprobación previa.
- **4. Bloque corto de arreglos de estabilidad (#29):** **Opción A aprobada** — revisar uno por uno los 4 parches (`65201cb9`, `d4b1f6c4`, `eb06f492`, `1690396c`) y traer solo los que apliquen a nuestro código.
- **5. Pódcasts (#2):** **Opción A aprobada** — descartado del todo; Life Music es 100 % música y los sigue escondiendo en Inicio.
- **6. Cada cuánto se repite el análisis:** **Se repite**, cada vez que armemos una versión grande nuestra. No fue una sola vez, y tampoco va en cada commit del original. CG (13-12, por voz): «hagamos el análisis» y que se haga **minucioso** (pantalla por pantalla). La pasada corta del 09-12 se quedó corta; la que sirvió fue la del 10-12.
- **Versión de estas ideas (13-12):** van en la **2.3.0**. CG ordenó montar primero la **2.2.0** a producción; la ficha de la 2.3.0 se arma cuando esa ya esté publicada. No se empieza antes.


---

## Lo que se le pasó a este informe (revisión del 10-12, por aviso de CG)

CG vio en el Echo Music de su teléfono la píldora del reproductor y preguntó por qué no salía. Estaba solo en una
línea de «Cambios de interfaz» y no se contó como función. Al comparar pantalla por pantalla (63 pantallas en el
original, 55 en Life Music) salieron 6 cosas más que el informe no nombraba.

| # | Novedad | Qué hace | Dónde | ¿Life Music la tiene? |
|---|---|---|---|---|
| 31 | **Píldora Canción · Video · Music Flow** en el reproductor | Arriba del título, una píldora con borde dice «Song ▾» («Episode» en podcasts). Al tocarla se abre a la derecha (180 ms) y muestra «Video» y «Music Flow». Se esconde con la letra abierta. | `Player.kt:1746` y `PlayerTopPill` en `:3874` (`244f5d41`, 08-12; antes de vidrio, `323f3022`) [confirmado] | **No.** Tenemos el fondo en movimiento (Canvas) y Gota, pero no los modos [confirmado] |
| 32 | **Modo Video** | Abre el video de la canción en pantalla completa, con calidad elegible y giro a horizontal. Con música local avisa «Video unavailable for local tracks». | `PodcastVideoScreen.kt` (806 líneas), ruta `podcast_video` [confirmado] | **No** [confirmado] |
| 33 | **«Mis 50 menos escuchadas»** (My Bottom 50) | La lista contraria a las más escuchadas, para redescubrir lo olvidado. | `BottomPlaylistScreen.kt` (`#420`, 19-09) [confirmado] | **No** [confirmado] |
| 34 | **Resumen de escucha e historial detallado** | Cuánto escuchaste y qué, con un historial más completo que el normal. | `ListeningSummaryScreen.kt`, `DetailedListeningHistoryScreen.kt` (24-09) [confirmado] | **Distinto:** tenemos `StatsScreen.kt` y el historial [probable] |
| 35 | **Elegir la letra (fuente) de la app** | Cambiar la tipografía de toda la app. | `FontSelectionScreen.kt` (24-09) [confirmado] | **No** [probable] |
| 36 | **Ajustes del modo ambiente** y **elección del ícono de la app** rediseñada | Más opciones para el modo ambiente; una pantalla nueva para escoger el ícono. | `AmbientSettingsScreen.kt` (24-09), `AppIconSettingsScreen.kt` (17-09) [confirmado] | **Distinto:** nuestro modo ambiente es propio (vista previa en Apariencia) [confirmado] |

**Music Flow por dentro** (los textos del original): «Swipe to discover». Cada canción ocupa la pantalla con su
letra sincronizada; se desliza para la siguiente o la anterior y se le da «me gusta». Sin internet muestra solo lo
descargado. Al final ofrece «Start a new Flow». Se puede apagar en Ajustes (`MusicFlowEnabledKey`, encendido por
defecto) [confirmado].

**Cómo sería «a nuestra manera»** (solo idea, nada se programa sin la orden de CG):
- La píldora no copiada: un selector propio de Pulso para pasar de **Canción** a **Video** y a un **Flow**
  nuestro.
- El Video, con aviso del gasto de datos, y apagado con el ahorro de datos, igual que el Canvas.
- El Flow podría ser el lugar natural del «Esto no va conmigo» (idea 5): deslizar para descubrir y tocar para
  descartar.
- Esfuerzo: píldora y Video, M; el Flow, L.

**Segunda pasada, pantalla por pantalla (10-12):** `2026-12-echo-pantalla-por-pantalla.md`: Biblioteca, Spotify, el aro, Ajustes, Song DNA, Inicio, menú del reproductor y las 79 opciones nuevas.
