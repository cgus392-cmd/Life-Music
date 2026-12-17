# Política de privacidad

**Desde la versión 2.2.0, Life Music puede contarle a CG LABS cómo funciona la
app en su teléfono:** si se cierra sola, si va lenta y qué partes se usan.
Solo datos de la app. Nunca su cuenta, sus canciones, sus búsquedas ni dónde
está. No hay publicidad ni datos a terceros. El detalle está en «Datos de la
app», más abajo. Calificar la app o entrar a un concurso sigue siendo aparte, y
solo cuando usted toca el botón.

> **In English** — From version 2.2.0, Life Music can tell CG LABS how the app
> works on your phone: if it closes by itself, if it runs slow, and which parts
> are used. Only app data. Never your account, your songs, your searches, or
> where you are. No advertising and no data to third parties. See «Datos de la
> app» below. Rating the app or joining a contest stays separate, and only when
> you tap the button.

Esta no es una declaración de intenciones: es una consecuencia de cómo está
construida la aplicación, y se puede comprobar en el código fuente.

## Lo que se queda en su dispositivo

Todo. En concreto:

| Dato | Dónde vive |
|---|---|
| Historial de escucha y estadísticas | base de datos local (Room) |
| Listas, favoritos y descargas | almacenamiento de la aplicación |
| Letras descargadas | caché local |
| Ajustes y preferencias | DataStore local |
| Sesión de YouTube, si inicia sesión | almacenamiento de la aplicación |

Desinstalar la aplicación borra todo eso del teléfono. Su música, sus listas y
su historial no se copian a CG LABS.

## Datos de la app (desde la 2.2.0)

En la pantalla de permiso, la app dice, con estas palabras: «Life Music le
puede contar a CG LABS cómo funciona la app en tu teléfono: si se cierra sola,
si va lenta y qué partes se usan. Solo datos de la app: nunca tu cuenta, tus
canciones, tus búsquedas ni dónde estás.»

Eso sale con tres interruptores. Vienen prendidos y se apagan con un toque, en
esa pantalla y en Ajustes → Privacidad:

- **Fallas.** Si la app se cierra sola, llega qué pasó y en qué teléfono. Sin
  su cuenta ni su música.
- **Estadísticas de uso.** Cuánto se usa y qué partes. Sin canciones ni
  búsquedas.
- **Nombre.** Si usted lo deja, en el registro de CG LABS aparece con ese
  nombre. Si participó en el Aguinaldo, aparece su apodo, no su nombre. Si dice
  ser menor de edad, sale como anónimo. Sin el nombre, sale como «Anónimo» y un
  código, y solo si las estadísticas están prendidas.

**Quién responde.** CG LABS, en cgus392@gmail.com. El nombre lo ve solo CG,
para saber quién usa la app y mejorarla. Nadie más del equipo lo ve.

**Dónde se guarda.** En un servidor de CG LABS alojado en Cloudflare. Cloudflare
solo guarda: no usa esos datos ni los comparte. No van a Firebase, ni a
publicidad, ni a ninguna otra empresa.

**Cuánto duran.** Las fallas y los días de uso se borran a los 90 días. Si el
teléfono no abre la app en 12 meses, se borra su registro.

**Cómo corregir o borrar.** En Ajustes → Privacidad: «Ver qué se envía»,
cambiar o quitar el nombre, y «Borrar mis datos». También puede escribir al
correo de arriba.

Los avisos que CG publica, la tarjeta de Inicio, la app solo los lee. Para eso
no hace falta permiso.

## Lo que se eliminó del proyecto de origen

Life Music parte de Echo Music, que **sí** enviaba datos:

- **Firebase Analytics y Crashlytics.** El fichero `google-services.json`
  apuntaba al proyecto de Firebase de Echo, de modo que la analítica de uso y las
  trazas de fallo iban a infraestructura de terceros. **Se retiró.** Sin ese
  fichero, Gradle ni siquiera aplica los complementos.

Esa decisión se mantiene: las fallas y el uso no van a Firebase ni a ninguna
empresa de analítica. Desde la 2.2.0 van al servidor de CG LABS descrito arriba.

## Con quién habla la aplicación

Life Music es un cliente: para funcionar tiene que pedir datos a servicios
ajenos. Cuando lo hace, esos servicios ven su dirección IP y la petición, como
ocurre con cualquier aplicación conectada.

