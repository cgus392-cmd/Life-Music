# Sesión «Life Music · Despliegue» · brief de arranque

**08-12-2026.** Lo escribió la sesión General para la sesión nueva que abre CG. Esta sesión se ocupa del
**despliegue**: Android Developer Console y Google Play. CG lo llama así, no «comercialización», porque Life Music no
vende nada. Es un proyecto educativo de CG LABS, de portafolio y para enseñar.

## 1. El pedido de CG

- **Primero, la Android Developer Console.** Verificarse como desarrollador y registrar los paquetes, para que el APK
  se siga instalando normal cuando Google aplique la verificación en todo el mundo (2027).
- **Después, intentar Google Play.**
- **Paso a paso, sin carreras.** CG: «esta vez lo vamos haciendo paso a paso… hasta enero podemos tener algo bien
  sólido». No es una entrega de 2 o 3 días.
- **Capacitar a CG.** Es su primera vez. Cada paso se explica en sencillo: qué es, por qué y qué pide. Luego él decide.
- La sesión General sigue con el código de la 2.2.0. Si esta sesión necesita tocar el código de la app (por ejemplo,
  una variante para Play), lo avisa primero para no pisarse.

## 2. Lo que CG ya decidió

1. Android Developer Console con cuenta de **distribución completa** (US$25 una sola vez).
2. Intentar la Play. Cómo quiere presentarla: Life Music es un **reproductor de música**, no «una app del catálogo de
   YouTube».
   - **Lo propio:** música local, quitar la voz (karaoke), clips para grabar y mandar, personalización total, Mixed
     Editor y Bandas.
   - **El catálogo:** complementa para tener todo en un solo lugar, siempre con créditos.
   - **Referencias que CG estudió:** Mulify y «Music iOS 26», con millones de descargas en la Play.
3. General ya dijo su reparo **una vez** (riesgo de política para un cliente no oficial con descargas) y CG decidió
   intentarlo. **No repetir la objeción.** Lo que sí toca es leer las políticas vigentes y preparar la app y la ficha
   para cumplirlas (§5).

## 3. Lo verificado el 08-12 (fuentes oficiales)

- La verificación rige desde el 30-09-2026 solo en Brasil, Indonesia, Singapur y Tailandia, y solo para 7 tiendas.
  La instalación directa todavía no está cubierta. Llega a todo el mundo en 2027; Heise dice que desde enero.
- Google: «As long as your apps are registered, your users' install experience will stay the same». Una app sin
  registrar solo entra con el «flujo avanzado» (modo desarrollador, reinicio y 24 h de espera) o por ADB. Eso es lo
  que CG vio en el A04s.
- **Para quien reparte fuera de la Play basta la Android Developer Console.** Pide cuenta de Google con verificación en
  dos pasos, perfil de pagos (nombre legal y dirección) y correo de contacto.
- **Cómo se registra un paquete:**
  1. Nombre del paquete.
  2. Huella SHA-256 de la llave de firma.
  3. Como el paquete ya existe, un APK firmado con la llave de release que lleva en `assets` un fragmento que da la
     consola.
  - Se pueden registrar varias llaves por paquete. **Sin la llave no se puede registrar.**
