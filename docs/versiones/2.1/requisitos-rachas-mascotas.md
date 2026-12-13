# Bandas 2.1 · Rachas, mascotas y estadísticas — requisitos

> **Estado:** fase 1, ideas (ingeniería de requisitos). Borrador del 28-10-2026.
> Nada de esto se programa todavía. Se arma poco a poco: requisitos → mascotas con Google Flow → bocetos →
> planteamiento técnico → código por tandas.

## 1. La idea en una frase

Tu banda mantiene viva una racha escuchando música cada día. Cada quien tiene una mascota que lo representa y que
crece con las rachas. Las metas desbloquean etapas e insignias, y cada semana llega un resumen de cómo sonó la banda.

## 2. Lo que CG ya decidió

| Tema | Decisión |
|---|---|
| Versión | Todo junto en la **2.1.0**, armado poco a poco |
| Regla de la racha | La **configura cada banda** (cuántos tienen que escuchar ese día) |
| Identidad | **Código único por persona**, sin cuentas, sin Google y sin correo |
| Mascotas | Se generan con **Google Flow** y se animan después en la app; Diseño **no** las dibuja con código |
| Inspiración | La mascota de **Muse (Meta AI)**: tomamos la idea, no la copiamos (ver §6) |
| Cola de En vivo | **Todos ponen canciones**; el anfitrión puede apagarlo |

## 3. Requisitos

### 3.1 Tu mascota, la que te representa

- **R1.** Cada persona elige cómo se ve en Bandas: **su mascota o su foto**. Se puede cambiar cuando quiera.
- **R2.** La mascota sale donde hoy sale tu cabeza de color: en el acorde de la banda, en En vivo, junto a las
  canciones que pusiste y en tus reacciones.
- **R3.** La mascota se **personaliza**: forma base, color de la paleta Pulso, un accesorio y su nombre propio, que
  le pones tú.
- **R4.** La mascota **crece** con las metas de racha: cada meta trae una etapa nueva (más detalle, un accesorio,
  una animación nueva).
- **R5.** **Nunca se compra.** Nada de la mascota se paga ni se consigue con dinero.
- **R6.** Si la racha se rompe, la mascota **se duerme**: no se muere y no pierde nada de lo ganado.

### 3.2 La racha de la banda

- **R7.** Un día cuenta si escuchan **N personas** de la banda. N lo elige quien creó la banda: «basta con 2»
  (propuesto de fábrica), «la mitad» o «todos».
- **R8.** «Escuchar» es al menos **una canción completa** o **10 minutos** en el día (por definir).
- **R9.** El día es el de cada teléfono (su hora local), y una persona cuenta una sola vez por día.
- **R10.** Hay **un día de gracia por semana**, para que un día malo no rompa todo.
- **R11.** Dentro de la banda se ve el número de la racha, lo que falta hoy y quién ya escuchó.
- **R12.** **Privacidad:** el servidor solo recibe «hoy sí escuché» por banda. Nunca qué canciones ni cuánto rato.

### 3.3 Metas e insignias

- **R13.** Cada meta da una **insignia** y una **etapa** de la mascota. Las insignias se quedan para siempre, aunque
  la racha se rompa.
- **R14.** Al cumplir una meta hay un **momento de desbloqueo** que se siente especial (lujo, no confeti genérico).
- **R15.** La vitrina de insignias está en tu perfil de Bandas.

### 3.4 Estadísticas semanales

- **R16.** Cada semana, un **resumen de la banda**: los días de racha, la canción que más sonó En vivo, quién puso
  más canciones y la reacción más usada.
- **R17.** Y un **resumen tuyo**, que solo ves tú: minutos escuchados, artista de la semana y tus días de racha.
  Se calcula **en tu teléfono** y no sale de él.
- **R18.** Lo de la banda solo puede salir de lo que pasó **En vivo**. Hoy las salas En vivo no guardan nada, así
  que hay que decidir si se guarda un resumen mínimo (ver §7).

### 3.5 Todos ponen canciones (En vivo)

- **R19.** Cualquiera de la banda propone una canción y entra a la cola compartida, marcada con su mascota o su
  color.
- **R20.** El anfitrión puede apagarlo; saltar y reordenar sigue siendo del anfitrión.

### 3.6 Tu código único

- **R21.** Cada persona tiene un código único que guarda su racha, su mascota y sus insignias.
- **R22.** Con ese código lo recuperas todo en otro teléfono. Sin cuentas ni correo.
- **R23.** El código se puede mostrar, copiar y guardar; perderlo es perderlo todo, así que la app lo recuerda con
  cariño, sin asustar.

## 4. ¿Cómo les llamamos?

Propuestas para el nombre de las mascotas en la app:

