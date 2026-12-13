# Música con la pantalla bloqueada en el iPhone · investigación

27-10-2026. CG: «la app no hace lo que su objetivo tiene planteado: música en segundo plano… alguna forma debe
haber». Este documento junta lo que se investigó, lo que se probó y los caminos posibles.

## 1. Por qué hoy se corta

- La web no tiene el archivo de la canción. Suena dentro del reproductor escondido de YouTube, que por dentro es un
  video de otro dominio.
- El iPhone pausa los videos cuando la app pasa a segundo plano o se bloquea la pantalla. Además, en YouTube sonar
  en segundo plano es justo lo que cobran con Premium.
- Media Session (los controles de la pantalla de bloqueo) ya la tenemos, y arrancar con un toque también. El
  consejo de «usar `<audio>`» es el que no podemos seguir: el enlace directo del audio de YouTube solo funciona para
  la conexión que lo pidió (probado el 23-10: 403).
- Fuentes:
  - [foro de Discourse: una PWA en el iPhone se corta al bloquear y YouTube incrustado igual](https://meta.discourse.org/t/media-playback-with-pwa-keep-playing-when-phone-locked/182219?tl=en)
  - [foros de Apple](https://developer.apple.com/forums/thread/762582)
  - [WebKit](https://auto-bugs.webkit.org/show_bug.cgi?id=243258)

## 2. Lo más importante que se encontró

**Ni con archivos de audio una web del iPhone suena bien con la pantalla bloqueada.**
- Apple responde sobre su propio reproductor web de Apple Music (MusicKit JS): en el iPhone la canción que suena
  sigue, pero la cola no avanza con la pantalla bloqueada. Safari congela el código de la página y nadie le dice al
  reproductor cuál es la siguiente ([foros de Apple](https://developer.apple.com/forums/thread/699926)).
- Con archivos comunes (`<audio>`) los reportes son mixtos.

Por eso convertir YouTube a archivos no lo arreglaría del todo. Además, no se hace:
- un convertidor público de YouTube a MP3 es el tipo de servicio que las discográficas demandan y cierran;
- rompe la regla de no pasar audio por nuestro servidor;
- Cloudflare no puede correr yt-dlp, y YouTube bloquea seguido a los servidores que lo intentan.

## 3. Fuentes de audio real que se revisaron

| Fuente | ¿Audio completo en la web? | ¿Qué música tiene? | Costo | Notas |
|---|---|---|---|---|
| **Apple Music (MusicKit JS)** | Sí, si la persona paga Apple Music | El catálogo completo | Cuenta de desarrollador de Apple, 99 USD al año | Es el oficial, pero no avanza la cola con la pantalla bloqueada (Apple lo dice). Tiene fallas de autorización reportadas. [Foro](https://developer.apple.com/forums/thread/770821) · [guía](https://dev.to/areknawo/apple-music-javascript-integration-guide-518b) |
| **Spotify (Web Playback SDK)** | Sí, si la persona paga Premium | El catálogo completo | Gratis para desarrollar | En el iPhone hay reportes de que no suena o no reanuda. [Documentación](https://developer.spotify.com/documentation/web-playback-sdk) · [foro](https://community.spotify.com/t5/Spotify-for-Developers/Web-Playback-SDK-Playing-song-directly-in-browser-issues-IOS/td-p/5538195) |
| **Audius** | **Sí, probado hoy:** busca y entrega el MP3 completo directo al navegador (respuesta 206 audio/mpeg, CORS abierto) | Artistas independientes y remixes (salió «Gato de Noche (Olazaran Remix)»), no el catálogo de las disqueras | Gratis: 500 000 peticiones al mes | [Documentación](https://docs.audius.org/developers/guides/rest-api) |
| **Jamendo** | Sí, MP3 con licencia Creative Commons | Música libre e independiente | Gratis si no es comercial | Cada canción trae su licencia. [Resumen](https://licenseorg.com/guide/music-audio/jamendo) |
| **Tus propios archivos** («Tu música») | Sí, guardados en el iPhone dentro de la app | La tuya | Gratis | Legal; misma limitación de la cola con la pantalla bloqueada. |

Ninguna da el catálogo de YouTube Music gratis y con audio propio en la web. Las que dan el catálogo completo
(Apple Music y Spotify) piden que la persona pague su servicio, y en el iPhone tienen sus propios problemas.

## 4. El único camino que sí suena como en Android: una app de verdad para iPhone

Una app nativa puede pedir el permiso de «audio en segundo plano», y ahí el iPhone deja sonar y pasar de canción
con la pantalla bloqueada, como en Android. Se puede hacer sin rehacer todo:

- **La misma web dentro de una app** (Capacitor): la interfaz es la de la web que ya está hecha, y abajo va un
  motor de audio nativo (AVPlayer) que pide la canción desde el propio iPhone, igual que hace la app Android. Ahí
  el enlace sí sirve, porque lo pide el mismo teléfono que lo reproduce (probado el 23-10: el cliente VISIONOS da
  el audio AAC completo).
- **Sin App Store**, que la rechazaría:
  - distribución «ad hoc» con la cuenta de desarrollador de Apple (99 USD al año): se registra cada iPhone y se
    instala con un enlace;
  - hasta 100 iPhones al año, suficiente para los probadores.
- **Sin Mac propio:** se compila en un Mac en la nube (por ejemplo, GitHub Actions, gratis si el repositorio es
  público).
- **Lo que cuesta:**
  - los 99 USD al año;
  - registrar el iPhone de cada probador;
  - varias semanas de trabajo, por fases: primero que suene una canción con la pantalla bloqueada; después la cola,
    la pantalla de bloqueo y lo demás.
- **Riesgo:** sigue usando YouTube como la app Android, con el mismo modelo y los mismos riesgos que ya tiene esa
  app. No es un servicio público de descargas.

**27-10, CG: no hay plata para los 99 USD.** Aclaración: son 99 USD al año por la cuenta, no por cada iPhone. Igual
no se puede, así que queda el **camino gratis**:
- **Compilar gratis:** el Mac en la nube de GitHub Actions es gratis si el repositorio es público. Saca la app sin
  firmar.
- **Instalar gratis:** cada probador la instala con AltStore o SideStore usando **su propio Apple ID gratis**, que
  firma la app en su teléfono. AltServer funciona en Windows.
- **El costo es la molestia para el probador:**
  - la primera vez necesita un computador;
  - la app hay que renovarla cada 7 días (AltStore lo hace solo si el computador está prendido en la misma Wi-Fi;
    SideStore, desde el teléfono);
  - con un Apple ID gratis caben 3 apps así.

  Es como se instalan hoy muchas apps abiertas en el iPhone.

## 5. Opciones, de la más rápida a la más completa

1. **Medir hoy (5 minutos, gratis).** El probador prueba, primero con la app instalada y luego en Safari normal:
   - bloquear la pantalla con una canción sonando;
   - si se para, tocar play en la pantalla de bloqueo;
   - abrir otra app.

   Sin esto estamos adivinando.
2. **Mejorar la web, con su límite.** Que al volver a la app la música retome sola donde iba, y avisar con
   honestidad que en el iPhone la web suena mejor con la pantalla encendida (ya está «Mantener la pantalla
   encendida» en Ajustes).
3. **Sumar audio real legal en la web:**
   - «Tu música» (tus archivos);
   - Audius (independientes, probado);
   - con la cuenta de Apple, Apple Music para quien lo pague.

   Suena con la pantalla bloqueada canción por canción, pero la cola sigue limitada.
4. **La app para iPhone (Capacitor y audio nativo, ad hoc).** Es la que cumple el objetivo de verdad. Necesita la
   decisión de CG por el costo y el tiempo.

**Recomendación:**
- primero la 1;
- en paralelo, decidir la 4, que es la única que da lo mismo que Android;
- la 2 se puede hacer ya, mientras tanto.
