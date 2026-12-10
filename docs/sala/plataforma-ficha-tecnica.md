# Sala de control · plataforma A «Consola» · ficha técnica

**Fecha:** 04-12-2026 · **Fase:** 2 de 4, la técnica · **Diseño elegido por CG:** A · Consola, el 04-12.
- La maqueta está en `Brand/maquetas/2026-12-04-sala-plataforma/`: `sala.html?p=a`, `png/a-*` y la sección A de
  `NOTAS.md`.
- El brief es `Brand/maquetas/2026-12-04-sala-plataforma/brief.md`.

**Nada de esto se programa hasta que CG responda las 3 decisiones del final.**

## 1. Qué cambia y qué no

| Pieza | Hoy | Con la Consola |
|---|---|---|
| Interfaz | `web/equipo/`: JS sin framework (equipo.js de 1.913 líneas), equipo.css y sala.css | Se reescribe desde cero (sección 2) |
| Servidor | Worker `lifemusic-equipo`, con D1 `lifemusic-equipo` y lectura de `lifemusic-comunidad` | **Se queda.** Solo se suman 4 cosas (sección 4) |
| Sesiones, pases, acta, jornada, Ley 1581 | El servidor ya las hace cumplir | **Igual.** La interfaz nueva no relaja ningún permiso |
| Enlace del pase `lifemusic.app/equipo#pase=LM-…` | Funciona | **Igual.** El código sigue sin llegar al servidor |
| Puerta en la app (Acerca de → Equipo) | Abre `lifemusic.app/equipo` | **Igual.** No hace falta APK |
| CSP de `/equipo` (`script-src 'self'`…) | Estricta | **Igual.** Todo se aloja en casa, sin CDN ni fuentes de afuera |

## 2. Con qué se programa (decisión 1)

**Recomiendo React + TypeScript + Vite + Base UI, con el CSS de Pulso escrito por nosotros.**
- **Base UI** son las piezas accesibles, sin estilo, sobre las que está hecho Kumo:
  - Dialog, Popover, Menu, Tabs, Tooltip;
  - Combobox para Ctrl K.
- **Kumo completo, no.** Trae Tailwind y la piel de Cloudflare, y tendríamos que pelearle cada color para volverlo
  Pulso. Con Base UI tenemos lo mismo que importa de Kumo (accesibilidad y teclado) sin su look.
- **JS sin framework, no.** La paleta Ctrl K, los paneles, las tablas con filtros y los diálogos accesibles hechos a mano
  son más trabajo y fallan más.
- React + TS + Vite es además el stack web de CG LABS.

**Cómo queda armado:**
- Fuente en `Echo-Music/sala/`.
- `npm run build` deja el resultado en `web/equipo/`, y se publica igual que hoy con
  `wrangler pages deploy web`. No hay servidor nuevo ni costo.
- Rutas con historial (`/equipo/frentes`, `/equipo/aguinaldo`…), con un respaldo en `_redirects` que manda
  `/equipo/*` a `/equipo/index.html`. La API sigue en `/equipo/api/*` y la atiende el Worker antes que Pages.
- Fuentes Geist y Geist Mono en woff2 desde la carpeta de la maqueta; los tokens salen de `sala.html`.
- Peso: entre 70 y 100 KB comprimidos entre React, ReactDOM y las piezas de Base UI que se usen. Se mide en el
  bloque 0.
- `Cache-Control: no-store` se mantiene, por privacidad.

**Pruebas en local:**
- Vite en modo desarrollo, apuntando a `wrangler dev` del Worker con una D1 local.
- Así ninguna prueba toca datos reales.

## 3. Pantallas y de dónde sale cada dato

