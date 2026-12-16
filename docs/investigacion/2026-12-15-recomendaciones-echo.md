# Recomendaciones del Inicio: Echo Music hoy contra Life Music (15-12-2026)

> Solo análisis. No se tocó código de la app.
> Método: `git fetch upstream` (Echo al `f6cc3941`, 15-12) y lectura línea por línea de los archivos de ambos lados.
> Marcas: **[confirmado]** = lo vi en el código; **[probable]** = lo deduzco del código, sin verlo en el teléfono;
> **[sin verificar]** = no lo revisé.

## Lo que pidió CG

En las capturas del 15-12 (01:13), el Inicio de Echo trae un carrusel grande y variado arriba; el nuestro trae dos
tarjetas. El Speed dial repite siempre las mismas canciones y el botón aleatorio sale de ese mismo cuadro. CG pidió
hacer ingeniería inversa de cómo Echo arma hoy las recomendaciones, el carrusel y las radios, y compararlo.

## Resumen

| Parte | Echo hoy | Life Music | Diferencia |
|---|---|---|---|
| Carrusel de arriba | 20 canciones de 3 fuentes mezcladas | Las «quick picks» del historial | **Grande** |
| Lista base («quick picks») | Semillas al azar en cada carga | Siempre las 10 más escuchadas | **Grande**: es la causa de la repetición |
| Speed dial | Mismo código que el nuestro | — | Ninguna en el código; mejora en Echo solo porque su lista base varía |
| Botón aleatorio | Mismo código que el nuestro | — | Igual que el Speed dial |
| Radio (cola infinita) | No repite canciones entre páginas | Puede repetir | Media |
| Orden del Inicio | Como YouTube Music | Orden propio | Media |
| Fuente Spotify para «Parecido a» | Sí, opcional | No | Para después |

## 1. El carrusel de arriba

**Echo [confirmado]:** se llama *hero carousel* (`heroSongs`).
- Código: `HomeViewModel.kt:168-191`, `utils/HeroCarouselSongs.kt`, `HomeScreen.kt:1015-1046`.
- Commits: `73f3bc74` (20-11, «a simpler Home, ordered like YouTube Music»), `cc28951c` (21-11, prendido de fábrica)
  y `d1a92b75` (26-11, arriba de todo).
- **Junta 3 fuentes y las intercala una a una** (`selectHeroCarouselSongs`):
  1. lo que sonó hace poco (`recentlyPlayedSongs`, 50);
  2. tu biblioteca, es decir los me gusta, lo guardado y lo que está en tus listas (`carouselLibrarySongs`), más las
     canciones de las listas de tu cuenta de YouTube; se baraja con una semilla que cambia al refrescar
     (`carouselShuffleSeed`, `refresh()`:1035-1037);
  3. recomendaciones nuevas:
     - una **radio de 3 canciones semilla** (`loadCarouselRadioSongs`:992-1033: `YouTube.next` + `related` de cada
       una);
     - «Parecido a»;
     - Descubre hoy;
     - las canciones de las secciones del Inicio de YouTube Music.
- Saca lo oculto, lo que no te gusta, los artistas bloqueados, lo explícito y los videos, si así está en Ajustes.
- **No repite carátula:** dos canciones del mismo álbum no salen seguidas.
- Arma 20 tarjetas. Se ve **una sola tarjeta grande** (todo el ancho menos 32 dp, 360 dp de alto) que **avanza sola
  cada 5 s**.

**Life Music [confirmado]:** el carrusel de arriba son las *quick picks*.
- Código: `HomeScreen.kt:1244-1262`.
- Tarjetas de `maxItemWidth = 250.dp` y 290 dp de alto: en un teléfono caben **dos a la vez**, que son las dos de la
  captura.
- No avanza solo.
- Solo usa el historial del teléfono (punto 2).
- **[sin verificar]** cuántas tarjetas hay en total en el teléfono de CG. En el código pueden ser hasta 20.

## 2. La lista base («quick picks»): por qué se repite todo

Las dos apps sacan la lista de `DatabaseDao.quickPicks()`: canciones «relacionadas» con unas canciones semilla. Las
relacionadas se guardan cada vez que suena algo (`MusicService.kt:2073-2089`, igual en las dos).

**Life Music [confirmado]** (`core/.../DatabaseDao.kt:266-296`):
- Las semillas son:
  - las últimas 5 que sonaron;
  - las 5 más escuchadas de la semana;
  - **las 10 más escuchadas de siempre** (`ORDER BY totalPlayTime DESC LIMIT 10`).
- Ordena por cuántas veces se repite cada relacionada (`ORDER BY referredCount DESC`) y corta en 100.
- Resultado: **casi siempre las mismas semillas y el mismo orden.** El `shuffled().take(20)` de
  `HomeViewModel.kt:332-336` baraja dentro de un grupo que casi no cambia.

