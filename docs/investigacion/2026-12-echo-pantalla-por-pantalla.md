# Echo Music, pantalla por pantalla (10-12-2026)

Segunda pasada sobre el original, pedida por CG («a profundidad es a profundidad»). La primera
(`2026-12-echo-music-original.md`) se armó con los commits y las notas de versión; esta se armó leyendo
**el código de las pantallas** en `upstream/main` (1be767ce, 08-12), sin compilar nada.

Marcas: [confirmado] = lo vi en el código · [probable] = lo deduzco del código, no lo vi funcionando ·
[sin verificar] = no lo revisé.

---

## 1. Biblioteca

**Cómo está armada en el original** [confirmado, `LibraryScreen.kt` 591 líneas y `LibraryPlaylistsScreen.kt`]:

1. Arriba, las píldoras de filtro: Listas, Canciones, Álbumes, Artistas, **Podcasts**, Local.
2. Debajo, un interruptor de dos lados: **«In App Library» | «Spotify»** (`LibrarySourceTab`).
3. Del lado de la app, una rejilla de **botones-píldora de a dos por fila** (`FlowRow`, `maxItemsInEachRow = 2`):
   - Tus «me gusta», Descargados, Exportado, Guardado en caché;
   - Mis favoritos 50, **Menos escuchadas 50** (`bottom_playlist/50`), Local, **Taste Mix** (abre `generate`).
4. Luego el título «Playlists», el orden («Fecha añadida» ↑↓) y las listas.
5. El botón «+» abre tres caminos: crear lista (normal o **con IA**), importar lista y «importar de Spotify / de YouTube Music».

**Cómo está la nuestra** [confirmado en la app 2.1.2, emulador, 10-12; capturas en `Brand/maquetas/2026-12-10-biblioteca/referencia/hoy/`]:
- **Ya tiene la rejilla de dos columnas**: Tus «me gusta», Descargados, Exported, Guardado en la caché, Mis favoritos 50 y Local.
  - La primera versión de este informe decía «tarjetas, no píldoras»: estaba **mal**.
  - La diferencia con Echo es de forma: rectángulos rellenos aquí, píldoras con borde allá.
- **«Exported» y el título «Playlists» salen en inglés.**
- **No tiene** «Menos escuchadas», ni Taste Mix, ni el interruptor app | Spotify.
- El importador de Spotify está **escondido**. Se llega por «+» → «Import playlist» → «Import from Spotify», o por Ajustes → Copia de seguridad.
- Esos dos textos del menú «+» están **escritos en inglés a mano** (`LibraryScreen.kt:160-180`), no salen de los textos traducidos.

**Por qué se ve más ordenada:**
- Separa lo que **es tuyo** (lo de arriba) de **de dónde viene** (app o Spotify).
- Mete las ocho listas automáticas en dos columnas parejas, en vez de una fila de tarjetas grandes.

## 2. Spotify en el original

### Antes de conectarse [confirmado, `LibrarySpotifyScreen.kt` 927 líneas]
- Una tarjeta con el logo, **«Biblioteca de Spotify en directo»** y el texto «Reproduce tus canciones que te gustan y tus listas directamente, sin duplicarlas en tu base de datos local».
- Un botón verde, **«Conectar cuenta de Spotify»**, que lleva al mismo inicio de sesión del importador (`settings/spotify_import`).
- Debajo, «Already connected? Tap to refresh» (sin traducir).

### Después de conectarse [confirmado en el código; no lo vi en un teléfono]
- **Cabecera de perfil** (`SpotifyProfileHeader`): la foto y el nombre de la cuenta, y «N playlists • M liked».
- **Tarjeta «Spotify Liked Songs»** con borde verde, que abre sus «me gusta».
- Un **buscador** («Filter Spotify playlists...»), **orden** (por defecto, nombre, cantidad de canciones) y **rejilla o lista**.
- Las listas de Spotify en rejilla. Cada una abre `SpotifyPlaylistDetailScreen` (753 líneas), con Reproducir, Aleatorio, Compartir, buscar dentro y Recargar.
- Al bajar el dedo se sincroniza: «Synced with Spotify successfully!».

### Cómo suena sin usar Spotify [confirmado]
Esto es lo que dijo CG, y el código lo confirma:
- Spotify solo entrega **la lista**: los nombres, los artistas y las duraciones.
- Para cada canción, `SpotifyPlaybackResolver.kt` busca **en YouTube Music**:
  1. primero «Artista Título», luego «Título Artista» y luego solo el título;
  2. primero **sin la cuenta** (`setLogin = false`), para que el historial propio no tuerza el resultado;
  3. descarta lo que no se parece al título;
  4. puntúa título, artista y duración: con 0,85 se queda de una; con 0,55 deja de buscar.
