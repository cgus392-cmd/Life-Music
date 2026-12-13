# 2.2.0 · Optimización completa (función 5)

**10-12-2026.** Pedido de CG: la gente reporta la app lenta. Con internet moderado o lento las canciones tardan en
sonar, y la app no se adapta del todo al teléfono (el cristal líquido pesa). «La app se tiene que adaptar para no
empeorar la experiencia.» Esto es el análisis en el código; sin código hasta su orden.

## 1. Lo que ya existe

| Pieza | Qué hace | Dónde |
|---|---|---|
| Camino rápido | Resuelve la dirección de la canción en ~0,4–1,1 s en vez de ~4 s (medido el 28-09) | `utils/YTPlayerUtils.kt` (`caminoRapido`) |
| Calidad Automática | Alta con Wi-Fi, normal con datos, un escalón menos por cada corte real | `YTPlayerUtils.registrarCorte()` |
| Precarga | Resuelve la dirección de **1** canción siguiente (solo la dirección, no el sonido) | `playback/MusicService.kt:5890`, límite por defecto 1 (`:1539`) |
| Caché de sonido | Lo ya escuchado suena desde el teléfono | `MusicService.kt:735` (`playerCache`) |
| Modo ligero | En gama baja, **una sola vez** al abrir, apaga Canvas, desenfoque de la letra y fondo del modo ambiente | `utils/ModoLigero.kt:35` |
| Niveles de Gota | COMPLETO / MEDIO / LIGERO según el teléfono, **solo en el reproductor Gota** | `ui/player/gota/NivelGota.kt` |
| Medida del teléfono | El «aguante» de cada teléfono | `nova/NovaCapacidad.kt:62` |

## 2. Por qué todavía se siente lenta

**Al tocar una canción con red lenta.**
1. La precarga solo deja lista la *dirección* de la siguiente canción. El sonido igual se empieza a bajar desde cero
   al llegar a ella, y con red lenta eso es lo que tarda.
2. Si tocas una canción que no es la siguiente (desde una lista o la búsqueda), no hay nada precargado.
3. Si un pedido se queda colgado, la app espera hasta **20 s** antes de probar otro camino
   (`YTPlayerUtils.kt:60-61`). Con red mala eso se siente como «no carga».
4. La calidad de arranque sale del *tipo* de red (Wi-Fi o datos), no de qué tan rápida está de verdad. Un Wi-Fi
   lento arranca en alta.

**En el teléfono.**
5. El cristal líquido (desenfoque + lente AGSL + grabar la pantalla de fondo en cada cuadro) **no mira el nivel del
   teléfono** (`ui/component/GlassEffect.kt:145`; su configuración sale solo de los ajustes de la persona, `MainActivity.kt:1110`, y se graba en `:1619`). Es lo más caro de la app y
   corre igual en un S25 que en una gama media.
6. Los niveles existen solo para Gota, y el modo ligero se decide una vez y no cambia. La app no reacciona si el
   teléfono se calienta, entra en ahorro de batería o empieza a dar tirones.

## 3. Lo que propongo (en este orden)

**A · Que la canción suene ya (red).**
- Precargar los **primeros segundos de sonido** de la siguiente canción, no solo su dirección. Al pasar, arranca al
  instante aunque la red esté lenta.
- Al tocar una canción de una lista, empezar a resolverla desde que se toca, y precalentar la conexión con el
  servidor del sonido al abrir la app.
- Esperas cortas: si un camino no responde en ~2 s, se lanza el otro en paralelo y gana el primero (no 20 s).
- Calidad de arranque según la velocidad **medida** de las últimas canciones (nuestra medida, no la de ExoPlayer,
  que el 28-09 se probó que no sirve para esto).

**B · Que la app se adapte al teléfono (todo, no solo Gota).**
- Un solo **nivel del teléfono** (COMPLETO / MEDIO / LIGERO) para toda la app, con la medida que ya existe.
- El cristal líquido lo respeta: COMPLETO tal cual; MEDIO sin lente y con menos desenfoque; LIGERO con el mismo
  tinte pero sin grabar el fondo. **Se sigue viendo como cristal líquido**, solo se dosifica.
- Que cambie en vivo: si el teléfono se calienta, entra en ahorro de batería o da tirones, baja un nivel mientras
  dure, y vuelve solo.

