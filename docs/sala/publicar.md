# «Publicar» desde la Sala: la clave de GitHub

Decisión 2 de la ficha (04-12). Hecho el 09-12, en local. Una sesión deja el release de GitHub en **borrador**. Tú lo
publicas desde la Sala, en «Versiones y descargas», tarjeta «Borradores en GitHub». La orden de publicar sale de ti y
no de algo que una sesión lea en una base.

Para eso el Worker necesita una clave de GitHub. La creas y la guardas tú: nunca pasa por el chat, el código, la base
ni la bitácora. Sin ella, la tarjeta dice «Falta la clave de GitHub» y no intenta nada.

## Crear la clave (una vez; unos 3 minutos)

1. En GitHub: tu foto → **Settings** → **Developer settings** → **Personal access tokens** → **Fine-grained tokens** →
   **Generate new token**.
2. **Token name:** `Sala · publicar releases`. **Expiration:** 90 días. Cuando venza, la Sala dice «GitHub no aceptó
   la clave» y se repite esto.
3. **Resource owner:** `cgus392-cmd`.
4. **Repository access:** *Only select repositories* → `Life-Music`. Solo ese.
5. **Permissions → Repository permissions → Contents:** *Read and write*. GitHub suma «Metadata: Read» solo. No
   marques nada más.
6. **Generate token** y cópialo. GitHub lo muestra una sola vez.

## Guardarla en el Worker

En una terminal, desde la carpeta `equipo/` del proyecto:

```powershell
npx wrangler secret put GITHUB_PUBLICAR
```

Pega la clave cuando la pida. Queda guardada en Cloudflare, cifrada, y el Worker la lee como `env.GITHUB_PUBLICAR`.

- Esto cambia el Worker en producción. Hazlo cuando subas el Worker con `publicar.js` (el día del cambio), o después.
  Antes no sirve de nada: el Worker de hoy no tiene la ruta.
- Si la clave se filtra: bórrala en GitHub (misma pantalla del paso 1, **Delete**) y crea otra.

## Cómo queda el ritual de publicar

1. La sesión arma la versión y crea el release **en borrador**, con sus APK. Para eso necesita tu «sube» o «publica»,
   como siempre:
   `gh release create v2.2.0 --draft --title "Life Music 2.2.0" --notes-file notas.md LifeMusic-2.2.0-arm64.apk LifeMusic-2.2.0-universal.apk`
2. Tú lo revisas en la Sala: nombre, tag, notas, archivos y su peso.
3. «Publicar en GitHub» → confirmas → el Worker lo vuelve a leer y, si sigue siendo borrador con el mismo tag, lo
   publica. Queda en la bitácora: «CG publicó v2.2.0 en GitHub».
4. «Todas las versiones» lo muestra enseguida.

Lo que la Sala no puede publicar sola (redes, el despliegue de la web, el Worker) sigue igual: la sesión te pregunta
por el chat antes de subirlo.

## Dónde está el código

- Servidor: `equipo/src/publicar.js` (`GET /borradores`, `POST /borradores/:id/publicar`, solo el dueño). Pruebas en
  `equipo/test/publicar.test.mjs`, con un GitHub falso: ninguna prueba sale a la red.
- Sala: `sala/src/vistas/produccion/Borradores.tsx`.
