# Life Music · Plan general por fases (08-12-2026)

Pedido de CG: reunir todo lo pendiente, desde lo más avanzado hasta las ideas de hace semanas, y ordenarlo por fases
y por categoría. Fuentes: las fichas en `docs/`, la Mesa de Ideas, la memoria de las sesiones y el código de hoy.

**Cómo leerlo:**
- **✔** hecho · **◐** a medias (hay código) · **○** sin empezar.
- **Decide CG** marca lo que necesita su respuesta antes de seguir.
- Nada de esto se programa sin su orden, y cada cosa sigue el ciclo de 4 fases (ideas → técnico → ejecución → pruebas).

---

## Fase 0 · Con fecha encima (esta semana)

| Qué | Estado | Lo que falta |
|---|---|---|
| **Cierre del Aguinaldo** (la final va del 9 a las 6 a. m. al 10) | ◐ | Revelar ganadores; pagar premios y saldos (6.000 por amigo, para quien juntó 5 o más); la imagen de las 10.000 luces solo si se llega; el comunicado. |
| **Borrado de los datos del concurso** | ○ | La política (`/privacidad#aguinaldo`) **no dice cuándo se borran** nombre y correo. Por la Ley 1581, al cumplir su fin se suprimen. **Decide CG:** la fecha (propuesta: 30 días después de pagar). Se anota en la política y se programa. |
| **Subir a GitHub lo que ya está en producción** | ◐ | 4 commits en `main` sin push (Sala nueva, tope de amigos, semifinal alargada). Necesita «sube». |
| **Cosas sueltas** | ○ | Borrar los 11 prerregistros viejos (con el sí de CG). Borrar `Descargas\extracto-tc-sin-clave.pdf`. |

---

## Fase 1 · A medio camino (hay código escrito)

### 1.1 Sala de control «Consola» — **lo primero, por orden de CG**

Ficha: `docs/sala/plataforma-ficha-tecnica.md`. Está en producción desde el 04-12, con la vieja de respaldo en
`/equipo/anterior/`. De 23 secciones, 9 ya funcionan; las otras 14 muestran «Pendiente» con un botón a la vieja.

| Bloque | Secciones | Estado |
|---|---|---|
| 0–4 | Esqueleto, Puerta, Resumen, Producción (Frentes, Ideas, Versiones), Comunidad (Aguinaldo, Reseñas) | ✔ |
| 2.2.0 | Avisos de la app, Fallas de la app, Personas en la app | ✔ en local, sin desplegar |
| **5 · Equipo** | Esperan tu luz verde, Personas, Pases y actas, Pagos de apoyo | ✔ en local el 08-12 (pase con QR; capturas en `docs/sala/capturas/2026-12-08-bloque-5`). Falta subirlo. |
| **6 · Datos y Sistema** | Solicitudes y política, Monitoreo, Conexiones, Bitácora con páginas | ✔ en local el 08-12 (servidor: `GET /bitacora`, `/legal`, `/conexiones` y bases y reloj en `/monitoreo`; 42 pruebas; capturas en `docs/sala/capturas/2026-12-08-bloque-6`). Falta subirlo. |
| **7 · Mi trabajo** | Lo que ve la persona del equipo: hoja de pruebas, incidencias (con sugerencias), su pago, su historial, sus datos | ✔ en local el 09-12 (servidor: `GET /solicitudes` con su plazo; la franja dice la verdad: la hoja se marca a cualquier hora, solo la pausa la bloquea; capturas en `docs/sala/capturas/2026-12-09-bloque-7`). El envío real de datos de pago lo prueba CG. Falta subirlo. |
| **8 · Repaso** | Teclado completo, revisión WCAG 2.2 AA, capturas en claro y oscuro, a 1440 y 390 | ✔ en local el 09-12 (la Sala se baja por partes; axe en 0 para dueño y supervisor; borde de campos a 3:1; toques de 44 px en el teléfono; 4 arreglos de teclado; informe en `docs/sala/repaso-2026-12-09.md`, capturas en `docs/sala/capturas/2026-12-09-bloque-8`). Falta un lector de pantalla de verdad (NVDA o TalkBack). Falta subirlo. |
| **9 · Cambio** | Repasar la Sala vieja sección por sección y borrar `/equipo/anterior/` | ✔ en local el 09-12 (rescatadas incidencias del equipo, incidencia suelta, notas para el equipo, revisión de la semana y conexiones del equipo; servidor: `GET /incidencias`, `/notas`, `/revision`, `/accesos`; el build va a `web/equipo` y la vieja ya no está; informe en `docs/sala/cambio-2026-12-09.md`, capturas en `docs/sala/capturas/2026-12-09-bloque-9`). Falta subirlo, en el orden del informe (sección 5). |
| Aparte | El botón «Publicar» de verdad (decisión 2 del 04-12): un release en borrador que la Sala publica con una clave de GitHub que CG guarda como secret | ✔ en local el 09-12 (`equipo/src/publicar.js`, tarjeta «Borradores en GitHub» en Versiones; 8 pruebas con un GitHub falso). Falta que CG cree la clave `GITHUB_PUBLICAR` (`docs/sala/publicar.md`) y subirlo. |

