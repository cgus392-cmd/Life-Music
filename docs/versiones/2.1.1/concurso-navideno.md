# Concurso navideño de Life Music (2.1.1) — bases y plan técnico

> **Nombre público: «El Aguinaldo de Life Music»** (lo eligió CG el 14-11, según Diseño). El lema es «cada amigo que
> invitas prende una luz» y la meta, 10.000. Las piezas con los prompts de Flow para 7 videos y 12 imágenes, más el
> calendario de publicaciones, están en `Brand/redes/2026-11-concurso-navideno/LEEME.md`. Para el video «Cómo
> participar», Diseño necesita dos pantallas reales de la 2.1.1 grabadas en el S25: la **inscripción** y **«Mi link»**.

Estado: **fase 2 (planteamiento)**, escrito el 14-11-2026 con las decisiones de CG del mismo día. Todavía no hay
código. Antes de ir al público, **lo revisan los beta testers en la Sala de control** (`lifemusic.app/equipo`).

## 1. Decisiones de CG (no se discuten)

- **El último concurso del año.** Después, Life Music queda en pausa, no retirado.
- **Duración: 12 a 15 días como máximo.** «Hasta el 21 de diciembre es demasiado; la gente también tiene que comprar
  ropa».
- **Mecánica:** misiones, y escuchar música también suma puntos.
- **Formato:** eliminatorias. Quien no alcanza el corte de cada ronda queda fuera, hasta una **final de 4**.
- **Lo más importante: los links de invitación.** Cada participante tiene su link propio con un código; quien baja la
  app por ese link confirma el código al abrirla. La meta del proyecto es llegar a **unas 10.000 descargas**.
- **Premios** (los paga CG de su bolsillo, sin patrocinio comercial):
  - 1.º: AirPods Pro 3 originales (**por confirmar si es uno o dos pares**);
  - 2.º: un carrito de SHEIN o una tarjeta de regalo universal (**falta el valor**);
  - 3.º: 100.000 COP (**falta cómo se paga**).
- **Coljuegos: CG pidió no tocar el tema.** Es un círculo cerrado y sin beneficio comercial.

## 1c. El saldo, regla vigente (CG, 02-12)

**Esta regla reemplaza lo que digan 1b y las notas viejas sobre el saldo.**
- **6.000 COP por cada amigo** que confirma el código en un teléfono nuevo, con **tope de 200.000 COP por persona**.
- **Lo cobra todo el que junte 5 amigos o más** (30.000 COP o más), llegue o no a la final. Antes (01-12) lo cobraban
  solo los 4 de la final.
- Es aparte de las luces: no vuelve a cero entre rondas y sigue sumando aunque la persona quede fuera de una ronda.
- Quien gana un premio se lleva también su saldo. Se entrega al terminar el concurso, después de verificar.
- Los padrinos de iPhone no cobran saldo. La tarjeta del 2.º es fija: 150.000.
- Calendario real: inscripción el 2, ronda 1 del 2 al 5 (pasa la mitad de arriba, máximo 8), semifinal del 6 al 8
  (pasan 4), final el 9 y el 10 (ganan 3).

## 1b. Reanudación (CG, 30-11)

El concurso se pausó el 24-11 y CG lo reanuda: **empieza el 2 de diciembre** y «las políticas se actualizaron».
- **Premios confirmados:** 1.º unos AirPods Pro 3 (un par); 2.º tarjeta de regalo de 150.000 COP de base que sube
  6.000 COP por cada invitado que confirme el código, con **tope de 200.000 COP**, entregada al ganador después de
  verificar que cumplió las reglas; 3.º 100.000 COP.
- **Gana quien tenga más luces** (los puntos se llaman luces en la app).
- **Anonimato:** el público ve la lista y las luces, pero de cada participante solo la inicial (`censurar()` en
  `comunidad/src/concurso.js`); la app muestra la fila propia con el apodo completo. Nombres solo en la Sala.
- **Invitado:** cuenta con solo confirmar el código en un teléfono nuevo (sin los 30 min en 2 días).
- **Misión navideña (01-12):** 5 canciones distintas (30 s o más) de 6 playlists navideñas en un mismo día = 10 luces,
  una vez por ronda. Playlists en `Aguinaldo.PLAYLISTS_NAVIDENAS` (oficiales de YouTube Music + parranda de la comunidad).
- **Calendario nuevo:** pendiente del sí de CG (propuesta: inscripción 2–3 dic, ronda 1 4–7, semifinal 8–11, final
  12–15, ganadores 16).

