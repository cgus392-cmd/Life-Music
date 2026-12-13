# GEMINI.md

> **ADVERTENCIA. Un release sin deploy a Cloudflare Pages está incompleto. No está publicado.**
>
> Cada release **debe** desplegar la web a Cloudflare Pages **en el mismo paso** en que se sube la etiqueta a GitHub.
> El dominio oficial, el único que se escribe y el único que se comprueba, es **https://lifemusic.app**.
> El deploy no es opcional ni se deja para después. Si falta, el release no cuenta.

Lee después el archivo completo: ../GEMINI.md (C:\Users\camil\Documents\CG LABS Projects\Life Music\GEMINI.md).
Ahí está todo: quién es CG, las reglas que no se rompen, cómo compilar y probar, el ritual de publicación y por dónde seguir.

## Regla permanente: un release sale en los tres sitios (13-12)

1. **Commit y push a GitHub** (`main` y la etiqueta `v<versión>`).
2. **Deploy a Cloudflare Pages**, obligatorio e ineludible, junto con esa etiqueta:
   `npx wrangler pages deploy web --project-name lifemusic --branch main --commit-dirty=true` desde `Echo-Music/`.
   Comprobar que `https://lifemusic.app/novedades/<versión>.json` responde JSON y que la imagen `.webp` responde en **https://lifemusic.app**.
3. **El release de GitHub** con las notas y las dos APK (`lifemusic-arm64.apk` y `lifemusic.apk`).

Sin el paso 2 el release está incompleto. No se publica solo el repositorio.
