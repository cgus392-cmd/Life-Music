# Mix y Canvas de Echo: estudio y plan por bloques (14-12-2026)

**Por qué:** CG probó el **Mix (Beta)** de Echo Music el 14-12 y lo encontró muy por encima del nuestro en lógica,
experiencia e interfaz. Lo único que se queda nuestro es el tocadiscos del Mixed Editor. La decisión es hacerle
ingeniería inversa, portar la mayor parte de su código (GPL-3.0, igual que el nuestro) y entregarlo con calidad.
Diciembre se dedica a pruebas y detalle; la gran actualización sale en enero.

El botón se llama **Mix**, no «Mezclar».

---

## 1. Qué es el Mix de Echo

Fuentes en Echo:
- commit `5cef80c3` (13-12): 106 archivos y unas 26 mil líneas;
- rediseño de la interfaz en `7b45d9a1` (14-12);
- arreglos `ef6accee` … `c0af0ac7`.

**Qué hace:**

- **Se enciende por fuente.** Una lista, un álbum o una radio tienen el botón «Mix» junto a Reproducir. Si se inicia
  de forma normal, suena sin mezclar.
- **Al empezar pregunta** si quieres poner a continuación la canción que mejor mezcla: «Sí, elegir la mejor» o «No,
  mantener el orden».
- **Analiza en el teléfono las canciones que vienen**, por adelantado:
  - beats y compases con *Beat This!*, una red ONNX de 10,5 MB más el espectrograma;
  - voces con *Silero VAD* (ONNX de 2,2 MB);
  - la estructura de la canción, la tonalidad y la energía.
- **Planea cada transición.** Elige el momento y el estilo, alinea los beats cuando los tempos están cerca y, si no se
  pueden alinear, hace una entrega simple.
- **Arma la transición antes de tiempo** desde el audio en caché, la revisa y la toca exacta en la salida del
  reproductor (`MixAudioSink`).
- **Estilos:** Smooth Blend, Bass Swap, Echo Fade, Filter Sweep, Energy Lift, Chill Drop y Tape Stop.
  - Modo Automático o Manual.
  - Duración Corta, Media o Larga.
  - Efectos de DJ y efectos especiales opcionales: eco, backspin, tape stop, gate.
- **En la cola** hay una tarjeta «Mix BETA» con:
  - el interruptor del Mix;
  - el interruptor «Elegir la mejor siguiente»;
  - el progreso del análisis, por ejemplo «13 de 13 canciones analizadas».
- **En el reproductor:**
  - la línea «MEZCLANDO CON» con la siguiente canción, encima de la barra;
  - la píldora «MIX EN 6 S» junto a la del códec;
  - opcionalmente, una ventana de depuración con BPM, confianza y el plan.
- **Ajustes:** una sola pantalla de **Transiciones** que junta el desvanecido de siempre y el Mix, más «Exportar el
  registro del Mix».
- **EQ:** el ecualizador propio lleva un limitador de picos, para que las bandas subidas no saturen en una mezcla.

## 2. Qué encontramos al compararlo con Life Music

| Tema | Echo | Life Music | Lectura |
|---|---|---|---|
| Motor del Mix (`playback/mix`, `crossfade`, `audio`) | 27 archivos, unas 11.700 líneas | no existe; tenemos el «Modo mezcla» propio (`ConduccionAutomix`, `FundidoAlElegir`, `MapaDeCancion`, `Riser`) | **El motor es autónomo.** Solo usa Android, Kotlin, ONNX Runtime y Timber, así que se copia renombrando paquetes. |
| ONNX Runtime | 1.28.0 en `:playback` | 1.20.0 en `:app` (separación de voces); sherpa-onnx de Nova trae el suyo enlazado adentro | Hay que subir a 1.28 y probar que KARA y Nova sigan sonando. |
| Base de datos | 48 → 52: `beat_info` con columnas nuevas y la tabla `mix_source` | 48, con una `beat_info` propia de columnas distintas (`contentEndMs`, `bpmSalida`, …) | Una migración nuestra 48 → 49 que agregue las columnas de Echo y `mix_source` **sin borrar las nuestras**. |
| `MusicService` | 9.260 líneas; el Mix entra por la salida de audio de cada reproductor | 6.134 líneas, con Nova, Mezclar, etc. | **La parte difícil.** Cirugía a mano, pieza por pieza; nada de copiar el archivo entero. |
| Interfaz | `MixSourceControls.kt` (botón, diálogo, tarjeta de la cola, píldora, línea), `TransitionsSettings.kt` y cambios en Player, Queue, Album y Playlist | botón «Mezclar» y pantalla de Modo mezcla | Portar tal cual, en español y con Material You (`colorScheme`), claro y oscuro. |
| Peso del APK | — | — | Los modelos suman unos 13 MB más. |
| Canvas (`canvas`, `applecanvas`, `echomusiccanvas`, `artistvideo`) | proveedores reescritos (Apple Music: unas 840 líneas distintas; Tidal: unas 380; video del artista) | versión vieja de los mismos módulos | Por eso «Regalo de Dios» trae Canvas en Echo y no aquí. Hay que sincronizar los módulos y la forma en que la app los elige. |