## 2. Calendario (CG, 14-11: «empezamos el 16, que no llegue a las velitas»)

| Etapa | Fechas | Días | Quién pasa |
|---|---|---|---|
| Inscripción | **lun 16 – mar 17 nov** | 2 | Todos reciben su link y **ya pueden invitar** (cuenta en la ronda 1) |
| Ronda 1 | mié 18 – sáb 21 nov | 4 | La mitad de arriba, con un máximo de 8 |
| Semifinal | dom 22 – mié 25 nov | 4 | Los 4 mejores |
| **Final** | jue 26 – dom 29 nov | 4 | 1.º, 2.º y 3.º por puntos de la final |
| Ganadores | **lun 30 nov** | — | Anuncio en la app, la web y redes. Premios antes del 7 dic (velitas) |

- 15 días en total.
- ~~**Cada ronda arranca de cero:** clasifica con los puntos de esa ronda, y la tabla general queda solo para mostrar.~~
- **CAMBIO DE CG, 03-12 (en pleno concurso):** las luces **se acumulan** de ronda en ronda (si se reinician, la gente
  siente que pierde lo hecho y se va). Clasifica y gana quien lleve más luces en total. En la **semifinal y la final la
  tabla va oculta**: el público solo ve las iniciales de quienes siguen, sin luces ni puestos; cada quien ve sus propias
  luces en la app. Al terminar se revelan los ganadores. Todo es del servidor (`concurso.js`: `etapasHasta`,
  `tablaOculta`, `ordenOculto`): la app 2.1.1/2.1.2 no cambió, con la tabla vacía el árbol de puestos no se pinta.
- **Empates:** gana quien llegó primero a ese puntaje.
- **El calendario es apretado.** Para el lunes 16 tienen que estar el servidor (B2) y la página de inscripción con su
  link (B4). La app 2.1.1 con el concurso (B3) **tiene que salir a más tardar el martes 17 por la noche**, para que la
  escucha y las misiones cuenten desde la ronda 1. Las fechas viven en `nav_etapas`: si algo se atrasa, CG corre las
  rondas un día sin tocar la app.
- **Los beta testers** revisan en la Sala el lunes 16, mientras corre la inscripción.

## 3. Puntos

| Acción | Puntos | Tope | Cómo se verifica |
|---|---|---|---|
| **Invitado activo** | **50** | Sin tope | Teléfono nuevo + el código confirmado. **CG, 30-11: ya no hace falta escuchar 30 min en 2 días; con el código basta** |
| Escuchar música | 1 cada 10 min | 30 al día | Minutos reales de reproducción, como en el reto de septiembre (`concurso/`) |
| Mezclar una lista con el Mixed Editor | 15 | 1 por ronda | Evento al empezar una mezcla con `mixedEditor` prendido |
| Escuchar juntos en una Banda | 15 | 1 por ronda | Evento de Bandas (sesión con 2 o más personas) |
| Compartir una letra en tu estado | 10 | 1 por ronda | Evento al compartir la imagen vertical de la letra |
| Escuchar la «mezcla navideña» completa | 10 | 1 por ronda | Lista navideña que arma CG; cuenta al terminarla |
| Reportar un error real | 20 | 3 en total | CG lo valida en la Sala |
| Calificar la app en `lifemusic.app/calificar` | 10 | 1 en todo el concurso | La reseña queda ligada al código |

## 4. Las invitaciones, de punta a punta

1. **El link:** `lifemusic.app/i/CODIGO` (código corto, por ejemplo `CAMI42`). La página dice «X te invita a Life
   Music», ofrece el APK de su teléfono (`/apk-arm64`, etc.) y **copia el código al portapapeles**.
2. **El primer arranque** de la app (instalación nueva): en la bienvenida sale «¿Te invitó alguien?» con el código ya
   puesto si está en el portapapeles. Un toque y se confirma.
3. **El enlace directo:** la página tiene «Ya la instalé: abrir Life Music» → `lifemusic.app/i/CODIGO` como App Link
   (como el QR del TV) → la app abre con el código.
4. **¿Por qué hay que confirmar?** Android no le dice a una app de qué link la bajaron; eso solo pasa en la Play Store
   (install referrer), y Life Music se publica en GitHub.
5. **Antitrampa:**
   - un teléfono = una invitación, con una huella del aparato hecha con sha256;
   - no puedes invitarte a ti mismo;
   - el invitado tiene que ser **nuevo**, sin instalación previa de Life Music en ese aparato;
   - ~~cuenta como **activo** solo después de 30 min escuchados en 2 días distintos~~ (**quitado por CG el 30-11**: la luz se prende al confirmar el código);
   - los emuladores no cuentan;
   - CG puede anular invitaciones y descalificar desde la Sala.

