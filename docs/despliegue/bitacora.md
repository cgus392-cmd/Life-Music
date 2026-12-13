# Bitácora · Life Music · Despliegue

Lo que se va haciendo, paso a paso. El plan completo está en `brief-sesion-despliegue.md`.

## Fase A · Android Developer Console

| Paso | Estado | Quién |
|---|---|---|
| Huella SHA-256 de la llave de release | **Hecho** (08-12) | Claude |
| Copia de la llave fuera de este PC | **Drive hecho** (08-12); memoria USB pendiente | CG |
| Abrir la cuenta (distribución completa, US$25) | **Hecho y pagado** (08-12) | CG |
| Verificar la identidad (cédula) | **Aprobada al instante** (08-12) | CG |
| Verificar el teléfono de contacto | **Hecho** (08-12) | CG |
| Registrar `com.cglabs.lifemusic` | **Registrado** (08-12), clave «Verificado» | CG + Claude |
| Registrar `com.cglabs.lifemusic.car` (con la sesión del carro) | Pendiente | CG + Claude |

### 08-12 · Qué pide la cuenta (guía oficial leída hoy)

Fuentes: [la guía de la consola](https://developer.android.com/developer-verification/guides/android-developer-console),
[distribución completa](https://developer.android.com/developer-verification/guides/full-distribution) y
[las preguntas frecuentes](https://developer.android.com/developer-verification/guides/faq).

- **Dónde se abre:** <https://android.google.com/developerconsole/developers>.
- **Cuenta individual de distribución completa:**
  - documento de identidad oficial con foto;
  - un comprobante de domicilio, como un recibo de servicios;
  - correo y teléfono privados, que se confirman con un código;
  - US$25.
- **Lo que tarda:** llenarlo, unos 10 minutos si se tiene todo a mano. La revisión de Google no dice cuánto tarda.
- **Pagar una sola vez:** la guía no lo dice con todas las letras, solo que es parecido a la cuota de la Play, que sí es
  única.
- **Lo que no dice la guía:**
  - si el nombre o la dirección se muestran al público;
  - cómo se llama el archivo del fragmento dentro de `assets/`. Eso lo da la consola.
- **Dato nuevo:** según las preguntas frecuentes, una cuenta de **Play Console** también sirve como único lugar para
  verificar las apps que se reparten fuera de la Play. CG tiene que elegir entre la consola aparte y la Play Console
  de una vez.

### 08-12 · Comprobante de domicilio para Colombia

CG eligió la **A**: la Developer Console aparte. No tiene recibos a su nombre. Según la
[página de requisitos para Colombia](https://support.google.com/android-developer-console/answer/16501669?hl=es&co=GENIE.CountryCode%3DCO),
una persona entrega una identificación colombiana con foto (cédula, pasaporte o licencia) **y** un comprobante de
domicilio. Los que acepta son:

- una identificación oficial con foto **que traiga la dirección**;
- un recibo de luz, agua, gas, internet o televisión por cable;
- un extracto de seguro (de vivienda, de salud…);
- un **extracto bancario o de tarjeta de crédito**.

Condiciones:
- el nombre y la dirección tienen que ser **exactamente iguales** a los del perfil de pagos;
- el documento tiene que ser de los **últimos 90 días**.

La página no dice qué pasa si la verificación falla, ni si se devuelven los US$25. Para dudas, Google tiene un
[formulario de contacto](https://support.google.com/android-developer-console/contact/developer_verification_issue).

### 08-12 · Registro de la cuenta, primer intento

- **Lo que ya se eligió en la consola** (navegador de la app, con la cuenta de Google de CG):
  - tipo de distribución: **completa**;
  - tipo de cuenta: **Personal**;
  - nombre de la cuenta: **«CG LABS»**, que solo sirve de referencia y no se muestra al público.
- **Se detuvo en el perfil de pagos.** El único documento de CG es el extracto de su tarjeta de crédito Nu, con corte el 28-11.
  - **La dirección viene cortada:** «…casa, casa de», sin ciudad.
  - El nombre aparece con un solo apellido.
  - CG no tiene recibos a su nombre. Sus otras cuentas (Nequi y ahorros Nu) no le resuelven esto.
- **Opciones:**
  1. Corregir la dirección en la app de Nu y usar el extracto del corte del 28-12.
  2. Un certificado de la EPS, que cuenta como «extracto de seguro de salud», si trae la dirección.
- **08-12, 15:11:** CG corrigió la dirección en Nu. Quedó corta y completa, con ciudad y departamento (Soledad,
  Atlántico). El extracto con corte el 28-12 ya debería traerla.
- **El nombre:** CG tiene dos apellidos, pero en Nu se registró sin el segundo, que era opcional. Tiene que pedirle a Nu,
  por el chat de ayuda, que lo agregue tal como está en la cédula. Si no, el nombre no coincide con el del perfil de pagos.
- **No pagar ni crear el perfil de pagos** hasta tener el documento: la dirección del perfil tiene que copiarse letra por
  letra del documento. *(CG decidió después seguir sin esperar; ver abajo.)*

### 08-12 · Cuenta creada y pagada

- **El perfil de pagos.** Solo se permite un perfil personal por país, así que se corrigió el que ya existía para Colombia
  (ID 8300-9835-3338, antes «CG US»). Quedó así:
  - nombre: **Camilo Andres Garcia Alcazar**;
  - dirección: **Calle 61B #3-45, Soledad, Atlántico, 083005, Colombia**.

  Se revisó después de recargar la página. Hay otro perfil, «camilo», en Estados Unidos (Kentucky). **Ese no se usa.**
- **Pasos ya hechos en la consola:**
  - el perfil de pagos de Colombia, vinculado;
  - «Acerca de ti», con un texto y el sitio <https://lifemusic.app>;
  - el contacto: correo, idioma español de Latinoamérica y teléfono, que puso CG.
- **Las condiciones:** decían «Si no logramos verificar tu identidad, no se reembolsará la tarifa de registro». CG decidió
  pagar de una vez. Él mismo aceptó y pagó los **US$25**.
- **Lo que queda:**
  - **Verifica tu identidad.** No tiene fecha límite en pantalla y puede hacerse después. La ventana pide una identificación
    oficial: licencia, pasaporte, **cédula** o permiso de residencia. Dice que *quizá* pida también un documento con la
    dirección. Antes de empezar, CG marca dos casillas: el uso de sus datos por Google Payments, y que puede tapar
    datos sensibles como la huella dactilar.
  - **Verifica tu número de teléfono.** Está bloqueado hasta que Google acepte la identidad.
- **Registrar paquetes:** la consola no deja hacerlo hasta terminar estas dos verificaciones.

### 08-12 · Identidad aprobada

- **Lo que se mandó:** CG subió las dos caras de la cédula. La consola leyó el nombre de la cédula (CAMILO ANDRES · GARCIA
  ALCAZAR) y pidió confirmar la dirección. Se dejó la **dirección original**, «Calle 61B #3-45», la misma del perfil de
  pagos, y no la que proponía Google («Cl. 61B»). El barrio «Villa Carmen Etapa 2» quedó en el campo de barrio.
- **Resultado:** «Verification successful». Fue **al instante** y **no pidió comprobante de domicilio**, así que el extracto
  de Nu no hizo falta. Google dice que manda los detalles al correo.
- **Lo que sigue:** verificar el teléfono de contacto. En la página Identidad, CG revisa el número, le da «Verificar» y
  escribe el código que le llega por SMS o por llamada. Después se registran los paquetes.
- **El teléfono:** CG lo verificó. Con eso la cuenta quedó completa y se abrió «Registrar nombre de paquete».

### 08-12 · Registro de `com.cglabs.lifemusic`

1. **El nombre.** Paquete `com.cglabs.lifemusic`, nombre descriptivo «Life Music». Antes se confirmó en
   `app/build.gradle.kts:33`. La consola lo guardó como **borrador**.
2. **La clave.** Google ya sabía que el paquete «está en uso en Android» y mostró **una sola huella apta**: la nuestra,
   `93:E9:5E:0A:…:B5:7D:03`, idéntica. Se eligió y quedó puesta.
3. **El APK de prueba.**
   - Lo que pide la consola: un APK firmado con la llave de release que traiga
     `assets/adi-registration.properties`. El nombre tiene que ser exactamente ese. Dentro va el fragmento de la cuenta,
     que para esta cuenta es `D37ZVLVMQKKZGAAAAAAAAAAAAA`. Se revisó contra el
     [ejemplo de Google](https://github.com/android/security-samples/tree/main/AndroidDeveloperVerificationAPKSigningExample):
     el fragmento va solo, con un salto de línea al final.
   - **No se tocó el código de la app.** La consola permite usar un proyecto vacío, así que se armó un APK mínimo, sin
     código, con `aapt2` + `zipalign` + `apksigner`. El script es `Life Music/_Despliegue/armar-apk-registro.ps1`. Lee las
     contraseñas de `local.properties` sin mostrarlas. Para otro paquete se usa
     `-Paquete <nombre> -Fragmento <fragmento> -Salida <ruta.apk>`.
   - Lleva `versionCode 1`, así que Android no deja instalarlo encima de la app real.
   - El APK es `Life Music/_Despliegue/lifemusic-registro-google.apk` (12.714 bytes).
   - **Comprobado:** firma v2 y v3 válida, certificado `CN=CG LABS…` con SHA-256 `93e95e0a…b57d03`, paquete
     `com.cglabs.lifemusic`, y el fragmento dentro.
4. **Envío:** CG subió el APK y le dio «Enviar». La clave pasó a «En revisión» y, unos 15 segundos después, al recargar:
   paquete **«Registrado»**, clave **«Verificado»**. Desde ahí la consola deja «Agregar clave», por si algún día cambia la
   llave.

### 08-12 · Cierre del día

CG cerró la jornada: «terminamos una buena etapa hoy». Lo que queda para la próxima vez:

1. **Registrar `com.cglabs.lifemusic.car`.**
   - Es el mismo método: el script `Life Music/_Despliegue/armar-apk-registro.ps1` con el fragmento
     `D37ZVLVMQKKZGAAAAAAAAAAAAA` (es de la cuenta).
   - Antes se le avisa a la sesión del carro. El registro no toca su código.
2. **Hacer la copia física de la llave** en una memoria USB de marca. Antes de copiar, se prueba con `probar-usb.ps1`, porque
   la «General UDisk» era de capacidad falsa.
3. **Fase B:** intentar la Google Play, cuando CG lo decida.
4. Recordarle a CG que borre `Descargas\extracto-tc-sin-clave.pdf`: es su extracto sin clave y ya no hace falta.

Aparte, se hizo una pieza de celebración en `Brand/redes/2026-12-08-desarrollador-verificado/`: HTML, MP4 y PNG, en claro
y en oscuro, al estilo Google. **Fue provisional y CG la dejó así**, sin la cabecita de Android. Esta sesión es de
despliegue: las piezas de diseño van a «Diseño y marca».

**Por qué Google ya conocía el paquete:** Play Protect revisa las apps instaladas en teléfonos con servicios de Google,
también las que no vienen de la Play. De ahí saca el paquete y la huella de la firma, no lo que hay adentro de la app. Por
eso solo ofreció nuestra huella, y nadie sin la llave de CG LABS puede registrar `com.cglabs.lifemusic`.

### 08-12 · La huella de la llave

Sacada con `apksigner verify --print-certs` (build-tools 36.0.0). No hizo falta ninguna contraseña. `keytool -printcert -jarfile`
no sirve aquí: el APK va firmado solo con el esquema v2, sin v1, y keytool solo lee v1.

- **APK revisado:** `app-arm64-foss-release.apk` de la 2.1.2. Pesa 55.168.997 bytes y su sha256 es `dc289352…`, igual al publicado.
- **Certificado:** `CN=CG LABS, OU=Life Music, O=CG LABS, C=CO`, RSA de 4096 bits.
- **SHA-256 del certificado:**

```
93:E9:5E:0A:71:7B:D0:EC:D5:3E:E7:0A:46:5E:D3:CA:A5:B1:45:9F:A7:12:F4:7C:4A:0A:0F:21:02:B5:7D:03
```

- **El carro usa la misma llave:** `app-armeabi-car-release.apk` (`com.cglabs.lifemusic.car`, 0.3.0-prueba.1) da la misma huella.
  Una llave y una huella para los dos paquetes.

### 08-12 · Copias de la llave

Busqué archivos `.keystore` y `.jks` en Documentos, Descargas y Escritorio. No hay carpetas de OneDrive ni de Google Drive
en el PC. Solo apareció una copia: `CG LABS Projects/_Claves/lifemusic-release.keystore`, del 07-09-2026. CG no tenía otra
copia, así que la hacemos hoy.

- **Google Drive:** se creó la carpeta «CG LABS · Respaldo de llaves». El conector no deja que Claude suba archivos
  `.keystore`, así que la llave la arrastra CG a mano. Va sin contraseñas. **Subida y comprobada el 08-12:** pesa 4.334 bytes, igual que la del PC, y es privada (nadie más tiene acceso).
- **USB «General UDisk» de 3,75 GB (E:):**
  - antes de formatear, la única canción que tenía se copió a `Música` y se comprobó por sha256;
  - el formato a NTFS **falló tres veces**. `Format-Volume` dio «Invalid Parameter» con y sin permisos de administrador;
    `format.com` dijo «Formato completado» y enseguida «Error de formato»;
  - al leer la memoria sale «Error de datos (comprobación de redundancia cíclica)», y el registro de Windows trae
    varios Ntfs 55 («daño en la estructura del sistema de archivos») a las 14:00;
  - **confirmado:** la memoria no guarda bien los datos. **Probable, sin verificar:** está dañada o es de capacidad
    falsa. NTFS escribe una copia de su arranque al final del disco y, en una memoria que miente su tamaño, esa
    escritura daña el principio;
  - **no sirve para el respaldo.** Hace falta otra USB de marca.
- **Segundo intento, el mismo 08-12.** CG la formateó en FAT32 desde Administración de discos y quedó legible. Antes de
  copiar nada, se probó la capacidad real: se llenaron 3.776 MB con un patrón conocido, se leyeron directo de la memoria
  sin la caché de Windows (`FILE_FLAG_NO_BUFFERING`), se compararon y se borraron. Escribe a 11 MB/s y lee a 13 MB/s.
  - **Resultado:** los primeros ~116 MB se leen bien. Desde ahí, **3.660 MB salen distintos de lo que se escribió**.
  - **Confirmado:** es una memoria de **capacidad falsa**. Dice 4 GB y en realidad guarda unos 128 MB. Todo lo que pasa
    de ahí se pierde sin aviso, y puede pisar lo del principio. Eso también explica el NTFS dañado.
  - **No se copió ninguna llave.** Hace falta otra memoria de marca, comprada en un lugar confiable, y probarla igual
    antes de usarla.