## 3. Plan por bloques

Se avanza un bloque a la vez. Cada bloque termina en un APK de prueba para el S25 y nada se da por arreglado sin
probarlo.

- **M0 · Nombre y arreglos chicos.** El botón y los textos pasan de «Mezclar» a **Mix**. El aro del pulso espera a que
  se cierre el saludo de entrada (hecho en la prueba.6).
- **M1 · El motor, sin interfaz.**
  - Copiar `playback/mix`, `mix/styles`, `crossfade/AutomixPlanner` y `audio/*` (BeatAnalyzer, BeatDsp,
    BeatThisTracker, SongStructure, VocalDetector, StemSeparator, WindowCollector, BatchedDecoder,
    CacheMediaDataSource).
  - Copiar los modelos ONNX con sus licencias.
  - Renombrar los paquetes y subir ONNX Runtime a 1.28.
  - Portar las pruebas de Echo (AutomixPlanner, MixEngine, AnalysisQueue…) y hacerlas pasar en el PC.
  - Comprobar que Nova y KARA siguen funcionando.
- **M2 · La base de datos.** Migración 48 → 49 con las columnas de análisis de Echo y `mix_source`. Las canciones ya
  analizadas por nuestro Modo mezcla se vuelven a analizar con el motor nuevo.
- **M3 · El motor dentro del reproductor.**
  - `MixAudioSink` en la salida de audio.
  - La cola de análisis y el armado y la reproducción de cada transición.
  - `MixDisplay` (la canción que se muestra durante la mezcla) y los datos para la interfaz en `PlayerConnection`.
  - El limitador de picos del EQ.
  - Apagar nuestro Modo mezcla viejo; el Mixed Editor y el tocadiscos se quedan.
- **M4 · La interfaz.**
  - Botón **Mix** en listas, álbumes y radios.
  - El diálogo de inicio y la tarjeta Mix en la cola.
  - La píldora y la línea «Mezclando con» en el reproductor, más la ventana de depuración.
  - La pantalla de **Transiciones** y «Exportar el registro del Mix».
- **M5 · Pruebas en el S25.**
  - Pares de canciones con tempos cercanos y lejanos, música local y en línea.
  - Batería y datos móviles.
  - Saltar, pausar y buscar en medio de una mezcla.
- **C1 · Canvas.** Sincronizar los cuatro módulos de Canvas con Echo y la forma en que la app los elige. Probar con
  «Regalo de Dios» (Julión Álvarez) y otras canciones que en Echo traen Canvas.

**Orden sugerido:** M0 → M1 → M2 → M3 → M4 → M5. C1 puede ir entre bloques porque no toca el motor.

## 4. Riesgos

- **`MusicService` divergió mucho.** Echo cambió unas 2.350 líneas para el Mix y nosotros tenemos Nova, el Mezclar
  viejo, los controles con pantalla apagada, etc. Por eso M3 se hace a mano y se prueba seguido.
- **ONNX 1.20 → 1.28:** puede chocar con la separación de voces o con Nova. Se comprueba en M1, antes de seguir.
- **El análisis gasta batería y datos.** Echo lo avisa en su diálogo y lo pausa cerca de cada mezcla. Lo mismo aquí.
- **Es beta en Echo.** Hay que seguir sus arreglos posteriores en `upstream/main` antes de cerrar cada bloque.