## 5. Lo que hay que construir (por bloques, en orden)

| Bloque | Qué | Dónde |
|---|---|---|
| **B1 · Bases** | Este documento convertido en bases cortas y claras para el público, con privacidad (Ley 1581) y qué es trampa | `docs/versiones/2.1.1/` y la web |
| **B2 · Servidor** | Tablas: participantes, invitaciones, eventos de puntos, rondas. Endpoints: inscribirse, mi estado, confirmar invitación, reportar minutos y eventos, tabla pública | Worker `comunidad/` (Cloudflare D1, gratis). Reusar la idea de `supabase/concurso.sql` (minutos con tope y secreto por teléfono) |
| **B3 · App 2.1.1** | Pantalla del concurso (reusar `concurso/ConcursoScreen.kt`, `TrofeoReto.kt` y `MarcadorDePuesto.kt`), «Mi link», «¿Te invitaron?» en la bienvenida, los eventos de las misiones y el App Link `/i/` | `app/src/main/kotlin/com/cglabs/lifemusic/concurso/` |
| **B4 · Web** | Página `/i/CODIGO`, tabla pública y bases | `web/` (Pages) |
| **B5 · Sala de control** | CG ve los participantes, valida los reportes, anula invitaciones y descalifica | `equipo/` + `web/equipo` |
| **B6 · Piezas** | Imagen, video y comunicado, solo con la orden de CG | Sesión «Life Music · Diseño y marca» |
| **B7 · Pruebas** | CG en el S25 + los beta testers en la Sala, y después el ritual de la 2.1.1 con el «publica» | — |

## 6. Preguntas abiertas para CG

1. ¿El primer premio es un par o dos pares de AirPods Pro 3?
2. ¿Cuál es el valor del carrito de SHEIN o de la tarjeta?
3. ¿Cómo se paga el tercer premio?
4. ¿Le sirven las fechas del punto 2?
5. ¿Quién puede participar: cualquiera con la app o solo el círculo que CG invite? ¿Hace falta ser mayor de 18?
6. ¿Cómo se llama el concurso para el público? (el nombre y la imagen los propone Diseño)

## 7. Avance (cada agente anota aquí lo que hizo)

- **14-11, Claude:** B2 empezado.
  - **Tablas:** `comunidad/concurso-navideno.sql` (commit 522b66a3, probado en SQLite local, **sin aplicar** en la D1
    remota). Son `nav_etapas`, `nav_participantes`, `nav_invitaciones`, `nav_puntos` y `nav_escucha`.
  - **Lo que sigue en B2:** los endpoints en `comunidad/src/index.js`, con el mismo estilo de las rutas de
    prerregistro y calificar:
    - `POST /concurso/inscribirse`: con id, secreto, apodo, nombre, correo, mayor_de_edad y aparato_hash. Devuelve el
      código.
    - `GET /concurso/estado`: etapas, tabla pública por etapa (apodo y puntos) y participantes.
    - `POST /concurso/mi-estado`: con id y secreto. Devuelve mis puntos por etapa, mis invitados (activos y en
      espera) y mi etapa.
    - `POST /concurso/invitacion`: con aparato_hash y código. Lo confirma el teléfono nuevo.
    - `POST /concurso/escucha`: minutos por día del participante, y también del invitado, para que su invitación se
      active.
    - `POST /concurso/evento`: misiones.
    - **El cierre de cada etapa:** al pasar `hasta`, quedan los N mejores por puntos de esa etapa (empate: quien llegó
      primero). Se calcula al pedir el estado o con un cron gratis del Worker.
  - Agregar pruebas como las de `equipo/test/logica.test.mjs` (`node --test`), con la lógica pura en un archivo
    aparte.