**Cálculo:** unas 10 a 12 tandas de 10 a 20 minutos. Es un estimado, no una medida.

### 1.2 Versión 2.2.0 (avisos, fallas, estadísticas y registro en línea)

Ficha: `docs/versiones/2.2.0/ficha-tecnica.md`.

| Bloque | Qué | Estado |
|---|---|---|
| 1 | Servidor: avisos, fallas, señal de vida, borrar mis datos, Cron | ✔ en local, 35 pruebas en verde |
| 2 | Sala: Avisos, Fallas, Personas en la app | ✔ en local |
| 3 | App: recibir avisos y textos remotos | ◐ escrito, **no compila todavía** (ver la fase de calidad) |
| 4 | App: pantalla de permiso con 3 interruptores, Ajustes → Privacidad, envío de fallas, señal de vida, «Borrar mis datos» | ○ |
| 5 | Textos legales: `/privacidad`, la landing, los pies de página, el README | ○ |
| 6 | Pruebas en el S25, el A04s y con probadores; ritual de publicación | ○ |

- **Decide CG:** las 7 preguntas de la ficha (§10) siguen sin respuesta.
- **Para desplegar:** CG crea la D1 `lifemusic-uso`, yo pongo el id y corren las migraciones. Solo con «sube».

### 1.3 Despliegue (su propia sesión, «Life Music · Despliegue»)

Bitácora: `docs/despliegue/bitacora.md`.
- ✔ Cuenta de la Android Developer Console pagada y verificada; `com.cglabs.lifemusic` **registrado** el 08-12.
- ○ Registrar `com.cglabs.lifemusic.car`: mismo script, avisando antes a la sesión del carro.
- ○ Copia de la llave en una USB de marca. La «General UDisk» resultó de capacidad falsa.
- ○ Fase B, Google Play: ver la fase 2.

### 1.4 Otros frentes con código

| Qué | Estado | Lo que falta |
|---|---|---|
| **App para carros 0.3.0** (su propia sesión) | ◐ fase 2 | Lo lleva esa sesión. |
| **Life Music TV por código** (1.3.1) | ◐ | La prueba en el Hisense, pendiente desde octubre. |
| **Gota** (salió en la 2.1.1) | ✔ | Solo el visto bueno de CG sobre si el bombo cae con la música. |

---

## Fase 2 · Aprobado con maqueta o ficha, sin código