| Vista | API que ya existe | Qué falta |
|---|---|---|
| **Resumen** · Necesita tu decisión | `/sala`, `/produccion`, `/pagos`, `/aguinaldo` | `GET /decisiones` junta todo en una lista (sección 4) |
| **Resumen** · Aguinaldo contra la meta | `/concurso`, `/aguinaldo` | — |
| **Resumen** · Actividad (gráfico con pestañas) | `/medidores`, `/monitoreo` | Una serie diaria para que la línea sea real (sección 4) |
| **Resumen** · Frentes y Servicios | `/sala`, `/monitoreo` | — |
| **Frentes**, con su panel de detalle | `/sala` | `GET /frentes/:id` con su historial de `avances` |
| **Ideas** (ciclo de 4 fases) | `POST /ideas`, `/ideas/:id/fase`, `/capa`, `/descartar` | — |
| **Versiones y descargas** | `/medidores` (GitHub) | La serie diaria |
| **Aguinaldo** | `GET /aguinaldo`, anular invitación, descalificar, regalo, luces, borrar ensayo | — |
| **Reseñas y sugerencias** | `/resenas/:id/estado`, `/sugerencias` | — |
| **Esperan tu luz verde** | `/produccion` (actas por contrafirmar, accesos, pagos) | Sale de `/decisiones` |
| **Personas, Pases y actas** | `/produccion`, `/invitaciones`, `/personas/:id/*`, `/actas/:id` | — |
| **Pagos de apoyo** | `/pagos`, `/pago/*` | — |
| **Solicitudes y política** | `/solicitudes/:id/responder`, `/responsable` | — |
| **Monitoreo** | `/monitoreo` | — |
| **Conexiones** | `/yo` (sesiones), `/sesiones/:id/cerrar`, `/aparato/codigo` | — |
| **Bitácora** | `/produccion` (las últimas 60) | `GET /bitacora` con páginas y filtros |
| **Mi trabajo** (persona del equipo) | `/hoja`, `/pruebas/:id/marcar`, `/telefono`, `/pago`, `/mis-datos`, `/solicitudes` | — |
| **Puerta**: pase, acta, firma, enlazar aparato, política | `/estado`, `/arranque`, `/pase/ver`, `/acta/firmar`, `/aparato/enlazar`, `/politica/aceptar` | — |

## 4. Lo que se suma al servidor

Son cambios pequeños, con sus pruebas en `equipo/test/`:

1. **`GET /decisiones`** (solo el dueño). Junta en una lista ordenada:
   - los frentes en «espera a CG», con su texto de espera;
   - las actas por contrafirmar;
   - los accesos pendientes;
   - los pagos por revisar;
   - las solicitudes de datos abiertas;
   - las reseñas por moderar.
2. **`GET /bitacora?antes=&persona=&accion=`**: páginas de 50, filtros, y solo lectura, como debe ser una auditoría.
   **El dueño ve todo y la persona del equipo solo lo suyo.**
3. **`GET /frentes` y `GET /frentes/:id` (HECHOS en local, 04-12)**: la lista ligera (sin lo pesado de `/sala`) y el
   frente con su historial de la tabla `avances`, que ya existe. También `GET /ideas` (con quién la propuso y quién la
   lleva) y, en `/decisiones`, las ideas en fase 2 (luz verde) y 5 (lanzar). Las sesiones ponen al día su frente con
   `node equipo/avance.mjs <frente> --avance "…" [--remoto]`.
4. **Serie diaria (HECHA en local, 04-12):**
   - un Cron Trigger del Worker (gratis, `7 * * * *` en `wrangler.toml`) anota cada hora las descargas (total y por
     versión) y las luces de la comunidad en la tabla `serie(fecha, clave, valor, medida_en)`; el último número de cada
     día es el que queda. Migración: `equipo/migraciones/2026-12-04-serie.sql`;
   - con eso, «Luces de la comunidad» dibuja días de verdad desde el segundo día; mientras tanto dice desde cuándo anota;
   - «Descargas por versión» va en barras, una por versión: la más nueva en coral con su número encima.
   - En local se prueba con `wrangler dev --test-scheduled` y `curl "http://localhost:8787/__scheduled?cron=7+*+*+*+*"`.
5. **`GET /resumen`** (solo el dueño, sumado en el bloque 2): lo que pinta el Resumen **sin datos personales** —el
   Aguinaldo en cifras (luces, meta, cuántos participan, etapas), las descargas, la serie y los frentes—. Así el
   Resumen no baja los nombres y correos de los participantes, que siguen solo en `/aguinaldo`.
6. **Respaldo de GitHub:** la última lectura buena de las descargas queda en KV (`medidores:ultima`, una escritura cada
   10 minutos como mucho). Si GitHub no responde o se acaba el cupo de 60 consultas por hora, el Resumen muestra esas
   cifras y dice de qué hora son. Con cifras viejas el Cron no anota nada.

**Los frentes al día.** Hoy los frentes se escriben a mano con SQL, y por eso la Sala vieja se quedó en octubre y
noviembre.
- Se suma `equipo/avance.mjs`. Cada sesión lo corre al cerrar una tanda, por ejemplo:
  `node equipo/avance.mjs app --estado en-marcha --avance "…"`.
- Por dentro llama a `wrangler d1 execute` con la sesión de CG. **No hay claves nuevas y ninguna sesión ve un secreto.**