- `SpotifyQueue.kt` arma la cola con ese resultado y respeta el orden exacto y las canciones repetidas.
- Lo que suena siempre es el audio de YouTube Music.

### El inicio de sesión [confirmado]
- Es una página web de Spotify dentro de la app (`SpotifyLoginWebView.kt`). Al entrar, guarda la cookie `sp_dc`.
- Con ella, `SpotifySessionManager.kt` pide y renueva el permiso solo.
- La pieza de la página web es la misma que ya usamos.

### Qué tenemos y qué falta [confirmado]
**Ya está en Life Music:**
- `SpotifyAuth`, la cookie `sp_dc` y el token que se renueva.
- `SpotifyMapper.matchScore`, que empareja las canciones.
- El importador de 945 líneas: elegir listas, «me gusta», importar por enlace y la ayuda para quien entra con Google («inicios de sesión» que ya se arregló).

**Falta:**
- La pestaña Spotify dentro de la Biblioteca.
- La vista de la cuenta ya conectada: perfil, listas y «me gusta» de Spotify.
- La búsqueda mejorada del original: sin cuenta primero, el filtro de títulos y el caché.

### Importar o reproducir en directo
El original hace las dos cosas. La que CG quiere es **importar**: la lista se copia como lista de Life Music y queda para siempre.

Mi propuesta para la pestaña Spotify:
- Conectar.
- Ver tus listas y tus «me gusta».
- Tocar «Traer a Life Music», por lista o todas.
- Más tarde, «Traer lo nuevo» para sumar lo que agregaste en Spotify.

No hace falta el modo «en directo». En los dos casos el audio sale de YouTube Music.

## 3. El aro del engranaje

**Qué es** [confirmado, `MainActivity.kt:1376-1440`]:
- Es el botón de la cuenta en la barra de arriba. Si hay foto de la cuenta, muestra la foto; si no, el engranaje.
- Alrededor tiene un aro de 2 dp con un degradado rojo-rosado (`#FF5252` → `#FF8E9E`).
- El aro gira completo cada **12 s** y «respira» (opacidad de 0,65 a 1 en 2,4 s).
- El comentario del código dice «Story / Wrapped Ring».
- **Está siempre prendido**: no avisa de nada.
- Al tocarlo abre el menú de la cuenta (`SettingDialoge`).

**Para nosotros** (idea, a decidir con Diseño):
- Que el aro **signifique algo**, como el de Google cuando tienes una suscripción.
- Opciones:
  - un aro de «tu pulso del año» cuando esté listo;
  - de «hay versión nueva»;
  - de «eres parte de una Banda»;
  - o el de la temporada (Aguinaldo).
- Mi reparo, una vez: un aro que respira siempre se parece mucho al «punto que titila» que ya prohibimos. Si gira, que sea lento, que se quede quieto con «reducir movimiento» y que solo salga cuando haya algo.

## 4. Menú de la cuenta y Ajustes

### Menú de la cuenta del original [confirmado, `SettingDialoge.kt` 445 líneas]
Es una hoja de abajo con, en orden:
1. Un aviso **«NEW RELEASE · Desktop Client is Out»**: Echo ya tiene **app de escritorio** (`desktop.echomusic.fun`).
2. **Cuenta**: la foto, el nombre y el correo.
3. **IA**: traducción de letras.
4. **Extensiones**.
5. Una tarjeta **«Wrapped 2026»**.
6. **Preferencias**: «Usar la cuenta para navegar» y «Sincronizar con YouTube Music».
7. **App**: Ajustes y Acerca de.
8. Al pie, la frase «Just vibe to the music — the dev's got the rest handled.»

**El nuestro** [confirmado en la app 2.1.2, emulador, 10-12]. Son dos pasos:
1. Con la barra Aurora, que es la recomendada, el botón de la cuenta abre **un menú nuevo**: Tu actividad, Bandas («Nuevo»), Estudio («Nuevo») y Configuración. Está en español y bien.
2. «Configuración» abre la **hoja vieja** (`SettingDialoge.kt`, 228 líneas). Ahí sale en inglés: «Account», «Anonymous», «Not Logged In», «AI-powered lyrics and translations», «App», «App preferences and configurations», «About», «Privacy Policy» y «Terms of Service».