| Categoría | Qué | De dónde viene | Nota |
|---|---|---|---|
| Despliegue | **Google Play (fase B)** | Decisión de CG, 08-12 | Una cuenta personal nueva necesita una **prueba cerrada con 12 probadores durante 14 días seguidos** antes de producción. Para tener algo en enero, esa prueba tiene que arrancar a más tardar a mediados de diciembre. **Decide CG:** cuándo. Lleva la variante «play» con las actualizaciones de la Play. |
| Bandas | **Lo pendiente desde la 2.0.2:** código de respaldo por persona, escáner en la app, cambiar el código, latido con el golpe de la canción | Ficha de Bandas, 28-10 | En el código no aparece ninguno de los cuatro. |
| Bandas | **Rachas y mascotas** | Requisitos del 28-10, en pausa | Lo primero son las mascotas hechas con Google Flow. Las metas siguen sin confirmar: 3/10/30/50/100/365 o 10/30/50/90/100. |
| Nova | **Voces naturales y «Pídele a Nova»** | Plan de la 2.1.1 | Hoy Nova habla con la voz del sistema. |
| Mixed Editor | **El set (tanda 6) y los fondos de cada estilo (tanda 8)** | Lámina 4 aprobada | La mesa ya salió en beta en la 2.1.0. |
| Mixed Editor | **Mover las sugerencias del algoritmo en la cola** | Pedido de CG, 12-11 | Darles manija; arrastrar una hacia arriba la mete en la cola. |
| Mashups | **M2 preparar canciones, M3 el motor (estirar y transponer), M4 el modo Mashup** | M1 cerrado el 12-11 | Solo música local. KARA de principal y Spleeter de respaldo. |
| Automix v2 | **C: por estructura y voces. D: perfiles por género** | Plan `automix-v2/plan.md` | El mapa de la canción (A) ya está. |
| Diseño | **Receptor hi-fi v2 e Inicio propio** | Maqueta v2, esperando a CG desde octubre | **Decide CG:** si sigue o se archiva. |

---

## Fase 3 · Ideas en la mesa (sin ficha)

| Categoría | Idea | Qué se sabe |
|---|---|---|
| Funciones | **Tu año en Life Music (el Recap)** | Resumen del año tipo historia, con la favorita sonando e imagen de 1080×1920 para Instagram, con datos del historial del teléfono. **Estaba pensada para diciembre.** De la app heredada quedaron solo los textos del «Recap» (`wrapped_*`); el código no está. No toca la política, porque todo sale del teléfono. |
| Funciones | **«De oído»: la letra sacada de la canción** | Separa la voz, la escucha y escribe la letra cuando ningún proveedor la tiene. La prueba técnica del 23-10 acertó entre el 41 y el 66 % de las palabras, en 2 a 5 minutos por canción en el S25. Sirve como borrador para corregir, no como letra lista. Iría en Estudio. *El karaoke palabra por palabra (alinear una letra que ya existe) ya salió en beta en la 2.0.* |
| Alta fidelidad | Calidad Premium rotulada «256 kbps» · salida bit-perfect por USB · normalización R128 · tu biblioteca FLAC (Navidrome, SMB, Internet Archive, Jamendo) · etiqueta con bits y kHz · documento educativo sobre Tidal y Qobuz | Mesa de Ideas, 09-11. Nada que saque música de Tidal, Qobuz o Deezer sin pagar. |
| Reproductor | Gota, puntos 2 a 4: la cola en carrusel y la rueda | Sin el sí de CG. |
| TV | Golpes reales para el tema Escenario | Idea del 22-10. |
| Mezcla | Armonía (Camelot), curva de energía del set, me gusta / no me gusta por mezcla, memoria de mezclas, la huella del dembow | Banco del 09-11. |
| Visual | La carátula que se funde como tinta | Banco del 09-11. |
| Datos | **Copia de seguridad automática semanal** dentro de la app | Propuesta tras la pérdida de datos del 09-11. **Decide CG** desde entonces. |
| Avisos | Avisos con imagen | Decisión 5 de la 2.2.0: primero solo texto. |
| Web | Search Console para lifemusic.app · AdSense (solo análisis: choca con el «no comercial» del fork) | — |
| Producto | Las dos ediciones (una normal y una «Estudio») | Guardada. |