## 5. Plan por bloques

Cada bloque son tandas de 10 a 20 minutos, y aviso si alguna tarda más. Todo se prueba en local antes de subir.

| # | Bloque | Qué queda funcionando |
|---|---|---|
| 0 | **Esqueleto** | Proyecto Vite en `sala/`, tokens Pulso, barra lateral, barra superior, barra de 5 pestañas en el móvil, tema automático, `/estado` y `/yo` |
| 1 | **Puerta** | Pase (también por enlace `#pase=`), acta con firma dibujada, enlazar otro aparato, política. Es lo más delicado por lo legal, por eso va primero y con calma |
| 2 | **Resumen** ✔ (04-12, en local) | Decisiones, Aguinaldo, Actividad y Frentes/Servicios. Incluye `/decisiones`, `/resumen`, la serie con su Cron y el respaldo de GitHub en el servidor |
| 3 | **Producción** ✔ (04-12, en local) | Frentes con panel, Ideas y Versiones. Incluye `/frentes`, `/frentes/:id`, `/ideas`, las ideas en `/decisiones` y `avance.mjs` |
| 4 | **Comunidad** ✔ (04-12, en local) | Aguinaldo con todas sus acciones (subir luces, regalar, descalificar, devolver, anular, borrar el ensayo), y Reseñas y sugerencias. Incluye `GET /resenas` y `GET /aguinaldo/tablero` (Operaciones: solo apodo, luces y amigos) |
| 5 | **Equipo** | Luz verde, Personas, Pases y actas, Pagos de apoyo |
| 6 | **Datos y legal, y Sistema** | Solicitudes, Responsable, Política, Monitoreo, Conexiones y Bitácora con páginas |
| 7 | **Mi trabajo** | La vista de la persona del equipo, el aviso de solo lectura y «Lo que ves y lo que no» |
| 8 | **Ctrl K y repaso** | Paleta de comandos, teclado completo, revisión WCAG 2.2 AA con capturas en claro y oscuro, a 1440 y 390 |
| 9 | **Cambio** ✔ (09-12, subido el 10-12) | La nueva pasa a `/equipo` y la vieja se borra completa (decisión 3). Con ella se enciende la política v2 (sección 9). Lo rescatado y el orden para subir: `docs/sala/cambio-2026-12-09.md` |

**El tiempo, honesto:** son unas 25 tandas, más o menos 3 días de trabajo.

## 6. Riesgos y cómo se cubren

- **El Aguinaldo está en su recta final:** la semifinal empieza el 6-12 y el concurso termina el 10.
  - Los botones del concurso (descalificar, regalo, luces) viven en la Sala.
  - Por eso la Sala vieja sigue en `/equipo` sin tocarse hasta que termine (decisión 3).
- **Los permisos:** la interfaz nunca decide quién ve qué. Lo decide el servidor, como hoy, y cada endpoint nuevo
  revisa dueño, jornada y persona.
- **Lo legal:** el 04-12 CG ordenó actualizar la política con la Sala nueva (lo legal, dice, ya está resuelto). Queda
  como versión 2; ver la sección 9.
- **No se pierde nada:** antes del bloque 9 se repasa la tabla de la sección 3 completa contra la Sala vieja.

## 7. Decisiones de CG (04-12, aprobadas)

1. **Stack:** React + TypeScript (estricto) + Vite + Base UI, con CSS de Pulso propio.
2. **El botón «Publicar» publica de verdad:**
   - Las sesiones dejan cada cosa lista como **borrador**, por ejemplo un release de GitHub en draft.
   - El botón de la Sala lo publica en el acto desde el Worker, con una clave de GitHub que **CG crea y guarda con
     `wrangler secret put`**. Claude nunca la ve.
   - Lo que la Sala no puede publicar sola (redes, despliegues hechos desde una sesión) queda anotado con la firma de
     CG en la bitácora. La sesión le pregunta en una línea por el chat antes de subirlo.
   - Hecho el 09-12 en local: `equipo/src/publicar.js` y la tarjeta «Borradores en GitHub» en Versiones. La clave se
     llama `GITHUB_PUBLICAR`; cómo crearla, en `docs/sala/publicar.md`.
   - **Por qué:** una sesión no puede tomar como orden algo que lee en una base de datos; la orden tiene que llegar
     por el chat.