- Solo se verifica la identidad: «does not collect information about the app content or functionality».
- Fuentes: [developer.android.com/developer-verification](https://developer.android.com/developer-verification),
  [blog de marzo](https://android-developers.googleblog.com/2026/03/android-developer-verification.html),
  [blog de junio](https://android-developers.googleblog.com/2026/06/android-developer-verification.html) y
  [Heise](https://www.heise.de/en/news/Starting-January-2027-Google-expands-Android-developer-verification-worldwide-11534186.html).

## 4. Inventario

- **Paquetes:**
  - `com.cglabs.lifemusic`: Life Music 2.1.2, código 37, publicada el 03-12;
  - `com.cglabs.lifemusic.car`: Life Music for Car, que lleva su propia sesión, con quien hay que coordinar;
  - `.debug` es solo para pruebas y no se registra.
- **SDK:** minSdk 26, targetSdk 36, compileSdk 36.
- **Llave de release:** `CG LABS Projects/_Claves/lifemusic-release.keystore`. Está fuera del repositorio y sus
  contraseñas van en `local.properties`, que también está ignorado.
  - Nunca se sube ni se muestran las contraseñas.
  - **Lo primero es confirmar con CG que hay una copia fuera de este PC.**
  - La huella SHA-256 se saca sin contraseñas, del APK ya publicado, con `apksigner verify --print-certs <apk>`.
    `keytool -printcert -jarfile` no sirve porque el APK solo lleva la firma v2; lo confirmó la sesión Despliegue
    el 08-12.
- **Distribución de hoy:** APK arm64 y universal en GitHub Releases y lifemusic.app, más el actualizador propio de la
  app, que descarga e instala el APK.
- **Política de privacidad:** lifemusic.app/privacidad. Cambia con la 2.2.0 (estadísticas, fallas y registro en
  línea; ver `docs/versiones/2.2.0/ficha-tecnica.md` §8).
- **Licencia:** GPL-3.0 heredada. Es un fork educativo: InnerTune → Metrolist → Echo-Music → Life Music.

## 5. El camino, para enseñárselo a CG

**Fase A · Android Developer Console.**
1. CG abre la cuenta: individual, distribución completa, US$25, verificación de identidad. **Lo hace él:** pagos,
   documentos y contraseñas nunca los escribe Claude.
2. Registrar `com.cglabs.lifemusic`: la huella SHA-256 y luego el APK de prueba de propiedad.
3. Lo mismo con `com.cglabs.lifemusic.car`, de acuerdo con la sesión del carro.

**Fase B · Google Play.** Es otra consola y otra cuenta. Verificar todo en las páginas oficiales vigentes antes de
dárselo a CG como hecho.
- **Cuenta personal nueva:** hasta donde sabe General, antes de producción pide una prueba cerrada con 12 probadores
  durante 14 días. Confirmarlo.
- **Ficha:**
  - nombre, textos, ícono de 512, gráfico de 1024×500 y capturas;
  - categoría Música y audio, clasificación de contenido, público objetivo y sin anuncios;
  - formulario de Seguridad de los datos, que tiene que cuadrar con la 2.2.0, y la política de privacidad.
  - Sin marcas ajenas en el nombre, el ícono ni las capturas.
- **Técnico, para una variante «play»:**
  - **AAB en vez de APK.**
  - **Play App Signing:** decidir si se sube la llave actual. Si Play firma con otra, quien tiene el APK no podría
    actualizar desde la Play sin desinstalar.
  - **Sin actualizador propio ni `REQUEST_INSTALL_PACKAGES`.** Las políticas de Play limitan que una app se actualice
    por fuera de la tienda y ese permiso.
  - **Revisar los permisos sensibles** y los tipos de servicio en primer plano.
  - **Actualizaciones dentro de la app con la API de Play** (`com.google.android.play:app-update-ktx`). CG la conoce
    como usuario: la barra «Actualización disponible» y la pantalla de Play con la barra de progreso.
    - Dos modos: flexible (baja de fondo y al final pide reiniciar) e inmediato (pantalla completa de Play).
    - Solo funciona si la app vino de la Play. Se prueba con «Compartir apps internamente» o la pista de prueba
      interna.
    - La prioridad (0 a 5) solo se pone por la API de publicación.
    - Va solo en la variante «play»; la de lifemusic.app conserva el actualizador propio. **CG pidió dejarla para
      después (08-12).**
- **Políticas por leer con calma:** propiedad intelectual y contenido de terceros, descargas, y cómo se presenta un
  reproductor de música. Mirar también cómo se presentan Mulify y las otras que CG nombró.

## 6. Reglas que hereda esta sesión

- **Pagos, contraseñas, códigos y datos de identidad los pone CG.** Claude guía paso a paso.
- **Enviar a revisión, publicar o pagar, solo con la orden explícita de CG en ese momento.**
- En español, claro y con cariño. Cuando CG se asusta, primero la persona y luego el trabajo.
- **Siempre `adb -s <serial>`.** Nunca desinstalar ni borrar datos en los teléfonos. El S25 es `R5GL64Z9YJR`.
- **Reparto del trabajo:** las capturas y gráficos de la ficha van a «Diseño y marca» y los textos a «Comunicaciones».
  Esta sesión les escribe el brief, con el sí de CG.
- **La memoria del proyecto es la misma.** Leer `verificacion-desarrollador-android.md`, `github-2fa-recuperacion.md`,
  `life-music-fork-echo.md`, `publicar-solo-con-orden-explicita.md` y `objecion-una-vez.md`.

## 7. Primer paso sugerido

1. Explicarle a CG la Fase A en sencillo y repasar lo que necesita tener a mano: la cuenta de Google con verificación
   en dos pasos, un medio de pago y su documento.
2. Confirmar que la llave de release tiene respaldo fuera del PC.
3. Sacar la huella SHA-256 del APK 2.1.2 publicado.