**Para archivar** (ya no aplican): el panel de retos, los retitos diarios y los premios para el 2.º y el 3.º del reto de
septiembre. La Sala y el Aguinaldo los reemplazaron. El port a iOS y la web para iPhone siguen aplazados.

---

## Transversal · Calidad, estabilidad y betas

Va al lado de todo lo demás, no al final.

**Lo que hoy bloquea:**
1. La compilación de prueba (debug) falla en `MusicService.kt` con funciones que no encuentra (`toPersistQueue`, `toQueue`,
   `filterExplicit`, `filterVideoSongs`). No es por los cambios de la 2.2.0 ni por la caché. Sin esto no hay APK de
   prueba de los avisos.

**Fallas conocidas sin cerrar** (de `docs/versiones/2.1.0/pendientes.md` y las pruebas de noviembre):
- los botones del encabezado de las listas no caben («Reprod / ucir»);
- «Analizando» muestra el tempo de la mitad;
- el análisis de una canción que no está en caché se corta a los 45 s;
- `Tocadiscos.kt:167` pide la carátula `maxresdefault`, que a veces no existe (en Gota ya se arregló);
- letras: CG contó que «suceden varias cosas» y solo se arregló la primera.

**Salir de beta.** Hoy están en beta Bandas, el karaoke propio y la mesa del Mixed Editor.
- Propuesta: cada una sale de beta cuando pase la prueba en 3 teléfonos (S25, A04s y uno de gama media) y no tenga
  fallas abiertas en la Sala.
- Con la 2.2.0, la sección «Fallas» da los datos reales para decidirlo.

**Bandas más estable:**
- repetir la prueba con dos teléfonos;
- el reloj desfasado ya se corrige con la demora de la red, pero falta probarlo en el TV;
- el código de respaldo, para no perder la banda al cambiar de teléfono.

**Para el portafolio y el equipo:**
- correr todas las pruebas automáticas antes de cada publicación (la 2.1.1 salió sin correrlas);
- una revisión automática en GitHub (Actions) que compile y pruebe en cada push;
- dejar el README y las fichas listos para que un equipo nuevo pueda entrar.

**Cupos de Cloudflare:** lo del 06-12 (el concurso cayó por agotar las lecturas de D1). Revisar cada consulta nueva de la
2.2.0 contra el cupo, como ya dice su ficha.

---

## Calendario propuesto (para que CG lo ajuste)

| Semana | Qué |
|---|---|
| 8 al 13 de dic | Sala, bloques 5 a 7. Cierre del Aguinaldo el 10. Arreglar la compilación de prueba. |
| 14 al 20 de dic | Sala, bloques 8 y 9 (se borra la vieja). Registrar el paquete del carro. Arrancar la prueba cerrada de la Play, si CG lo decide. **Corrección del 13-12 por la noche: Claudia y la Biblioteca (Spotify, botón más, píldoras e interruptor de las fotos) son de hoy, ahora, no de mañana.** |
| 21 al 27 de dic | **Una 2.1.3 antes de Navidad**, si CG quiere: el canal de avisos más «Tu año en Life Music». Ninguno de los dos toca la política de datos. |
| Enero | La 2.2.0 (fallas, estadísticas y registro, con su política nueva). La Play en producción si la prueba cerrada pasa. Sacar de beta lo que tenga datos. Después, la fase 2 en el orden que elija CG. |

## Lo que tiene que decidir CG

1. **¿Una 2.1.3 en diciembre con los avisos y «Tu año en Life Music»?** *Recomendación: sí. El Recap solo tiene sentido
   este mes, y ninguna de las dos funciones cambia la política. El diseño del Recap lo haría «Diseño y marca».*
2. **Cuándo se borran los datos del Aguinaldo.** *Recomendación: 30 días después de pagar, anotado en la política.*
3. **Cuándo arranca la prueba cerrada de la Play** (12 probadores, 14 días).
4. **Las 7 decisiones de la 2.2.0** (ficha §10).
5. **La copia de seguridad semanal**, propuesta el 09-11.