**C · Medir antes y después (corto, sin rondas largas).** Una medición de base en el emulador con red lenta simulada
y en el S25: cuánto tarda en sonar una canción y cuántos cuadros con tirón da Inicio con el cristal. La misma
medición al final, para mostrar la diferencia con números reales.

## 4. Lo que no se toca

- El diseño: el cristal líquido sigue siendo el de la app (`liquidGlass`), solo se dosifica. Nada genérico.
- Nada de servicios de terceros.

## 5. Hecho y medido (10-12, parte A · red)

Medido en el emulador con red lenta simulada (`emu network speed edge` + `delay edge`: 57,8 KB/s, 80–400 ms),
misma lista («Salsa Mix», «Reproducir»), app recién instalada en las dos. Un solo intento cada una: sirve para ver
el tamaño del cambio, no es un promedio. Falta repetirlo en el S25.

| | Antes | Ahora |
|---|---|---|
| De tocar a que suene | 13,6 s | 4,7 s |
| Saltar a la siguiente | 3,4 / 3,0 / 5,5 s | 1,0 / 0,8 / 0,7 s |

Qué se cambió:
1. **El camino rápido ya no espera la firma** (`YTPlayerUtils.playerResponseForPlayback`). VISIONOS trae direcciones
   directas y no la necesita; la primera firma de cada apertura bajaba el reproductor JS de YouTube: **7,6 s** medidos.
   Si ya se conoce (`stsConocido`), se manda igual que antes.
2. **Pedido con relevo** (`conRelevo`): si VISIONOS no contesta en 2,5 s, sale otro igual en paralelo y gana el
   primero; tope 12 s y luego el camino completo. Antes un pedido pegado podía esperar 60 s × 3 intentos.
3. **Prueba de la dirección con espera corta** (`clienteDePrueba`: 4 s / 6 s en total). Si no contesta se acepta
   igual, como ya pasaba, pero sin esperar 20 s.
4. **Precarga del sonido** (`MusicService.precargarInicio`): además de la dirección, los primeros 512 KB (Wi-Fi) o
   256 KB (datos) de la siguiente, en la caché del reproductor. Solo si la canción no tiene nada guardado (no mezcla
   formatos) y solo si la música está sonando (en pausa no gasta datos).
5. **La precarga espera a que suene la actual** (`esperarQueSuene`, hasta 30 s): con red lenta le quitaba ancho de
   banda a la que se acababa de tocar (de 7,8 s a 4,7 s).
6. Un solo cliente de sonido (`clienteDeSonido`) para el reproductor y la precarga: comparten conexiones.

Sigue: calidad de arranque por velocidad medida (A, último punto) y la parte B (nivel del teléfono y cristal).

## 6. Hecho (10-12, parte B · el teléfono y el cristal)

- **`ui/component/NivelTelefono.kt`**: `MedidaTelefono`, un solo nivel para toda la app (COMPLETO / MEDIO / LIGERO) con
  la medida de siempre (`NovaCapacidad.aguante`, la misma de Gota, Estudio y Nova). En vivo: con ahorro de batería
  baja un nivel; con calor moderado baja uno; con calor fuerte, ligero. Vuelve solo. Se arranca en `App.onCreate`.
  Para probar un nivel sin compilar: `adb shell setprop log.tag.LifeMusicNivel V|D|W` (I = automático).
- **`liquidGlass`** lo respeta: COMPLETO igual que antes; MEDIO sin la lente (el shader AGSL); LIGERO sin grabar el
  fondo: el mismo tinte al 88 % y un borde fino de luz (`cristalLigero`). Gota pasa `fondoSuave = true` (su fondo ya es
  borroso) y en ligero deja su tinte como viene.
- **`NivelGota`** ahora sale de la misma medida (`MedidaTelefono.base`), sin calcularla dos veces.

Probado en el emulador (claro y oscuro): los tres niveles se ven bien; con 74 % de tinte el texto de detrás se leía
encima de «Inicio», con 88 % ya no. En vivo: ahorro de batería → MEDIO, calor fuerte → LIGERO, todo normal → COMPLETO.
Falta: medir los cuadros con tirón en un teléfono de verdad (el S25 y uno de gama baja).