- **14-11, Claude (más tarde): B2 HECHO en local.**
  - **Lógica pura:** `comunidad/src/concurso.js`, con 7 pruebas en `test/concurso.test.mjs`.
  - **Rutas con la base:** `comunidad/src/concurso-base.js`, conectadas en `src/index.js`:
    - `GET /concurso/estado`
    - `GET /concurso/invita?codigo=`
    - `POST /concurso/inscribirse`
    - `POST /concurso/mi-estado`
    - `POST /concurso/invitacion`
    - `POST /concurso/escucha`
    - `POST /concurso/evento`
  - **Prueba de punta a punta:** `test/concurso-punta-a-punta.mjs`, **26 de 26** contra `wrangler dev --local`. Cubre la
    inscripción, el apodo y el teléfono únicos, la edad, la página de invitación, las invitaciones (ya invitado, propia,
    participante, no nuevo), la activación con 30 min en 2 días y un solo pago, la escucha con tope y sin duplicar, el
    secreto, las misiones, la tabla pública sin correos y el «solo-app».
  - **SIN PUBLICAR.** Con el «publica» de CG:
    1. `npx wrangler d1 execute lifemusic-comunidad --remote --file concurso-navideno.sql`;
    2. `npx wrangler deploy`, desde `comunidad/`.
  - **Decisión mía (CG puede cambiarla):** se puede inscribir en la inscripción **y durante la ronda 1**. Después ya
    no.
  - **Lo que sigue:**
    - **B4 web:** la página `lifemusic.app/i/CODIGO`, que usa `GET /concurso/invita`, copia el código y lleva al APK,
      y la tabla pública con `GET /concurso/estado`;
    - **B3 app:** la pantalla, «Mi link», «¿Te invitaron?» en la bienvenida, el reporte de escucha (como el reto de
      septiembre en `concurso/`) y los eventos de las misiones.
- **14-11, Claude: maqueta aprobada y las luces de la comunidad.**
  - **Maqueta aprobada por CG:** `Brand/maquetas/2026-11-14-aguinaldo/`, con 4 láminas, un LEEME (colores, dp,
    animaciones, gama baja y TalkBack), `kit/` con 18 SVG y `fuente/piezas.js`, la geometría para Canvas. **Esa es la
    guía de B3.**
  - **Las luces de la comunidad** (pedido de CG): el número de la guirnalda es el **mayor** entre las descargas reales
    de GitHub y un número que CG **sube a mano desde la Sala** y que **nunca baja**.
    - En la Sala: `POST /equipo/api/aguinaldo/luces {valor}`, solo para el dueño. Rechaza bajar y lo anota en la
      bitácora.
    - En el estado: `GET /concurso/estado` trae `luces` y `metaLuces` (10.000, en la config `aguinaldo_meta`).
    - Commit fefb36e6. Probado en local: 9.000 luces con 845 descargas reales en GitHub.
    - **Siempre se dice «luces», nunca «descargas»**, en la app, la web y las piezas.
  - **Falta en B5:** el control en la página de la Sala (`web/equipo`), un campo «Subir luces» que llama esa ruta,
    junto a los medidores. Por ahora se puede usar con la sesión del dueño.
- **14-11, Claude: B3 primera versión (2.1.1-prueba.2, commit 4c85caf9), instalada en el S25 y arranca sin cierres.**
  - **Código:** `app/.../aguinaldo/`:
    - `Aguinaldo.kt`: el servidor, las claves, la huella del aparato, los minutos por día de Colombia y las misiones;
    - `PiezasAguinaldo.kt`: el bombillo prendido, apagado o en camino, la guirnalda, el regalo y el trazo del árbol;
    - `AguinaldoScreen.kt`;
    - `InvitacionAguinaldo.kt`.
  - **Pedido de CG:** todo con **Material You**. Solo las luces (ámbar, rojo y verde) tienen color fijo.
  - **Ganchos:**
    - **minutos:** al abrir la app (MainActivity) y mientras suena (MusicService, cada 10 min y al terminar cada
      canción), con un máximo de un envío cada 2 min;
    - **misiones:** Mixed Editor (`MixedEditor.kt`), Banda en vivo con 2 personas o más (`EnVivoScreen.kt`),
      compartir letra (`Lyrics.kt`) y calificar (`Calificacion.kt`);
    - **instalación nueva:** se marca al ver la bienvenida;
    - **App Link:** `/i/` en el manifiesto;
    - **entrada:** el bombillo ámbar en la barra de Inicio mientras `Aguinaldo.visible()`.
  - **Falta en B3:**
    - la misión «mezcla navideña», que necesita la lista de CG (su id) para detectar cuando se termina;
    - la nieve de fondo;
    - el «tirón» del bombillo al prenderse;
    - pulir el árbol con la maqueta (`fuente/piezas.js`);
    - probarlo todo con el servidor publicado.
  - **Para probar de verdad hay que publicar B2**, con el «publica» de CG. Como la inscripción abre el lunes 16, para
    que CG y los beta testers prueben antes se puede abrir la inscripción hoy en `nav_etapas` y borrar los datos de
    prueba el domingo por la noche (`delete from nav_participantes; ...`).