**Echo [confirmado]** (`DatabaseDao.kt:270-303`):
- Cambió las 10 de siempre por **10 canciones al azar de tu historial**, con una semilla nueva en cada carga
  (`randomSeed`).
- Ordena también al azar.
- Saca las que marcaste como «no mostrar» (`hideFromQuickPicks = 0`).
- Si queda vacía, usa las más recientes (`HomeViewModel.kt:458-463`).

**[probable] Esta es la causa principal de que el Speed dial y el aleatorio repitan.** Se alimentan de esta lista
(punto 3).

## 3. Speed dial y botón aleatorio

**[confirmado] El código de Echo es el mismo que el nuestro, línea por línea.**
- Speed dial: Echo `HomeViewModel.kt:214-276`, nuestro `:115-172`. Junta lo fijado, luego «Sigue escuchando» (tus más
  escuchadas) y luego las quick picks, hasta llenar 27.
- Aleatorio: Echo `:278-349`, nuestro `:174-236`. El 80 % de las veces elige entre quick picks y «Sigue escuchando», o
  sea, **del mismo cuadro del Speed dial**. Esto pasa igual en Echo.

En Echo se siente menos repetido solo porque su lista base (punto 2) cambia en cada carga. **Un aleatorio que de
verdad descubra** (que saque también de la radio del carrusel y de las recomendaciones nuevas) no existe en Echo.
Sería nuestro.

## 4. La radio (cola que sigue sola)

`playback/.../queues/YouTubeQueue.kt`

**Echo [confirmado]:**
- `RadioQueuePageFilter` **no deja pasar una canción que ya salió en esa radio**, aunque YouTube la vuelva a mandar
  en la página siguiente.
- Si YouTube devuelve la misma página dos veces, para; antes eso podía girar en círculo.
- Si una página llega vacía, pide la siguiente (hasta 5).
- Si una radio empieza desde un episodio de pódcast, no le mezcla música.
- `sourceKey`.

**Life Music [confirmado]:**
- Pide la página y la pone tal cual (`nextPage`:51-72).
- **Puede repetir canciones dentro de la misma radio** y no se protege de la página repetida.

## 5. El orden del Inicio

**Echo [confirmado]** (`HomeScreen.kt:732-793`):
- El orden es este:
  1. el carrusel;
  2. **las primeras secciones de YouTube Music**, como en su app;
  3. las tuyas (Hecho para ti, tus listas, Comunidad, Favoritos olvidados, «Parecido a», Géneros);
  4. el resto de YouTube, que sigue cargando al bajar.
- Quita «Volver a escuchar» de YouTube (`2f289c67`): casi siempre traía pódcasts y quedaba con una o dos canciones.
- Quita las estaciones en vivo (`dadb6325`).
- Con una píldora elegida (Relax, Energía…), muestra solo esa página.

**Life Music:** orden propio (`HomeScreen.kt:845-900`), con las quick picks primero y el Speed dial después.

## 6. Lo que Echo tiene y queda para después

- **Spotify como fuente de «Parecido a»** (`RecommendationSourceKey`, `LoadSpotifyRecommendationsUseCase`). Nosotros
  ya conectamos Spotify en la 2.3.0.
- **«Crear desde tu gusto»** (`generate/LocalTasteEngine.kt`, `RecommendationEngine.kt`, 334 líneas). Ya está anotado
  para la 2.4.
- `RecommendationExclusionDao` y la columna `hideFromQuickPicks`, que aquí no existe. Nuestro «Esto no va conmigo»
  hace lo mismo para el Automix, y se puede **fusionar** para que también saque cosas del Inicio.

## Propuesta por bloques (espera el sí de CG)

1. **El carrusel de arriba como el de Echo.** Port línea por línea de `selectHeroCarouselSongs` y
   `loadCarouselRadioSongs`: 20 canciones de las 3 fuentes, una tarjeta grande que avanza sola, sin carátulas
   repetidas, y una mezcla nueva al deslizar para refrescar. La interfaz va en Material You.
2. **Lista base con semilla al azar.** Es la consulta de Echo. Con ella, el Speed dial y el aleatorio dejan de
   repetir. Además, que **el aleatorio saque también de lo nuevo** (la radio del carrusel y las recomendaciones), no
   solo del Speed dial; esto sería nuestro.
3. **Radio sin repetidas** (`RadioQueuePageFilter` y la protección de páginas).
4. **El orden del Inicio como YouTube Music**, sin «Volver a escuchar» ni estaciones en vivo. Además, «Esto no va
   conmigo» también saca cosas del Inicio.

Cada bloque con sus pruebas, compilado y probado en el S25 antes de pasar al siguiente.