3. **Estreno:**
   - La nueva se arma y se prueba en local, con capturas para CG en cada bloque.
   - Cuando lo tenga todo, incluido el Aguinaldo, la vieja **se borra completa** y la nueva queda en `/equipo`, sin
     copia en `/equipo/anterior`.
   - Mientras tanto, `web/equipo/` no se toca y el build va a `sala/dist/`. (09-12, bloque 9: el build ya va a
     `web/equipo/` y la vieja se borró en local; se sube con «sube».)

## 8. Calidad y normas: cómo se cumple cada una

| Norma | Qué se exige | Cómo se comprueba |
|---|---|---|
| WCAG 2.2 AA (W3C; la 2.0 es la ISO/IEC 40500) | Contraste, teclado, foco visible, objetivos de 24 px o más (44 px en el móvil), nombres accesibles, sin depender del color | axe-core en cada vista, recorrido solo con teclado, medición de contraste de los tokens en claro y oscuro |
| ISO 9241-110 (principios de diálogo) | Que sirva para la tarea, que se describa sola, que sea controlable, que tolere errores y responda lo esperado | Cada acción con su estado, confirmación en lo delicado, poder deshacer donde se pueda, mensajes de error que dicen qué hacer |
| ISO 9241-210 (diseño centrado en las personas) | Diseñar con los roles reales | Las 3 vistas por rol (dueño, persona del equipo, puerta), probadas con CG |
| ISO/IEC 25010 (calidad del software) | Fiabilidad, seguridad, mantenibilidad, rendimiento | TS estricto, ESLint, pruebas con Vitest (lógica y permisos) y `node --test` en el Worker, presupuesto de peso medido en cada build |
| OWASP ASVS nivel 2 y CSP | Sesiones, permisos en el servidor, sin scripts de afuera | La CSP actual sin cambios, cookies `__Host-` HttpOnly, cada endpoint nuevo con su prueba de permisos |
| Ley 1581 de 2012 y Decreto 1377 de 2013 | Mínimo acceso, finalidad, derechos de la persona, autorización aparte, avisar los cambios de la política | Política v2 (sección 9), nueva aceptación cuando cambia la versión, historial de aceptaciones, «Lo que ves y lo que no» en la vista del equipo, la bitácora solo de lectura |
| Antibranding IA (`nada-de-patrones-ia`) | Ni el puntico de color, ni el punto que titila, ni tarjetas iguales, ni la fila de estadísticas, ni la etiqueta mono sobre cada bloque | Lista revisada contra las capturas antes de mostrar cada bloque |

## 9. Política de datos v2 (04-12, orden de CG)

**Qué cambia frente a la v1 (18-10):**
- «Cabina» pasa a «Sala de control» y «Camilo» a «CG». La sección 1 identifica a CG con el nombre del responsable.
- Se nombran datos que la Sala ya guardaba y la v1 no decía: los aparatos (sesiones), cada aceptación y lo que la
  persona escribe (ideas, notas, incidencias, sugerencias, solicitudes).
- Se suman los datos para el pago de apoyo (desde el 14-11), con su borrado automático (30 días después del pago o 60
  sin pago) y KV entre los servicios de Cloudflare.
- Secciones nuevas: «Quién puede verlos» y «Si esta política cambia».
- El acta pasa a la versión 2 con los mismos cambios de palabras y la cláusula de datos de usuarios ampliada a quienes
  participan en los concursos. Las actas ya firmadas guardan su propio texto y no cambian.

**Dónde vive:**
- El texto: `sala/src/vistas/puerta/Politica.tsx`. El acta: `actaDe()` en `equipo/src/logica.js`, por versión, con
  prueba en `equipo/test`.
- El Worker pide aceptar de nuevo cuando la versión aceptada es menor que `politica_version`. La pantalla dice qué
  cambió. Cada aceptación queda en `aceptaciones_historial`, y «Tus datos» la entrega junto con los pagos.

**El día del cambio (bloque 9), en este orden, solo con «sube» o «publica» de CG:**
1. `npx wrangler d1 execute lifemusic-equipo --remote --file migraciones/2026-12-04-politica-v2.sql` y
   `npx wrangler d1 execute lifemusic-equipo --remote --file migraciones/2026-12-04-serie.sql`
2. Desplegar el Worker `lifemusic-equipo` (lleva el Cron Trigger de la serie).
3. Publicar la Sala nueva en `/equipo` (la vieja se borra).
4. `insert or replace into config (clave, valor) values ('politica_version','2'), ('acta_version','2'),
   ('politica_desde','AAAA-MM-DD')`.

El paso 4 va de último para que nadie acepte la versión 2 leyendo el texto de la 1 en la Sala vieja.