| Servicio | Para qué | Cuándo |
|---|---|---|
| YouTube / YouTube Music | catálogo y reproducción | siempre |
| LRCLIB, Kugou, YouLyPlus, PaxSenix, SimpMusic, Unison | letras | al reproducir, si están activados |
| Apple Music, Spotify, Tidal, `canvas.echomusic.fun` | vídeos de fondo (*canvas*): reciben el título, el artista y el álbum de lo que suena | al reproducir; vienen activados y se apagan en Ajustes |
| Spotify | sus listas y sus «me gusta» en la Biblioteca | solo si conecta su cuenta |
| Wikipedia | la historia de la canción, del artista o del álbum: recibe ese nombre | al buscarla, por ejemplo al abrir la ficha de la canción |
| Relevo de CG LABS en Cloudflare (`lifemusic-enlace`) | Bandas y En vivo, Life Music TV | si usa la función |
| GitHub | comprobar si hay versión nueva | **desactivado por defecto** |
| GitHub | bajar los modelos de Estudio (karaoke propio, voces HD de Nova) | solo si usted los pide |
| Discord | presencia enriquecida | si la activa usted |
| Servicio de traducción, si lo configura | traducir letras | solo con clave propia |
| Proveedor de IA, si lo configura | listas generadas | solo con clave propia |

**Salvo el relevo de CG LABS, ninguno de estos servicios es nuestro.** El de
*canvas* pertenece al proyecto de origen, y así consta en
`constants/Repo.kt` para que la dependencia esté a la vista y no escondida en
una pantalla cualquiera. Cada uno tiene su propia política de
privacidad y CG LABS no controla qué hacen con la petición.

Si inicia sesión con su cuenta de Google, esa sesión va **directamente** a
YouTube. Life Music no la ve, no la copia y no la envía a ningún otro sitio.

Si conecta su cuenta de Spotify, esa sesión se usa solo para hablar con Spotify
desde su teléfono.

## Reto de la semana (concurso, 13–19 de septiembre de 2026)

La única excepción a «no hay servidores de CG LABS», y es **opcional, temporal
y explícita**. Durante el concurso, y solo si usted pulsa **Participar** y
rellena la inscripción, la aplicación envía a una base de datos de CG LABS
alojada en Supabase:

- sus **minutos de escucha por día** dentro de las fechas del concurso (la
  misma cifra de la pantalla de Estadísticas: solo el total, nunca qué canciones);
- el **apodo** que elija, que es lo único que ven los demás participantes;
- su **nombre y correo**, que solo sirven para contactar al ganador. No se
  muestran a nadie, no se usan para otra cosa y **se borran al terminar el
  concurso**.

Sin inscripción no se envía nada: la aplicación no hace ni una sola petición a
ese servidor. Puede **abandonar el reto** desde su pantalla cuando quiera, y en
ese momento se borra su fila entera —minutos, apodo, nombre y correo—. La
inscripción constituye su autorización previa, expresa e informada para ese
tratamiento (Ley 1581 de 2012, Colombia), limitada a la finalidad y al plazo
descritos. Al terminar el concurso el módulo se desactiva y la tabla se elimina.

## Comunidad (desde la 1.3.1): calificación y prerregistro

Las dos van a un servidor de CG LABS en Cloudflare
(`lifemusic-comunidad.cho--usic.workers.dev`), y **solo cuando usted toca el
botón**. Nada se envía solo.

**Calificación con estrellas.** Si toca **Enviar**, se guardan las estrellas,
el comentario si escribió uno, la versión de la app, el idioma y un número al
azar creado en su teléfono. Ese número sirve para que cada teléfono cuente una
sola vez y pueda cambiar su voto.
- No se guarda nombre, correo ni dirección IP.
- En público solo se muestran el promedio y el total.
- Los comentarios solo los lee CG LABS.
- El número al azar es distinto del del prerregistro: no se puede saber quién
  puso qué estrellas.

**Prerregistro del concurso (cancelado el 22 de octubre de 2026).** Mientras
estuvo abierto se guardaron el **nombre**, el **correo**, la confirmación de ser
mayor de edad, la versión de la app, un número al azar del teléfono y la huella
(hash) de un secreto que solo conocía ese teléfono, únicamente para avisar del
concurso y contactar a quien ganara. Nunca se vendieron ni se compartieron.
- El concurso se canceló: ya no se reciben prerregistros.
- **Esos nombres y correos se borran del servidor**, como decían las bases.