| Nombre | Por qué |
|---|---|
| **Coristas** ← favorito | Hacen el coro de tu banda; encaja con «la banda es un acorde» |
| **Latidos** | Viene del pulso; suena elegante, va bien con lo «luxury» |
| **Pulsitos** | Tierno y nuestro; quizá demasiado infantil para lo luxury |
| **Ecos** | Un guiño a Echo Music, de donde nace Life Music |
| **Notas** | Simple y musical, pero se confunde con la nota del logo |

Cada mascota, además, lleva el nombre propio que le pone su dueño.

## 5. Metas (por confirmar)

| CG dijo | Propuesta |
|---|---|
| 10, 30, 50, 90, 100 | **3** (nace la mascota, como en TikTok), 10, 30, 50, 100, **365** (la leyenda) |

El 90 y el 100 quedan muy pegados; el 365 da una meta de un año.

## 6. Inspiración: Muse de Meta AI

La mascota de Muse se llama **Jolly**: crema y peluda, con ojitos negros y sonrisa, al estilo de los muñecos
coleccionables, y se puede personalizar (hasta un mango o una tostada con gafas).

**Lo que tomamos:**
- el material suave, de juguete de colección;
- la cara mínima;
- la personalización;
- que se sienta un personaje y no un ícono.

**Lo que NO tomamos:**
- su forma, su combinación crema con ojitos y sonrisa, y su nombre;
- lo demasiado infantil. A Muse lo criticaron por parecer hecho para niños, y nosotros queremos **luxury**: un juguete
  de diseñador, no un peluche de feria.

**Lo nuestro:**
- la paleta Pulso (coral, carbón y hueso);
- la cabeza ovalada e inclinada de la nota del logo como punto de partida de la forma.
- Debe ser **distinta de Nova**: Nova es la DJ (la esfera con «la mirada»), y las mascotas son de la gente.

## 7. Preguntas abiertas

1. **Metas:** ¿las de CG o la propuesta (§5)?
2. **¿Una mascota por persona, o también una de la banda?** La racha es de la banda, pero la mascota es tuya.
   ¿La racha hace crecer la de todos los miembros, o además hay una mascota de la banda?
3. **¿Qué pasa si alguien sale de la banda?** ¿Se lleva sus insignias de esa banda?
4. **Estadísticas de la banda:** ¿se guarda un resumen mínimo de En vivo en el servidor, o solo se arma con lo que
   cada teléfono comparte?
5. **¿Qué cuenta como «escuchar»?** ¿Una canción completa o 10 minutos?
6. **Nombre:** ¿Coristas, Latidos u otro?

## 8. Siguiente paso

Boceto con Diseño y marca (cómo se vería) y **prompts para Google Flow** para que CG genere las primeras ideas de
mascotas. Nada de código.

## 9. Decidido el 29-10: metas e insignias

Las metas quedan en **3, 10, 30, 50, 100 y 365 días**. Las insignias son objetos de colección reales, generados en
Google Flow, y suben de valor con la meta: felpa → esmalte → cerámica → plata → oro.

| Meta | Insignia | Objeto | Material |
|---|---|---|---|
| 3 | Primer latido | Botón con la cabeza de la nota | Felpa coral |
| 10 | Primera voz | Pin de la nota | Esmalte coral y hueso |
| 30 | Afinados | Casete en miniatura | Cerámica hueso |
| 50 | De gira | Vinilo en miniatura | Plata |
| 100 | Disco de oro | Vinilo en miniatura | Oro |
| 365 | Leyenda | Cabeza de la nota en pedestal con aro | Oro y carbón |

- Las bloqueadas las dibuja la app en gris o en silueta; no se generan aparte.
- Las imágenes finales van en `Brand/bandas-2.1/insignias/` y las mascotas en `Brand/bandas-2.1/coristas/`.
- Mascotas: tres especies a elegir, **Nota**, **Felpa** y **Acorde**; la de túnica queda fuera.

## 10. Sistema de marca de las piezas doradas (aprobado por CG el 29-10)

- Insignias listas para la app en `Brand/bandas-2.1/insignias/sistema/`:
  - ganadas en 1024, 512, 256 y 128;
  - sin sombra;
  - sombra aparte, para animar el objeto con la sombra quieta;
  - bloqueadas en gris y en silueta.
- Métrica: la pieza ocupa el 74 % del lado, con el centro de peso al 48 % del alto. Se usa 256 en el perfil y 128 en
  la vitrina. Por debajo de 64 px, la app muestra solo el número de la meta.
- Logo dorado en `Brand/logo/2026-10-29-edicion-dorada/recortes/`; el manual está en
  `Brand/manual/2026-10-29-piezas-doradas/`. Es **solo para logros y anuncios grandes**; ícono, notificaciones,
  widget, web y todo lo de menos de 96 px siguen con el logo plano.
- Pendiente: las insignias 03, 10 y 30 en 2K desde Flow, porque a 1024 se ven blandas.
