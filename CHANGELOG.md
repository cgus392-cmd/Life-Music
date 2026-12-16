# Registro de cambios

Todos los cambios relevantes de Life Music, con el formato de
[Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/).

Life Music parte de [Echo Music](https://github.com/EchoMusicApp/Echo-Music) en su
versión 1.2.3. Este registro recoge **únicamente lo que Life Music cambia sobre
esa base**; para la historia anterior, consulte el repositorio de origen.

> **Sobre la numeración.** Life Music empieza a contar desde cero, en 1.0.0 con
> código de versión 1. Heredaba el 152 de Echo, y conservarlo habría roto las
> actualizaciones desde el primer día: Android no permite instalar un código
> menor que el ya presente, así que publicar un 152 como primera versión dejaría
> sin camino a todo lo que viniera después.

---

## [2.3.0] — 2026-12-15

Cierre de temporada: la última versión de 2026.

### Añadido

- **Canvas animados de Spotify**, con la cuenta conectada, además de los
  proveedores que ya había. En Gota cuelgan de borde a borde.
- **Audio Lab.** Ecualizador, 8D y envolvente con cinco espacios en una sola
  pantalla, con un botón para oír el original. El limitador y los filtros vienen
  de Echo (YumaPlayer / Mochy-Music, GPL-3.0); el margen automático es propio.
- **Esto no va conmigo.** Aparta una canción, un artista o un álbum del Inicio,
  la radio y el Automix.
- **Ficha de la canción** y **pulso del año**, con imagen para compartir.
- **Listas de Spotify** en la Biblioteca.
- **Editor de canciones locales:** nombre, artista, portada y letra (`.lrc`).
- **Cambiar de canción con el volumen**, con la pantalla apagada. Viene apagado.

### Cambiado

- **Gota se mide sola.** El nivel ya no sale solo de la memoria y los núcleos:
  arranca prudente, cuenta los cuadros que llegan tarde y baja si hace falta.
- **«Mezclar» ya no saca a Gota.** El tocadiscos, las ondas y «MIX» viven ahí.
- **Inicio** con carrusel, aleatorio que descubre y radios sin repetidas.
- **Ajustes** por grupos. El ecualizador quedó en español.
- **Entrar a Spotify** usa el navegador real del teléfono, como en Echo, en vez
  de uno escrito a mano que Google rechazaba.
- **El recorrido de bienvenida** suma «Conecta tu Spotify», opcional.

### Corregido

- Los graves altos ya no distorsionan y mover una banda no hace saltar la canción.
- La app ya no se cierra si la red se cae en un hilo de fondo.
- El botón de play del audífono, el Bluetooth o el carro responde con la app sin
  sonar.
- Al cambiar la calidad, ya no se usa lo guardado en la calidad anterior.
- El interruptor de Canvas vuelve a Ajustes › Apariencia. En un teléfono sencillo
  venía apagado y no había cómo prenderlo.
- Cambiar el ícono en el recorrido de bienvenida ya no lo empieza de cero.

---

## [2.2.0] — 2026-12-13

### Añadido

- **Avisos desde la Sala.** Una tarjeta arriba en Inicio y, si la app está
  cerrada, una notificación. La app solo lee el aviso.
- **Reporte de fallas, estadísticas de uso y nombre.** Tres interruptores que
  vienen prendidos y se apagan en Ajustes → Privacidad. Cloudflare solo guarda.
  El nombre lo ve solo CG. Las fallas y los días de uso se borran a los 90 días;
  el registro, si el teléfono no abre la app en 12 meses.
- **La app se aligera.** Con red lenta la canción arranca antes, y en un
  teléfono justo el cristal pesa menos.

### Cambiado

- **Privacidad.** La política deja de decir «sin analítica». El detalle está
  en `PRIVACY_POLICY.md`.

### Corregido

- La búsqueda se abre al primer toque.
- Las sugerencias ya no desaparecen con la sesión iniciada.
- La canción de estudio sale primero.
- La tarjeta del artista ya no muestra la duración como si fuera el artista.
- El teclado se queda abierto mientras se escribe.

## [1.3.2] — 2026-10-08

La versión oficial de esta tanda. Trae todo lo de la 1.3.1, que casi nadie
llegó a bajar, y le suma un TV con navegador más seguro.

### Añadido

- **TV con navegador, más seguro.**
  - El código del TV vence a los 5 minutos, con una cuenta regresiva en
    pantalla. El servidor tampoco acepta uno vencido.
  - «Enlazar otro teléfono» en el TV pide confirmación, para la música y
    desconecta de verdad al teléfono anterior, que se entera.
  - El teléfono y el TV se mandan un latido: si uno se pierde, el otro lo dice
    en pantalla en vez de seguir como si nada.
  - Un solo teléfono por TV a la vez.
  - Un TV recordado que no se usa en 30 días se olvida solo.
- **Pantalla de enlace del TV nueva**, con el código en fichas, el QR con su
  anillo de vigencia, el estado del servidor y botones con íconos.
- **Estado del sistema** en `lifemusic.pages.dev/estado`. También dice
  «Servidor en línea» en el TV y en la hoja de transmitir.

### Cambiado

- El botón de transmitir aparece siempre que tengas un TV con navegador
  enlazado, y la hoja te dice si ese TV está en línea.

### Corregido

- La barra de progreso del TV con navegador se quedaba en cero hasta la
  segunda conexión.
- Si el TV con navegador se cerraba, el teléfono seguía «transmitiendo» sin
  avisar.

## [1.3.1] — 2026-10-07

### Añadido

- **Temas PRO del TV: Atardecer y Tocadiscos.** Atardecer pone un paisaje que
  cambia con la hora: amanecer en la mañana, atardecer en la tarde y noche con
  luna. Tocadiscos pone tu carátula a girar en la etiqueta de un disco de
  verdad, en dos fotos: V1 de cerca y V2 en plano abierto. Están en la tercera
  fila de temas de la hoja de transmitir.
- **Life Music TV en el navegador.** Para los TV sin Cast ni DLNA pero con
  navegador:
  - abre `lifemusic.pages.dev/tv` en el TV, que muestra un código y un QR;
  - en el teléfono, toca transmitir → **TV con navegador** y escribe el código,
    o escanea el QR con la cámara, que abre Life Music con el código puesto;
  - el TV se acuerda del teléfono para la próxima vez;
  - la página revisa qué puede hacer el navegador del TV y se adapta;
  - tiene botón de pantalla completa.
- **Actualizador renovado.**
  - Cada versión llega con su imagen y sus novedades, en una hoja con
    «Actualizar ahora» y «Más tarde» (que espera 3 días).
  - En los teléfonos arm64 la descarga es la versión ligera, de unos 41 MB en
    vez de 70.
  - La descarga muestra MB, velocidad y tiempo restante, sigue donde iba si se
    corta y se verifica antes de instalar.
  - Instala en un paso: si falta el permiso, lo explica y sigue sola al volver.
  - Nuevo **historial de versiones** con pastillas, en Ajustes →
    Actualizaciones, y la opción «Descargar solo con wifi».
- **Cambios sin cortes.** Si suena una canción y eliges otra (desde la
  búsqueda, un álbum, una lista o Inicio), la que suena baja suave y la nueva
  entra subiendo, en vez del corte en seco. Se apaga en Ajustes → Reproductor →
  «Fundido al elegir otra canción».
- **Califica Life Music.** Una pregunta con estrellas, sin registrarte en nada,
  que aparece cuando ya llevas unos días usando la app (una vez por versión).
  Con 4 o 5 estrellas puedes darnos una estrella en GitHub o compartir la app;
  con menos, contarnos qué mejorarías. También está en Ajustes → Acerca de.
- **Prerregistro del nuevo concurso.** Vuelve la copa a Inicio, con el video
  del concurso, el premio (un **JBL PartyBox 330**) y el contador de personas
  prerregistradas. Solo se pide nombre y correo, y nunca hay una lista pública.
  Cuando lleguemos a 100, empieza un concurso por misiones. Bases en
  `lifemusic.pages.dev/concurso/bases`.

### Cambiado

- La **política de privacidad** explica la calificación, el prerregistro y el
  relevo del TV: solo sale algo cuando tocas el botón.

## [1.3.0] — 2026-09-27

### Añadido

- **Widgets de Life Music**, en lugar de los heredados de Echo (morado
  genérico, igual para toda canción). Los pinta `widget/PintorDeWidgets.kt`
  en la CPU, una vez por canción:
  - **Ambiente** (2×2, 4×1 y 4×2; cambia de diseño al estirarlo): el fondo es
    la carátula desenfocada y saturada con un velo, la línea del saludo de la
    hora con el estado («Buenas noches · Sonando»), barra de progreso y botones
    de cristal; el play es cuadrado suave sonando y redondo en pausa, del
    color de la carátula.
  - **Cristal líquido** (4×2, nuevo): la carátula a sangre y el reproductor en
    una cápsula de vidrio con el mismo cristal del mini reproductor —el
    sombreador de refracción de la app portado a la CPU: desenfoque,
    vibrancia, lente con perfil circular y profundidad, aberración cromática,
    tinte, filo de luz y sombra—, con los ajustes de Liquid Glass del usuario.
  - **Tocadiscos** (2×2): un vinilo con surcos y reflejos y la carátula de
    etiqueta, con los controles en cristal oscuro.
  - **Tu música** (4×2, antes «Listas»): mezclar Me gusta, Me gusta,
    Descargas y Buscar. El de Listas mandaba al servicio una acción que nadie
    atendía: tocar una lista no hacía nada.
  Los widgets ya puestos pasan solos al diseño nuevo.
- **Calidad de audio de verdad.** En Ajustes → Reproductor (y en la hoja de
  audio del reproductor): **Automática** (por defecto), **Alta** (Opus ~160
  kbps), **Normal** (~70 kbps) y **Baja** (~50 kbps). Antes solo existía
  «Opus», siempre la más alta, y la opción ni se podía tocar. Automática
  empieza en alta con Wi-Fi y en normal con datos o hotspot, y si una canción
  se corta en plena reproducción las siguientes bajan un escalón (dos cortes:
  baja); a los 10 minutos sin cortes vuelve a subir. El ahorro de datos ahora
  sí baja la calidad. Las descargas siguen en alta. Quien tenía guardado
  «Opus» pasa a Automática.

- **Temas del TV.** En la hoja de Reproducir en…, mientras se transmite a
  nuestro receptor, «Tema en el TV» con seis tarjetas con vista previa
  dibujada: **Ambiente** (el de siempre), **Cristal líquido**, **Escenario**,
  **Vinilo**, **Galería** y **Nocturno**.
  El TV cambia al instante con un fundido y el tema queda guardado
  (`CastTemaKey`); se manda al conectar, tras el «listo» del receptor.
- **Cristal líquido en la GPU** (`web/cast/cristal.js`, WebGL 1, se descarga
  solo al elegir el tema). La carátula en grande detrás, moviéndose despacio y
  respirando con el golpe, con las luces encima; los paneles de la carátula y
  de la letra son vidrio con **refracción real** en el canto (SDF del
  rectángulo redondeado y perfil circular), aberración cromática, desenfoque
  por mipmaps, vibrancia, tinte, brillo especular según el ángulo y sombra.
  Hereda la configuración de Liquid Glass del usuario en la app (tinte,
  opacidad, vibrancia, altura y fuerza de la lente, aberración, profundidad y
  desenfoque). Las carátulas se fundan entre canciones. Sin WebGL, un vidrio
  2D de respaldo. Medido en AirScreen (Motorola): 16,7 ms por fotograma.
- **Escenario**, para fiestas: una sola línea enorme al centro, palabra a
  palabra con el brillo del color más vivo de la carátula; la siguiente
  pequeña debajo; la canción en una esquina; el fondo golpea más fuerte y hay
  un destello en cada beat. Sin letra, el título ocupa la línea.
- **Vinilo:** un disco que gira a 33⅓ con la carátula de etiqueta; arranca y
  se frena como un plato de verdad, el brazo baja al sonar y se levanta en
  pausa, el reflejo se queda quieto mientras el disco pasa por debajo. Letra
  en serif color crema, con grano y viñeta cálidos.
- **Galería:** la carátula como un cuadro que flota despacio, el título fino y
  una sola línea de letra, sobre la carátula difuminada a pantalla completa
  (pintada una vez por canción a 64×36). Sin luces animadas: el más liviano.
- **Nocturno:** negro de verdad, la hora grande, la fecha en el idioma del
  teléfono, la línea que suena y la canción en pequeño; todo se corre un poco
  cada minuto para no marcar las pantallas OLED.
- **Transmitir por DLNA/UPnP** (la mayoría de los TV Samsung, LG y Sony,
  AirScreen, Kodi, muchos parlantes). Se buscan por SSDP
  (`cast/DescubridorDlna.kt`) y salen en la hoja de Reproducir en… con la
  etiqueta «DLNA», junto a los Chromecast. Se manejan por SOAP
  (`cast/Upnp.kt`, `cast/SesionDlna.kt`): cargar con la ficha DIDL-Lite
  (título, artista, álbum y carátula), play, pausa, saltar y volumen; el
  estado se pregunta cada segundo y al terminar una pista avanza la cola del
  teléfono. El audio se lo entrega al TV **un servidor HTTP pequeño dentro
  del teléfono** (`cast/ServidorLocal.kt`, con Range y un token por sesión):
  el TV no le habla a YouTube, así que no le afectan las URL atadas a la IP
  del teléfono (IPv6) ni le hace falta HTTPS. Si el aparato no acepta
  Opus/WebM (lo dice su `GetProtocolInfo`; AirScreen, por ejemplo), el
  teléfono pide a YouTube la versión **AAC** y sirve esa
  (`YTPlayerUtils.playerResponseForPlayback(preferirAac)`).

### Arreglado

- **Las canciones tardaban mucho en empezar.** Antes de sonar, cada canción
  hacía en fila: generar un PoToken (fallaba siempre: `po_token.html` nunca
  estuvo en Life Music, y aun así arrancaba un WebView oculto), pedir WEB_REMIX
  (solo para metadatos), pedir VISIONOS, reextraer todo con NewPipe (su
  resultado se descartaba) y probar la dirección. Ahora hay un camino rápido:
  VISIONOS primero y WEB_REMIX en paralelo; NewPipe solo si YouTube no da la
  dirección directa; sin WebView si falta la plantilla. Medido en el emulador:
  de ~4,1 s a 0,4–1,1 s antes del primer byte (en un radio de 32 bits la
  diferencia es mucho mayor). Si el camino rápido falla, sigue el completo de
  siempre.
- Tras un corte por red, el reproductor espera 4 s de audio (no 2) antes de
  seguir: menos cortes seguidos de medio segundo.
- **Los widgets gastaban batería:** mientras sonaba la música se redibujaban
  enteros (con la carátula) cada 200 ms. Ahora solo cuando algo cambia, las
  imágenes viajan una vez por canción y la barra avanza cada 2 s con una
  actualización parcial.
- **El widget Reconocedor no cargaba en Android 8 a 11:** su fondo usaba
  colores del sistema que solo existen desde Android 12. Además cada widget
  venía declarado dos veces (herencia de Echo).
- **Los atajos del icono iban cruzados:** «Buscar» abría la Biblioteca y
  «Biblioteca» caía en Inicio.
- **La app se cerraba al perderse la transmisión con la pantalla apagada**
  (`ForegroundServiceStartNotAllowedException`, 21-09): al devolver la
  música al teléfono desde segundo plano, Android no deja que el reproductor
  pase a primer plano. Ahora, si la conexión se cae con la app en segundo
  plano, la música vuelve al teléfono en pausa; si lo pide el usuario (hoja o
  notificación), sigue sonando.

## [1.2.0] — 2026-09-21

### Añadido

- **Life Music en tu TV (Google Cast, sin el SDK de Google).** La variante
  publicada es la `foss` (sin servicios de Google, como promete la política de
  privacidad) y hasta hoy su botón de Cast era un hueco. Ahora habla el
  protocolo de Cast directamente (`cast/CastCliente.kt`: TLS al 8009, tramas
  protobuf `CastMessage`, JSON por espacio de nombres —conexión, latido,
  receptor, media—) y encuentra los aparatos por mDNS con el `NsdManager` de
  Android (`cast/DescubridorCast.kt`). Le carga al receptor la canción con
  título, artista, álbum y carátula; el teléfono queda de mando: pausa, salto,
  búsqueda y volumen del aparato. La cola vive en el teléfono: cuando el
  receptor termina una pista se avanza la cola local y se carga la siguiente.
  Al desconectar, la música vuelve al teléfono donde iba. Probado contra
  AirScreen y contra un Google TV real (onn. 4K).
- **El modo ambiente en el TV (receptor propio).** `web/cast/`, la página que
  el TV carga cuando el teléfono lanza la app de Life Music (registrada en la
  consola de Cast, ID público `1D9B6EDB`). El audio lo reproduce el TV con el
  reproductor de la Cast Application Framework; por un canal propio
  (`urn:x-cast:com.cglabs.lifemusic`) el teléfono manda los colores de la
  carátula, el **tempo**, el **canvas** y la **letra sincronizada** (palabra a
  palabra si la hay). El TV dibuja el mismo fondo que el modo ambiente del
  teléfono (las seis luces de `AmbientGlowBackground`, misma rotación de
  colores) latiendo al tempo real; carátula grande con el canvas encima (los de
  Apple, en HLS, por hls.js), título, artista, barra y la letra con la línea
  viva al centro. **Transiciones** al cambiar de canción (carátula fundida,
  título que sale y entra, paleta que se funde en 1,2 s) y **bienvenida** con
  el logo, «Buenas noches» según la hora del TV y el estado del teléfono.
  **El saludo de entrada de la app, en el TV:** al conectar, el teléfono manda
  la misma frase que recibe al abrir la app y el TV la muestra a pantalla
  completa antes de la primera canción. Si el receptor no conoce la app, cae
  solo al reproductor por defecto: audio y ya.
- **Tempo bajo demanda al transmitir.** Solo Automix analizaba el tempo; sin
  análisis el TV respiraba a un ritmo fijo. Ahora el teléfono analiza la
  canción al transmitirla y le manda el tempo en cuanto está.
- **Botón de Cast en la barra de Inicio**, solo cuando hay un receptor en la
  red o ya se transmite. La búsqueda mDNS corre con la app en primer plano.
- **Diagnóstico de ida y vuelta.** «Copiar diagnóstico» en la hoja de
  Reproducir en… incluye lo que el TV cuenta por el canal propio (versión de
  la página, canvas, rendimiento en ms por fotograma, modo ligero).

### Cambiado

- **Barra de Inicio más limpia.** Historial y Estadísticas en un solo botón con
  menú; el reto de la semana desaparece.
- **El reto de septiembre queda apagado** (`Concurso.ACTIVO = false`): sin
  trofeo, sin chapita de puesto, sin recordatorios ni llamadas al servidor. El
  código se queda para el próximo.
- **Receptor pensado para el TV flojo.** Sin desenfoque CSS de pantalla
  completa, fondo a 24 fps (12 en pausa), lienzo de 384×216 y **modo ligero**
  automático (15 fps, lienzo menor) si el aparato va por debajo de ~22 fps
  sostenidos. hls.js con búfer corto.
- **Cambiar de canción transmitiendo tarda menos:** la URL del audio que ya
  resolvió el reproductor local vale para el TV, sin otra ida al servidor.

### Arreglado

- **La canción nueva arrancaba a mitad al transmitir.** Al tocar una canción
  de una lista se hacían dos cargas; la segunda llegaba con la posición de la
  canción anterior, que aún sonaba en el TV. Ya no se repite la carga, y
  mientras se pide una canción nueva no se toma la posición de la vieja.
- **El TV se quedaba sin mando al apagar la pantalla.** Transmitiendo, el
  reproductor local está en pausa y el servicio baja de primer plano; a los
  5 s de apagar la pantalla Android cerraba los sockets de la app. Ahora un
  servicio en primer plano propio («Sonando en X», con «Devolver la música al
  teléfono») mantiene la app viva, y si el socket se cae igual, el teléfono se
  vuelve a enganchar a la sesión del TV sin recargar la canción.
- Los canvas de Apple (HLS) no se veían en el TV; la letra desaparecía a los
  2 s por confundir la URL del audio con otra canción; el receptor nunca
  llegaba a «listo» por un evento inexistente de CAF.

## [1.1.10] — 2026-09-19

### Añadido

- **Sonido envolvente (experimental).** Tres etapas propias dentro de la
  cadena de audio, donde ninguna capa del fabricante las pisa: **amplitud**
  estéreo (mid/side con compensación de ganancia), **crossfeed** de
  auriculares (0,35 ms de retardo y agudos recortados, como llega el sonido
  al oído lejano) y **sala** (seis reflexiones tempranas cruzadas y una cola
  Schroeder con amortiguación, en tres tamaños). Presets Auriculares, Estudio,
  Sala y Concierto, tres deslizadores y tamaño de sala; apagado de serie.
  Todo O(1) por muestra, sin FFT. Medido en `SurroundTest` con tonos y
  ráfagas: el lado sube y el centro no, el crossfeed cruza graves y no
  agudos, la cola decae y se extingue, y apagado el buffer sale bit a bit.
  No es Dolby ni se llama así: es DSP de la casa. Debajo, una fila abre el
  panel de efectos del teléfono (en Samsung, su Dolby Atmos), que se aplica a
  Life Music como a cualquier app.
- **Anuncio del ganador del reto.** CG lo escribe en el servidor (dos
  columnas nuevas, parche `supabase/concurso_anuncio.sql`) cuando esté
  verificado, y la app lo lee al abrir el reto o al arrancar tras el fin:
  tarjeta con el ganador y su texto arriba de la clasificación, y una
  notificación una sola vez a quien participó («¡Ganaste!» si es él). Se puede
  corregir o retirar sin publicar nada. El módulo sigue visible siete días
  tras el fin (antes tres) para que el anuncio llegue.
- **Modo ambiente, segunda pasada** (de probarlo CG en el teléfono):
  - **El fondo oye la música.** Un medidor de nivel al final de la cadena de
    audio (no toca el sonido; apagado no lee ni una muestra) mide lo que
    suena, y las manchas de luz laten con los graves y se avivan con el
    volumen. Antes giraban a reloj, sordas. Con las animaciones del sistema
    apagadas, se quedan quietas.
  - **Reposo nocturno, al estilo Always On Display.** Tras un rato sin tocar
    (60 s de serie, de 15 a 300) la pantalla se pone en **negro** —en AMOLED
    son píxeles apagados: ahorra más que solo bajar el brillo— y quedan la
    hora, grande y fina arriba, y la letra debajo, tenue (cada una con su
    interruptor; sin letra, la hora al centro). El fondo, la carátula y el
    canvas se van, así el vídeo se libera y deja de moverse; el medidor de
    nivel se apaga. El brillo de la ventana baja al 10 %. Cualquier toque o
    tecla despierta.
  - **Indicador de volumen nuevo.** Corto y centrado en vez de una línea de
    borde a borde; en reposo desaparece del todo. Estilo *Deslizante* (asoma
    por el borde al usarlo y se retira, como en iOS), *Fijo* o *Oculto*.
  - **Teclas físicas sin panel del sistema.** En el modo ambiente, las teclas
    de volumen las atiende la app: cambian el volumen sin la interfaz de
    Android, y solo se ve nuestro indicador, que además ahora sí se entera del
    cambio (antes se quedaba con el nivel viejo).
- **Clip.** Un vídeo corto del modo ambiente para las historias, sin grabar
  pantalla: la app dibuja cada fotograma fuera de pantalla —fondo de manchas
  con los colores de la carátula, carátula, letra con la palabra viva, título
  y artista arriba, progreso y la firma «Life Music» abajo— y lo codifica a
  MP4 (H.264, 1080p a 30 fps) con el códec del teléfono; 15 s salen en unos
  segundos. Desde el menú del reproductor o el botón del modo ambiente:
  duración (10/15/30/60 s), vertical 9:16 u horizontal, con o sin letra, y si el
  fondo y la carátula laten con los graves (la carátula quieta de serie). El
  audio va apagado de serie —Instagram silencia música con derechos y pone la
  canción oficial desde su biblioteca— y se enciende para WhatsApp. Compartir
  a cualquier app o guardar en Películas › Life Music. La marca personal no va
  en el clip: solo la app, como pidió CG.
  - **El tramo se elige en la letra.** Pulsación larga sobre una línea →
    seleccionar → Compartir → «Crear clip con este tramo»: el clip arranca en
    la primera línea marcada y dura hasta la siguiente (de 5 a 60 s). Desde
    el menú sin selección, arranca donde va la canción.
  - El horizontal reparte como el modo ambiente: carátula a la izquierda,
    letra a la derecha.
  - El fondo de manchas se dibuja a un cuarto de resolución y se escala: 30 s
    de vídeo salen en 10 s (antes 55 s para 23 s).
  - **Hasta 60 s** (chips 10/15/30/60), y en la letra se pueden marcar hasta
    10 líneas (antes 5), que también valen para la tarjeta de imagen.
  - **Grabar el modo ambiente.** Segunda manera, solo desde el botón de clip
    del modo ambiente: en vez de la tarjeta dibujada, graba lo que se ve, tal
    cual, como una grabación interna: cuenta atrás 3-2-1 y captura desde donde
    va la canción hasta agotar el tiempo elegido o tocar «Detener»; si la
    canción cambia, se pausa o se busca dentro de ella, termina ahí (el audio
    ya no cuadraría). Sin permiso de grabar pantalla ni marca del sistema: se
    copia la ventana de la app fotograma a fotograma (`PixelCopy`) a un
    codificador H.264 en su hilo, 30 fps, 1920 de ancho apaisado o 1080
    vertical con la proporción de la pantalla. La cuenta atrás y el REC van en
    otra ventana y no salen en el vídeo; el reposo nocturno se aplaza mientras
    se graba. El audio se saca de la canción (el tramo que sonó, por posición)
    y se une al final sin recodificar el vídeo (`Remezclador`). Al terminar, la
    hoja del clip vuelve con el resultado para compartir o guardar.
  - **Mantener pulsado el botón de clip** del modo ambiente cuelga un mini menú
    con las duraciones (10/15/30/60 s): se desliza con el mismo dedo y al
    soltar encima de una graba directo, con audio (encendido de serie para la
    grabación; se apaga en la hoja y se recuerda). Un toque corto abre la hoja
    completa, que ahora tiene scroll (en horizontal no cabía y el boton de
    grabar quedaba fuera de alcance). Lo pidio CG: el menor número de pasos.
- **Boletín de actualización grande.** La cabecera del boletín lo dice con
  estrella («Actualización grande»), y abre con los clips, la grabación del
  modo ambiente, el envolvente y el ganador; en «además», el corazón y los dos
  arreglos.
- **Guía interactiva de novedades.** La primera vez que se llega a una
  pantalla con algo nuevo, un velo con un recorte señala el control y una
  tarjeta dice que hacer; el paso se da por probado cuando el usuario hace el
  gesto de verdad (el control avisa) o al tocar «Siguiente», y «Saltar» cierra
  la guía. No intercepta toques fuera de la tarjeta: la gracia es probar sobre
  el control real. Tres guias, una vez cada una: modo ambiente (clip con
  pulsación larga, controles en la carátula y reposo, volumen en el borde),
  letra (seleccionar lineas y compartir como tarjeta o clip) y corazón
  (mantener para descargar). Mientras hay guía, el ambiente no entra en reposo.
- **Mantener pulsado el corazón descarga la canción y la marca favorita**,
  con corazones que suben flotando desde el botón (dibujados en una capa
  encima de todo: el estallido dentro del botón quedaba recortado por su
  círculo y no se veía) y un aviso corto. El toque sigue siendo favorito a
  secas. En los dos diseños del reproductor.

### Corregido

- **El ecualizador tiraba la app al guardar un perfil** (desde que se separó
  en módulos): el módulo `:playback` no aplicaba el plugin de
  kotlinx.serialization, así que `SavedEQProfile`, `ParametricEQBand` y
  `FilterType` no tenían serializador generado y `encodeToString` moría con
  «Serializer for class 'f' is not found» (obfuscado; leido de la pantalla de
  error del teléfono y destrazado con el mapping). Ahora el plugin está, y
  guardar o borrar perfiles ya no puede tirar la app: si fallara, el cambio
  vive en memoria y queda en el registro.

- **El reproductor se quedaba «congelado» al saltar canciones rápido** (de
  Echo, de siempre): carátula de fondo, barra de abajo, y ni título, ni
  tiempo, ni controles. La fábrica de reproductores publicaba en el flujo que
  sigue la interfaz **cada** reproductor que creaba, y esa fábrica también
  crea el secundario del crossfade, el que precarga la siguiente canción 3 s
  antes de la transición. La interfaz se colgaba de ese secundario (por eso a
  veces mostraba la siguiente canción antes de tiempo) y, si se saltaba
  mientras existía, el servicio lo vaciaba y lo soltaba: la pantalla recibía
  «sin canción» de un reproductor muerto y se quedaba así hasta el siguiente
  crossfade. Ahora solo se publica el principal (al arrancar y en el relevo), y
  `PlayerConnection` ignora avisos de cualquier otro reproductor y vuelve al
  principal por su cuenta.
- **Canciones descargadas: el clip salía mudo y Automix no las analizaba.**
  Para leer el audio de una canción se pedía con el id pelado, sin esquema, y
  Media3 lo tomaba como ruta de fichero local (`ENOENT`). Con las que se
  reproducen en línea no se notaba porque el resolvedor sustituye la URI por
  la real; con las descargadas, que se sirven de la caché tal cual, moría al
  abrir. Ahora se usa la misma URI semilla que el reproductor
  (`playbackSeedUri`), tanto en el clip como en el analizador de beats, y una
  copia que se corta a medias se conserva: el clip sale mudo solo si el tramo
  no llega al 90 %.

## [1.1.9] — 2026-09-18

### Cambiado

- **Modo ambiente, primera pasada propia.** La pantalla venía de Echo tal
  cual; ahora tiene tres cosas nuestras, cada una con su interruptor en
  Ajustes → Apariencia → Modo ambiente:
  - **Zona de volumen.** Antes, cualquier arrastre vertical cambiaba el
    volumen, y bajar la barra de notificaciones o un roce lo bajaba sin
    querer. Ahora el volumen solo se toca dentro de una franja al borde
    derecho (o izquierdo, o ninguna), con su propio indicador discreto en vez
    del panel del sistema. El barrido horizontal para cambiar de canción
    sigue en toda la pantalla.
  - **Canvas en la carátula.** Si la canción tiene canvas, el vídeo se
    reproduce dentro del recuadro de la portada; si no, la carátula de
    siempre. Respeta el interruptor general de canvas del reproductor.
  - **Controles al tocar.** Un toque en la carátula asoma anterior, pausa y
    siguiente en una banda que sube por el borde inferior de la portada, sin
    moverla, como si la cortara. Tres estilos (corte sólido, suave, limpio) y
    los segundos que tardan en esconderse (de 2 a 15; cinco de serie). El
    doble toque para pausar sigue funcionando.
- «Ambient Mode» en el menú del reproductor ahora se llama «Modo ambiente».
- **Cierre del reto de la semana.** La app ya sabe que el reto terminó, no
  solo que «quedan 0 días»:
  - A la medianoche del último día (hora de Bogotá) el contador en vivo se
    para en seco: lo que suene después no se suma ni se muestra sumando.
  - La pantalla pasa a **Resultado final**: la tarjeta lleva esa etiqueta y las
    fechas del reto, la cifra es la confirmada por el servidor, el ranking se
    titula «Clasificación final» y el botón dice «Compartir resultado». Quien
    no participó ve una nota de cierre en vez de un hueco.
  - La chapita del puesto en el mini-reproductor y el interruptor del
    recordatorio desaparecen al terminar (el recordatorio ya no se programaba).
  - El servidor ya rechazaba minutos fuera de fecha; esto es lo que faltaba en
    el teléfono. El módulo sigue ocultándose solo el día 22.

## [1.1.8] — 2026-09-17

Dos cosas pequeñas para la semana del reto, que es esta. Todo lo demás sigue
igual que en la 1.1.7.

### Añadido

- **Tu puesto en el mini-reproductor.** Junto a los controles, una chapita con
  el trofeo y «#11». Se mueve sola con cada envío al ranking —cada pocos
  minutos mientras suena algo y al acabar cada canción— y da un brinco cuando
  subes de puesto. Solo existe mientras dura el reto y si estás inscrito; el
  día 22 desaparece sin dejar rastro.

- **Recordatorio diario a las 8 de la noche.** Una notificación para quien
  está inscrito: cuánto llevas hoy, cuánto te queda hasta el tope de 6 horas
  y tu puesto. Al tocarla se abre el reto en tu fila. Calla si ya llegaste al
  tope, y el último es el del 19. Se apaga con un interruptor en la pantalla
  del reto. Local del todo: lo calcula el teléfono con lo que ya contaba; no
  sale nada nuevo de él.

---

## [1.1.7] — 2026-09-15

Dos cosas que la gente pedía por WhatsApp: poder traerse sus listas de Spotify
teniendo la cuenta con Google, y no tener que ir a GitHub para actualizar.

### Añadido

- **Importar listas públicas de Spotify por enlace, sin iniciar sesión.** Google
  no permite «Continuar con Google» dentro de navegadores incrustados en apps
  —lo reconoce por una cabecera que Android añade a todas sus peticiones— y
  Life Music no lo esquiva. Así que ahora hay otro camino: pegas el enlace de
  cualquier lista pública y la app la lee como lo haría un visitante del
  reproductor web, sin cuenta, y busca cada canción en YouTube Music. Para tus
  «Me gusta» y tus listas privadas sigue haciendo falta entrar; para las
  cuentas de Google hay un botón que lleva a crear una contraseña en Spotify,
  en el navegador del sistema, donde Google sí lo permite.

- **Aviso de versión nueva aunque la app esté cerrada.** Cada 12 horas, solo
  con red, la app mira si hay una versión publicada más nueva y lo dice con
  una notificación, una sola vez por versión. Se apaga en Ajustes →
  Actualizaciones, con el mismo interruptor que la comprobación automática.

- **El actualizador entero en español.** Pantalla, ajustes y notificaciones de
  descarga estaban solo en inglés desde el origen.

### Cambiado

- **Un solo camino para actualizar, dentro de la app.** La ventana de
  «Actualización disponible» del arranque y la notificación abrían la web de
  publicaciones de GitHub en el navegador: un segundo sistema, distinto del
  actualizador de Ajustes, que mucha gente no sabía usar. Ahora las dos
  llevan a esa misma pantalla, que descarga el APK e instala. La ventana sale
  solo cuando existe una versión más nueva que la instalada.

- **La comprobación automática viene activada.** Estaba apagada de serie desde
  que Life Music aún no publicaba versiones; ya publica. Quien la apagó a
  propósito conserva su elección. Y la pantalla del actualizador comprueba
  siempre al entrar: antes, con la automática apagada, decía «tienes la
  última versión» sin haber mirado.

### Corregido

- **Reto de la semana: los minutos extra otorgados a mano se perdían.** Un
  ajuste hecho directamente en el servidor duraba hasta el siguiente envío de
  la app, que recalculaba el total. Ahora hay un bonus aparte que el servidor
  suma siempre.

---

## [1.1.6] — 2026-09-12

Una versión para una semana concreta: el **Reto de la semana**, del 13 al 19 de
septiembre. Todo lo demás sigue igual que en la 1.1.5.

### Añadido

- **Reto de la semana.** Quien más minutos escuche en Life Music entre el 13 y
  el 19 de septiembre gana unos AirPods Pro. Los minutos son los que la app ya
  contaba para Estadísticas —reproducción real, sin pausas, canciones de más de
  30 s—, así que cuentan desde el día 13 aunque uno se inscriba después. Tope de
  6 horas al día, para que gane la constancia y no el teléfono sonando de noche.

  Participar es **opcional y explícito**: un boletín al actualizar lo presenta,
  y solo quien pulsa Participar y se inscribe (apodo público; nombre y correo
  privados, para contactar al ganador) envía algo. Sin inscripción, la app no
  hace ni una petición al servidor del reto. Se puede abandonar cuando se
  quiera y se borra todo. Es la única excepción, temporal, a «no hay servidores
  de CG LABS», y está documentada en la política de privacidad.

  El servidor —una base de datos en Supabase con funciones que validan cada
  envío— decide qué minutos son plausibles: nunca más de los transcurridos del
  día, nunca más del tope, y para los días desde la inscripción el aumento
  entre envíos no puede superar el tiempo real. Una app modificada que diga
  «9000 minutos» no cuela.

  En la app: un trofeo en Inicio con dos anillos —lo que llevas hoy hasta el
  tope, y otro que gira mientras suena algo—, pantalla del reto con la imagen
  de la campaña, tus minutos **en vivo** (la canción que suena cuenta segundo a
  segundo y se suma al acabar), tu puesto, ranking con apodos, reglas, tirar
  para actualizar, y una tarjeta compartible vertical para Instagram y WhatsApp
  con la gráfica de tus siete días. El premio se entrega solo en el
  departamento del Atlántico, y así lo dicen las reglas y la inscripción.

---

## [1.1.5] — 2026-09-11

Primera versión después del vídeo de presentación, con 53 descargas nuevas mirando.
Interfaz primero, español por defecto, y un arreglo que tocaba desde la 1.1.4.

### Corregido

- **«Apple Music Inspired» venía apagado en toda instalación nueva.** En Ajustes ese
  interruptor hace dos cosas —cambia el diseño del reproductor y fija el fondo
  Apple Music— y su valor por defecto estaba escrito a mano en **cuatro sitios**,
  todos en el sentido contrario al que CG pidió. Quien lo tenía encendido era
  porque lo había activado él. Ahora se declara una vez, junto a la clave, y viene
  encendido de serie. Quien ya eligió no nota nada: solo cambia el defecto para
  quien no ha elegido.

- **El interruptor de la bienvenida hacía otra cosa con otro nombre.** Se llamaba
  «Nuevo diseño del reproductor», escribía la preferencia al revés y no tocaba el
  fondo. Ahora es el mismo «Apple Music Inspired» que en Apariencia, con el mismo
  icono y las mismas dos acciones. Sin dos verdades. Error de la 1.1.4; lo
  encontró CG usando la app.

- **El texto del reproductor era ilegible sobre carátulas claras.** Los fondos que
  salen de la portada —Apple Music, degradado, difuminado— no llevan velo, y el
  texto era blanco fijo: con una portada blanca daba gris sobre gris, y lo pendiente
  de Life Line, al 42 %, desaparecía. Ahora el color del texto se decide por la
  luminancia real de los colores extraídos de la carátula. Afecta a todo el texto
  del reproductor, no solo a Life Line, porque el problema era de todos.

### Añadido

- **Saludo de entrada.** Al arrancar en frío, antes de Inicio, la aplicación te
  recibe con una frase: sabe la hora —«Buenos días», «Buenas noches»— y cuánto hace
  que no abres, y nada más, sin nombre ni cuenta. Se va sola en 1,6 segundos o
  antes si tocas; nunca bloquea la reproducción, que arranca detrás. Es la voz de
  Life Line saliendo del reproductor: la app habla también en la puerta.

  Veintiséis frases en español con su par en inglés, distinta en cada arranque y
  sin repetir ninguna de las tres últimas. Con su interruptor en Apariencia, y no
  se muestra si el sistema tiene las animaciones desactivadas ni cuando va a salir
  la bienvenida de primer arranque.

- **Boletín de versión.** La primera vez que arranca una versión tras
  actualizar, un boletín a pantalla completa cuenta lo nuevo —en esta, «Presentamos
  Automix»: modos, estilos, dónde está— y se puede releer en Ajustes →
  Actualizaciones → Versión. Va dentro de la app, en español e inglés, sin
  depender de la red. La bienvenida ya solo sale en instalaciones nuevas: antes
  salía también en cada actualización, como si el usuario no la hubiera visto.

### Automix: de fundido de radio a transición de DJ

- **Un filtro de verdad en cada plato.** Automix ejecutaba toda transición como
  un fundido de volúmenes con un shelf de graves de −10 dB. Ahora cada plato
  lleva un filtro de estado variable de **24 dB por octava**, paso bajo y paso
  alto, con el corte deslizándose geométricamente para que nunca se oiga un
  salto. Es el efecto que hace que una mezcla suene a DJ, y no lo teníamos.
  Portado de BitChord, con su copyright intacto, bajo la misma GPL-3.0.

- **Dos estilos de transición, elegidos por el material.** Con tempos a menos del
  4 % de distancia, **blend**: mezcla al beat y los graves cambian de mano una sola
  vez, en el 70 % del solape. Con tempos más lejanos, **barrido**: el paso bajo se
  cierra sobre la saliente hasta una cama de 300 Hz mientras la entrante entra
  pasada por alto y se va abriendo. Nadie elige el efecto: lo decide la distancia
  de tempo entre las dos pistas.

- **Tres niveles en vez de dos, y ya no es todo o nada.** Antes, si la pista
  entrante no tenía análisis o su confianza era baja, se tiraba el plan entero y
  caía a un fundido plano —ese era «a veces suena brusco»—. Ahora hay un nivel
  intermedio, **asistido**: no estira el tempo ni alinea el beat, pero ancla la
  salida a frase de la saliente y conduce el barrido de filtro. Sigue sonando a
  DJ aunque falte la mitad de la información.

- **Modo de mezcla: «Canción completa» de serie, «Modo DJ» a elección.** El
  motor saltaba la intro de la pista entrante —7, 14 segundos— porque solo mide
  energía, y una intro de acordeón o de metales es más floja que el coro. Eso es
  criterio de cabina, no de quien escucha una salsa entera. Ahora el análisis
  guarda también dónde **empieza** a oírse la música (antes solo dónde acaba), y
  en «Canción completa» la entrante arranca ahí: se salta el silencio digital de
  la subida y nada más, y la saliente se lleva su mambo entero. «Modo DJ» es lo
  de antes: entra al cuerpo y sale en el outro. Y por si alguien quiere mandar,
  **Estilo de transición**: automático, blend, barrido de filtro, plano o
  **«Cierre y arranque»**: la saliente se cierra con el filtro hasta callarse
  (8 beats) mientras la siguiente arranca por su principio y sube limpia debajo,
  entera justo cuando la otra calla. Cuándo empieza a subir se elige con un
  deslizador (de serie, a la mitad del cierre). Mientras se cierra, la
  notificación y la barra siguen contando la verdad, porque el relevo ocurre al
  final y no al empezar. Todo en el bloque de Automix (Beta) de Ajustes, que
  además ya está en español.

- **Life Line cuenta el estilo, no solo que hay transición.** «Fundiendo las
  notas…» solo en blend; «Cerrando el filtro…» en barrido; «Cambiando de
  pista…» en fundido plano. Antes decía «Mezclando…» en cualquier caso.

- **Cada transición queda registrada** —estilo, o motivo del fundido plano— en el
  teléfono, y la pantalla de depuración de Automix resume las últimas cincuenta.
  Es lo que permite seguir mejorándolo con datos.

- **Medido, no supuesto.** El filtro se verificó con tonos en pruebas de JVM: 0 dB
  en la banda de paso, −48 dB a dos octavas del corte. Las curvas de conducción
  tienen sus propias pruebas en los puntos que importan.

### Interno

- Se retira `AutomixDuckAudioProcessor`, el shelf de graves del proyecto de
  origen: el paso alto del filtro nuevo hace su trabajo, mejor.
- Base de datos 44 → 46: `beat_info` gana `contentEndMs` y `contentStartMs`. Las
  filas antiguas se reanalizan una vez, solas, la primera vez que suena la pista.

---

## [1.1.4] — 2026-09-07

### Corregido

- **Pulsar «Instalar» en la pantalla de actualización cerraba la aplicación.**
  La variante FOSS borraba del manifiesto el permiso `REQUEST_INSTALL_PACKAGES`
  —el proyecto de origen lo hacía porque F-Droid prohíbe que una aplicación se
  actualice a sí misma—, pero el actualizador seguía ahí y seguía llamando a
  `canRequestPackageInstalls()`, que lanza `SecurityException` cuando el permiso
  no está declarado.

  El resultado era el peor posible: la edición que se publica es justamente la
  FOSS, así que la función estrella del proyecto se estrellaba en el último paso,
  después de descargar los 66 MB.

  Life Music no está en F-Droid: se distribuye por GitHub y su actualizador es
  parte del proyecto. El permiso se conserva ahora también en la edición FOSS, y
  el comentario del sabor, que seguía prometiendo compatibilidad con F-Droid, dice
  ya lo que hay. Aquí «FOSS» significa «sin servicios de Google», nada más.

- Instalar ya nunca cierra la aplicación aunque el sistema se niegue: si algo
  falla se avisa y el APK descargado sigue donde estaba, listo para reintentar.

- **El logotipo de CG LABS podía quedar invisible.** Venía por recursos —negro en
  `drawable/`, blanco en `drawable-night/`— y Android elige esa variante según el
  tema del **sistema**. Con la aplicación en oscuro y el sistema en claro salía
  negro sobre negro. Ahora se tiñe con el color de contenido del tema real.

### Cambiado

- **Rediseño de la introducción de bienvenida.** Deja de ser una sucesión de
  pantallas quietas:

  - **Las barras del sistema ya no salen grises.** Un diálogo abre su propia
    ventana y esa ventana no heredaba el borde a borde de la aplicación. Ahora el
    color llega hasta el borde, y el tono de los iconos se decide por la
    luminancia del fondo real de la aplicación, no por el tema del sistema.
  - **Fondo con dos manchas de luz que derivan despacio**, tomadas del color del
    tema: con color dinámico activado, la bienvenida ya es del color del teléfono
    de cada uno.
  - **Insignia animada** en el saludo: dos estrellas blandas girando en sentidos
    opuestos con el icono encima. El giro contrario es lo que da profundidad.
  - **Entrada escalonada**: cada bloque llega un poco después del anterior.
  - Nada de esto se mueve si el sistema tiene las animaciones desactivadas.

- **Paso nuevo de preajustes.** Tema, color dinámico, fondo del reproductor y
  nuevo diseño del reproductor, elegibles sin salir de la introducción. Son los
  ajustes que se tocan el primer día, y mandar a buscarlos a un menú que todavía
  no se conoce es pedirle a alguien que se pierda antes de empezar. Escriben las
  mismas preferencias que Ajustes → Apariencia, así que no hay dos verdades.

- El chip de edición ya no dice «FOSS» a mano: lo lee del sabor compilado, así que
  una compilación GMS deja de mentir sobre lo que es.

### Conocido

- Los textos de la introducción siguen escritos en español dentro del código, sin
  pasar por recursos. Se hereda así y no se ha tocado en esta versión: traducirlo
  son unas cuarenta cadenas por idioma y merece su propio cambio.

---

## [1.1.3] — 2026-09-07

Lo encontró un probador con un moto g56 5G, no nosotros. La aplicación se cerraba
al abrir la biblioteca, y el informe de fallo llegó ofuscado; la causa apareció al
recomponer la traza contra el `mapping.txt` de esa misma compilación.

### Corregido

- **La biblioteca cerraba la aplicación si había una lista de reproducción vacía
  creada en el propio teléfono.** El código comprobaba
  `remoteSongCount!! != null`: el `!!` se evalúa **antes** que la comparación, así
  que reventaba justo en el caso que la comprobación pretendía cubrir. Y ese caso
  es de lo más corriente —una lista recién creada, todavía sin canciones—, porque
  el contador remoto solo existe en las listas que vienen de YouTube.

  Estaba en las dos presentaciones, lista y rejilla, así que caía igual con
  cualquiera de las dos vistas de la biblioteca.

- **Abrir una lista creada en el teléfono podía cerrar la aplicación por lo
  mismo.** Cuatro comprobaciones de `browseId` con el mismo error, en la pantalla
  de lista local: cambiar la portada, quitarla y el aviso que la acompaña.
  `browseId` es nulo precisamente en las listas locales, que es donde esas
  opciones tienen sentido.

- Una condición que era siempre cierta —`(remoteSongCount ?: 0) != null`, y un
  entero nunca es nulo— dejaba muerta su propia rama alternativa.

### Cambiado

- **Los restos de la marca ajena que quedaban fuera de la interfaz.** El informe
  de fallo se titulaba «echomusic Crash Report» y se guardaba como
  `echomusic_crash_*.txt` —así llegó el que originó esta versión—, y las imágenes
  compartidas se archivaban en `Imágenes/echomusic`, una carpeta con nombre de
  otro proyecto en la galería del usuario.

### Nota sobre el método

Los seis fallos son el mismo: un `!!` puesto en bloque sobre valores que sí podían
ser nulos, que no arregla la nulabilidad sino que adelanta el error. Vienen de
antes de la bifurcación. La búsqueda que los destapó —`!!` seguido de una
comparación con `null`— ya no encuentra nada en el árbol.

---

## [1.1.2] — 2026-09-07

### Cambiado

- **El fondo del reproductor viene ahora en estilo Apple Music por defecto**, en
  lugar de Degradado. A peticion de CG. Sigue siendo un ajuste: Apariencia ->
  Reproductor -> Fondo del reproductor ofrece las siete opciones de siempre.

### Interno

- El valor por defecto de ese ajuste estaba escrito a mano en **cuatro sitios**:
  el reproductor, la caratula, la pantalla de letras y la propia pantalla de
  Ajustes. Bastaba cambiar tres para que Ajustes mostrara una cosa y el
  reproductor pintara otra. Ahora se declara una sola vez, junto a la clave, y
  los cuatro lo leen de ahi.

  Es la misma leccion de la 1.1.1 —arreglar dos de cuatro sitios y dar el trabajo
  por hecho— aplicada antes de que muerda.

---

## [1.1.1] — 2026-09-07

La limpieza de la 1.1.0 se quedo corta. CG lo encontro usando la app: la pantalla
de actualizacion seguia abriendo la web del proyecto de origen.

### Corregido

- **Ajustes -> Actualizaciones -> «System update» abria echomusic.fun en el
  navegador.** Ni era nuestra web ni era una pantalla de actualizacion. Ahora
  lleva a la pantalla de actualizacion de la propia aplicacion, que consulta las
  publicaciones de este repositorio, muestra las notas y descarga el APK.
- **Los enlaces de compartir seguian apuntando al dominio del proyecto de
  origen.** La correccion de la 1.1.0 solo alcanzo los menus del modulo `app`,
  pero la propiedad `shareLink` que usa toda la aplicacion vive en el modulo
  `innertube`, y ahi seguia intacta. Tambien en `core`, para las listas
  guardadas. Cinco enlaces mas.
- El boton de Discord traia por defecto la web del proyecto de origen.
- La ultima URL del servidor de Escuchar juntos que quedaba escrita a mano.

### Nota sobre el metodo

El fallo de la 1.1.0 fue buscar solo en los modulos `app` y `core`. Este proyecto
tiene dieciocho modulos, y la marca ajena estaba repartida en cuatro de ellos.
Buscar en el arbol entero cuesta lo mismo y no deja huecos.

---

## [1.1.0] — 2026-09-07

Limpieza de la infraestructura heredada. Life Music seguia mandando trafico
—y usuarios— al proyecto de origen en sitios que no se habian encontrado antes.

### Corregido

- **Compartir una cancion abria el dominio del proyecto de origen.** Todos los
  enlaces se construian contra `share.echomusic.fun`, en catorce ficheros: canciones,
  listas, albumes y artistas. Ahora apuntan a YouTube Music directamente, que es
  donde esta el contenido. Life Music no tiene servidores y no va a fingir que
  los tiene.
- **Los enlaces legales de Ajustes abrian la politica de privacidad y los
  terminos de Echo Music.** La aplicacion mostraba documentos legales ajenos como
  si fueran suyos. Ahora abren los propios, que estan en el repositorio.
- **El dialogo de actualizacion mandaba a la web del proyecto de origen** en vez
  de a nuestras publicaciones. Igual la notificacion de actualizacion disponible.
- **La comprobacion de version no comparaba si la publicada era MAYOR**, solo si
  era distinta: ofrecia instalar hacia atras, que Android rechaza despues de
  haber descargado el APK entero. `isNewerVersion` ya existia y no la llamaba
  nadie.
- **La comprobacion no tenia limites de tiempo** —una red a medias la dejaba
  colgada— ni enviaba `User-Agent`, que GitHub exige y sin el puede responder 403.
- **El canal de versiones beta no funcionaba**: la consulta iba siempre a
  `/releases/latest`, que excluye las prepublicaciones por definicion.

### Cambiado

- El servidor de Escuchar juntos, que pertenece al proyecto de origen, pasa a
  estar declarado en `constants/Repo.kt` y **documentado en la politica de
  privacidad**. Seguia siendo una dependencia real y no constaba en ninguna parte.
- El keystore de publicacion se busca fuera del repositorio, por variable de
  entorno o por `local.properties`.

### Nota

El manejador de enlaces entrantes sigue aceptando `share.echomusic.fun`: ahi la
aplicacion no manda, recibe. Quitarlo romperia los enlaces que alguien ya haya
compartido.

---

## [1.0.0] — 2026-09-07

Primera versión pública. Recoge dos fases de trabajo: dar identidad propia a la
aplicación y añadirle las primeras funciones que no existen en el proyecto de
origen.

### Identidad propia

- Identidad visual **Life Music**: 52 iconos regenerados a partir de tres
  originales, adaptativos y con la zona segura respetada, y color de tema
  esmeralda (`#10B981`). Material You sigue activado por defecto, así que el
  verde vive en el icono y el logotipo, no en la interfaz.
- Identificador de aplicación y paquete propios, **`com.cglabs.lifemusic`**. El
  renombrado alcanzó 3 784 referencias en 510 archivos, e incluyó esquemas de
  Room, paquetes de Protobuf y fuentes generadas por Hilt.
- Pantalla **Acerca de** con la cadena completa de créditos —InnerTune,
  Metrolist / Vivi Music, Echo Music— y la licencia GPL-3.0.
- **Introducción a pantalla completa** de cuatro pasos en el primer arranque.
- Nombres de función a la marca propia: Echo Brain, Find, Chart, Tuning,
  Signature y Extractor pasan a **Life** \*.
- `constants/Repo.kt`, que centraliza la identidad del repositorio en un único
  fichero.

### Funciones propias

- **Life Line.** Una sola línea de la letra bajo el artista, resaltada palabra
  por palabra, conviviendo con la carátula. El barrido se calcula en espacio de
  caracteres —no de palabras— para que el degradado caiga donde está el texto.
  Cuando la línea no cabe, se desplaza manteniendo la palabra que suena al 40 %
  del ancho visible.
- **La voz de Life Line.** Cuando no hay letra, habla la aplicación: fundidos
  cruzados, encadenado automático, buffering, pérdida de red, últimos segundos de
  la canción. Ningún estado se inventa; todos salen de señales que el reproductor
  ya publicaba y que no miraba nadie. Treinta frases en español e inglés, que
  rotan cada 12 segundos con la semilla ligada al identificador de la canción.
- **Modo karaoke** a pantalla completa, con línea siguiente en previsualización,
  cuenta atrás en los pasajes instrumentales y la palabra actual en color de
  acento. Se abre desde el botón de micrófono del reproductor.
- **Reducción rápida de voz** por cancelación de centro en banda. Conserva el
  bajo por debajo de 200 Hz y el aire por encima de 7,5 kHz, que es lo que
  distingue esto de un `L−R` crudo. Verificado con tonos de prueba: la voz al
  centro cae 25 dB mientras el bajo y los lados quedan intactos.
- **Relevo de marca** en el encabezado de Inicio: el título se releva con el
  wordmark de CG LABS y vuelve, con fundido encadenado y curva seno.
- **Selector de color personalizado** para el resaltado de Life Line, con rueda
  HSV, entrada hexadecimal y muestras.

### Corregido sobre la base heredada

- **La letra se descargaba en el hilo principal.** `MusicService` usa un ámbito
  con `Dispatchers.Main`, y las peticiones a los cinco proveedores de letra
  corrían ahí: la interfaz se congelaba en cada cambio de pista y se quedaba
  pintada la letra anterior. Ahora va en `withContext(Dispatchers.IO)`.
- **El colector que traía la letra al cambiar de canción estaba muerto.** Colgaba
  de `ShowLyricsKey`, una preferencia que no escribe nadie en todo el proyecto.
  Venía roto desde antes de la bifurcación.
- **Nada garantizaba que la letra fuera de la canción en curso.**
  `currentLyrics` es un `flatMapLatest` sobre Room y conservaba el valor anterior
  mientras llegaba la nueva consulta. Ahora se compara el identificador antes de
  pintar.
- `InlineLyricsView` lanzaba su descarga con un `launch` que escapaba del efecto
  y sobrevivía al cambio de canción, encadenando peticiones por cada pista.

### Eliminado

- **`google-services.json`**, que apuntaba al proyecto de Firebase de Echo. Sin
  él, Gradle no aplica Google Services ni Crashlytics, en coherencia con la
  variante FOSS. Life Music no envía analítica ni informes de fallo a
  infraestructura ajena.

### Seguridad

- **El auto-actualizador venía activado por defecto** y consultaba las versiones
  del repositorio de Echo. En cuanto Echo publicara una versión superior, Life
  Music habría ofrecido instalar el APK de otro proyecto. Desactivado por defecto
  y redirigido, junto con otras cuatro dependencias de infraestructura ajena.

### Interno

- **Porte del DSP de MDX-Net a Kotlin**, con FFT de radix mixto —6144 no es
  potencia de dos— verificado contra una implementación de referencia en Python
  mediante pruebas de JVM. El módulo `playback` estrena banco de pruebas.
- **Medición de separación de voz e instrumental en dispositivo**: 1,05× tiempo
  real en un Galaxy S25 Ultra con ONNX Runtime y XNNPACK. La dependencia va en
  `debugImplementation` y no viaja en compilaciones de publicación.

---

## Nota sobre los nombres conservados

Los módulos `echomusiccanvas`, `applecanvas`, `kugou`, `lrclib`, `paxsenixlyrics`,
`simpmusic` y `unison` **mantienen su nombre a propósito**: identifican al
servicio del que obtienen datos, no a esta aplicación. Renombrarlos sería
atribuirse un servicio ajeno.

Los avisos de copyright de terceros presentes en el código se conservan intactos,
tal como exige la GPL-3.0 en sus secciones 4 y 5.

[2.2.0]: https://github.com/cgus392-cmd/Life-Music/releases/tag/v2.2.0
[1.1.5]: https://github.com/cgus392-cmd/Life-Music/releases/tag/v1.1.5
[1.1.4]: https://github.com/cgus392-cmd/Life-Music/releases/tag/v1.1.4
[1.1.3]: https://github.com/cgus392-cmd/Life-Music/releases/tag/v1.1.3
[1.1.2]: https://github.com/cgus392-cmd/Life-Music/releases/tag/v1.1.2
[1.1.1]: https://github.com/cgus392-cmd/Life-Music/releases/tag/v1.1.1
[1.1.0]: https://github.com/cgus392-cmd/Life-Music/releases/tag/v1.1.0
[1.0.0]: https://github.com/cgus392-cmd/Life-Music/releases/tag/v1.0.0