**Calificar en la web (desde el 22 de octubre de 2026).** Si califica Life Music
en <https://lifemusic.app/calificar/>, se guardan en el mismo servidor sus
**notas** (de una a cinco), su **nombre**, su **comentario** si escribió uno y su
**correo** solo si lo pone.
- El correo es opcional, sirve únicamente para responderle y **nunca se publica**.
- El nombre, las notas y el comentario salen en la página **solo si CG los
  aprueba**. Hasta entonces nadie más los ve.
- Para frenar el abuso del formulario se guarda por 24 horas una huella de la
  conexión del día (hash de la IP con una clave al azar que cambia cada día) y
  la hora. No se guarda junto a la reseña y se borra sola.
- Para borrar su reseña, escriba al correo de contacto.

**La página lifemusic.app** no tiene analítica, ni píxeles de seguimiento, ni
cookies (salvo la de la sesión de la Sala de control, solo para el equipo). Para
mostrar datos en vivo, su navegador consulta la API pública de GitHub, el relevo
del TV y el servidor de la comunidad; la respuesta de GitHub se guarda 10 minutos (30 en las novedades)
en su navegador.

**Life Music TV en el navegador.** Para enlazar un TV con código, el teléfono y
el TV se conectan a un relevo de CG LABS en Cloudflare
(`lifemusic-enlace.cho--usic.workers.dev`) que pasa sus mensajes de uno a otro.
El relevo **no guarda nada**: ni canciones ni códigos. El audio va del TV a
YouTube directamente, sin pasar por él.

**Con el botón de Cast de la app**, su Chromecast o Google TV abre nuestra
pantalla de receptor (`lifemusic.app/cast`), que carga la librería de Google
Cast desde los servidores de Google (gstatic.com). Al cargarla, Google ve la
dirección IP del TV, como con cualquier receptor de Cast. En `lifemusic.app/tv`,
la del TV con navegador, esa librería no se carga.

## La página de descarga y el café

La app no tiene anuncios. La página <https://descarga.lifemusic.app/> puede mostrar uno, para ayudar con los costos del
proyecto. Lo pone Adsterra, una red externa, y solo se carga si toca «Aceptar» en el aviso de cookies.

Si lo acepta, Adsterra y sus anunciantes pueden ver su dirección IP, su país y su tipo de teléfono o navegador, y pueden
usar cookies. Ellos eligen el anuncio, no CG LABS. No les entregamos nada de la app: ni su nombre, ni su cuenta, ni su
música. Puede cambiar su respuesta en «Cookies y anuncio», al final de esa página. Política de Adsterra:
<https://adsterra.com/privacy-policy/>.

El botón «Invitar un café» abre Ko-fi, un servicio aparte. Es voluntario y no cambia nada en la app. CG LABS ve lo que
Ko-fi y PayPal muestran de cada aporte, como el nombre, el correo y el mensaje.

## Bandas y En vivo (desde la 2.0)

Bandas es opcional. Si crea una banda o entra a una, el relevo de CG LABS en
Cloudflare guarda lo mínimo: el nombre y el color de la banda y, de cada
miembro, un identificador al azar, el nombre que escribe (puede ser un apodo),
la inicial, el color, la fecha de entrada y una huella de su clave secreta
(nunca la clave). En vivo no guarda nada: lo que suena y la cola se borran
cuando sale el último. No hay historial de escucha, ni chat (solo reacciones),
ni telemetría; el relevo no transporta audio. Puede salir de una banda cuando
quiera, y quien la creó puede borrarla con todo lo que guarda.

Los modelos de Estudio (karaoke propio, voces HD de Nova) se bajan de GitHub
solo si usted los pide y funcionan dentro del dispositivo: su música y su voz
no salen de él.

## Modo de ahorro de datos

Activarlo reduce las peticiones a terceros: entre otras cosas, deja de
descargarse la letra automáticamente al cambiar de canción.

## Permisos

La aplicación pide lo mínimo: red, notificaciones para el reproductor, y
almacenamiento cuando descarga música. No pide contactos, ni ubicación, ni
cámara, ni micrófono.

El **modo karaoke no graba nada**. Procesa el audio que ya está sonando; no
enciende el micrófono.

## Menores

El proyecto no está dirigido a menores de 13 años. Cuando hubo concursos,
eran solo para mayores de edad y lo pedían confirmar antes de enviar nada.

## Cambios

Si esta política cambia, quedará reflejado en el
[registro de cambios](CHANGELOG.md) y en el historial de este fichero.

## Contacto

**cgus392@gmail.com**

---

*Última revisión: 16 de diciembre de 2026 (la página de descarga y el café) · también en <https://lifemusic.app/privacidad/>*