- Es un paso de más: Cuenta → Configuración → hoja → Configuración otra vez → Ajustes.
- Lo del inglés hay que arreglarlo con o sin rediseño.

### Ajustes del original [confirmado, `SettingsScreen.kt` 566 líneas]
- Arriba, píldoras por categoría: **Todo · Audio y DSP · Cuenta y sincronización · Personalizar · Biblioteca · Sistema**.
- Debajo, los grupos:
  - **Cuenta:** Cuenta, Echo Connect, Resumen de escucha.
  - **Audio:** Reproductor, Ecualizador, **Audio Lab**, **Extensiones**, **Music Flow**.
  - **Personalizar:** Apariencia, IA.
  - **Biblioteca:** Contenido, Almacenamiento, Copia de seguridad, Privacidad.
  - **Sistema:** Actualización (con aviso si hay una), Acerca de.

**Los nuestros** [confirmado]:
- Una lista de 11 entradas con buscador.
- Apariencia y Reproductor se abren en subcategorías (`AjustesIndice.kt`, árbol aprobado por CG el 27-10).
- Ya son más ordenados que los viejos de Echo. Lo que nos falta es **la entrada por categorías** y una pantalla de inicio de Ajustes con más presencia.
- **Las descripciones de la portada salen todas en inglés** en la app: «Manage login and integrations», «Themes, colors, and UI layout», «Playback, quality, and equalizer» y las demás. La razón: los 12 textos `setting_desc_*` no tienen traducción al español; en `values-es` hay 0 [confirmado].

## 5. Song DNA

**Dónde está:**
- En el menú del reproductor, como «Song DNA», con el texto en un color que se mueve (`PlayerMenu.kt:582`).
- Se abre como hoja de abajo (`SongDnaBottomSheet.kt`, 658 líneas) [confirmado].

**Qué muestra, en orden** [confirmado]:
1. **Cabecera:** la carátula, la canción, «álbum • fecha de salida».
2. **«Sobre el artista»:** la foto y la biografía (con «Leer más» si pasa de 200 letras) y el botón «Ver artista».
3. **«Créditos»:**
   - «Interpretada por» (insignia Artista);
   - «Escrita por»;
   - «Producida por» (insignia Productor);
   - «Fuente» (insignia Sello discográfico).
4. **«Detrás de la música»:** la historia de la canción.

**De dónde saca los datos** [confirmado]:
- **La biografía:**
  - primero, la descripción de la página del artista en YouTube Music (`YouTube.artist`);
  - si no hay, **Wikipedia en inglés**.
- **Los créditos:** salen de la descripción automática que YouTube pone a las canciones oficiales (`YouTube.getMediaInfo`). Lee estas líneas:
  - «Provided to YouTube by…» (el sello);
  - «Released on:» (la fecha);
  - «Composer:», «Lyricist:», «Author:», «Songwriter:», «Music Director:» (los autores);
  - «Producer:», «Arranger:» (los productores).
- **La historia:** Wikipedia en inglés (`fetchSongStory`).

**Límites que tiene** [probable]:
- Los créditos solo salen en las **canciones oficiales** (las de «Provided to YouTube by»). Un video subido por un fan no trae nada.
- Solo usa la **Wikipedia en inglés**. Para música latina (corridos, vallenato, urbano colombiano) casi siempre queda vacío.
- **No cita a Wikipedia.** Sus textos tienen licencia CC BY-SA, que exige decir de dónde salen y enlazar.

**Qué tenemos ya** [confirmado]:
- `YouTube.getMediaInfo` devuelve la descripción, y se usa en `ShowMediaInfo.kt` («Detalles»).
- `utils/Wikipedia.kt` (90 líneas) solo trae información de álbumes y de listas.
- La página del artista ya trae su descripción.
- Casi todo el material está; falta leerlo y presentarlo.

**«Ficha de la canción», a nuestra manera:**
- Wikipedia **en español primero**, luego en inglés, siempre con «Fuente: Wikipedia» y su enlace.
- Créditos leídos de la descripción oficial, en español: «Interpreta», «Compuso», «Produjo», «Sello» y «Salió el».
- Si no hay datos, decirlo con honestidad («Esta canción no trae créditos») en vez de inventar.
- Se abre desde el menú del reproductor y desde «Detalles».
- Esfuerzo: **M**. Pide antes la maqueta de Diseño.

## 6. Inicio

Secciones nuevas del original [confirmado, `HomeScreen.kt` 1645 líneas]:
- **«Atajos»**: una rejilla con tus discos y listas de marcación rápida.
- **«Hecho para ti»**: tu Taste Mix más el descubrimiento diario.
- Un **carrusel grande** que pasa solo cada 5 s.
- Interruptores para **esconder** la comunidad, el carrusel y «Ánimos y géneros».

Nosotros:
- Ya tenemos marcación rápida, descubrimiento diario, recomendación con IA, «Sigue escuchando» y las listas de la comunidad.
- Además tenemos lo propio: aviso del equipo y banda en vivo.
- Lo que falta: el carrusel, «Hecho para ti» y poder esconder secciones.

## 7. Menú del reproductor

Las entradas del original que no están en el nuestro [confirmado]:
- **Song DNA**;
- **Echo Connect**;
- **Velocidad**;
- **Vaciar la cola** (pregunta antes: «¿Seguro que quieres quitar las canciones que siguen?»).

«Modo ambiente» y «Poner como tono» ya los tenemos.

## 8. Las 79 opciones que el original tiene y nosotros no

Comparé las claves de preferencias: el original tiene 354 y nosotros 377, porque sumamos las propias. Estas son las **79 que solo tiene el original**, agrupadas por función [confirmado que la clave no existe aquí; si tenemos algo parecido con otro nombre, va marcado]:

| Función | Opciones | ¿Algo parecido aquí? |
|---|---|---|
| **Music Flow** | prendido, letra, fondo animado, siguiente solo, reproducir solo, precargar con datos, esconder lo reciente | No |
| **Audio Lab** | reverb (preset, tamaño de sala, mezcla), 8D (prendido, profundidad, velocidad), audio espacial, varispeed, preset de volumen | Algo de espacial [probable] |
| **Smart Crossmix** | largo, estilo, «trucos», fundido al saltar a mano | No |
| **DAC USB** | salida bit-perfect, modo de volumen | No |
| **Calidad** | calidad en wifi y en datos por separado, forzar Opus | No (una sola calidad) |
| **Descargas** | automáticas al escuchar, límite, solo con wifi, con metadatos, orden de descargadas | No |
| **Gusto** | Taste Mix diario, fuente de recomendaciones, artistas bloqueados, canciones con «no me gusta» | No |
| **Música local** | carpetas incluidas y modo de filtro | No |
| **Modo ambiente** | escala y carátula a pantalla completa; mostrar carátula, artista, título y letra; espacio | El nuestro es propio [confirmado] |
| **Apariencia** | tema monocromo, recolorear el tema con la carátula, densidad del desenfoque, play/pausa ondulado, botones de adelantar/atrasar, letra en el reproductor, fuente de la app (elegir o cargar una propia), ícono de la app | Tenemos ondas en otras partes e ícono propio (`IconoDeLaApp.kt`) |
| **Inicio** | esconder comunidad, carrusel, ánimos y géneros; banners de Wrapped y de escritorio | No |
| **Biblioteca** | mostrar «Menos escuchadas» | No |
| **Hápticos** | al tocar, al mantener, al llegar al borde, en deslizadores, intensidad | Tenemos hápticos, sin niveles [probable] |
| **Pantalla apagada** | cambiar de canción con el volumen | No |
| **Carro** | reproducir solo al conectar con Android Auto | No |
| **Fuentes** | JioSaavn, Monochrome, preferir el audio de extensiones, extensión preferida | No, ni conviene (ver el informe anterior) |
| **Red** | Cronet (otro motor de red), letras más rápidas | No |
| **Cuentas** | varias cuentas guardadas (perfiles con PIN) | No |
| **Echo Connect** | sincronizar por la wifi | No |
| **Podcasts** | esconder lo ya escuchado | No |

## 9. Cosas sueltas

- **«Double Tap»**, el globito que sale en la captura de CG sobre el minirreproductor, **no es de Echo**: el texto no aparece en ninguna parte del código [confirmado]. Por el ícono, parece un aviso del teléfono Samsung [probable].
- **La barra de abajo del original:** Inicio · Podcasts · Buscar · Biblioteca · «…» [confirmado, `Screens.kt`].
- **Echo para escritorio** existe desde diciembre [confirmado por el aviso del menú; no lo revisé por dentro].

---

## Lo que pasa a Diseño

Ver `Brand/maquetas/2026-12-10-biblioteca/brief.md`:
- Biblioteca con la pestaña Spotify, para importar;
- el aro de la cuenta;
- el menú de la cuenta y los Ajustes;
- la Ficha de la canción.

Nada se programa sin la orden de CG.
