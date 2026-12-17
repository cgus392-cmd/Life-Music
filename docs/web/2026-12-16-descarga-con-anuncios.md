# Página de descarga con anuncios (16-12-2026)

**Decisión de CG:** la app sigue sin anuncios y las actualizaciones siguen dentro de la app. La primera descarga pasa por una
página con anuncios de una red, para ayudar con los costos. También lleva un botón para invitar un café (Ko-fi).

**Estado:** publicada el 16-12-2026 en `descarga.lifemusic.app`, con el banner y el café. Los textos también.

## Cómo lo hace Echo Music (revisado el 16-12)
- Espera de 30 segundos antes de soltar el botón y varios códigos de anuncios en todas sus páginas.
- Lo avisa en su README y con un letrero en la página («para cubrir los costos»).
- Su política de privacidad y sus términos (25-09-2025) **no mencionan los anuncios**. Nosotros sí lo decimos.

## Cómo quedó la nuestra
- Dirección propia, `descarga.lifemusic.app`, para que el código de la red no comparta origen con la Sala (`lifemusic.app/equipo`).
- **Un solo espacio:** el Banner 300×250 de Adsterra, con la palabra «Anuncio». Sin espera y sin ventanas que se abran solas.
- El código va directo en la página (los términos de Adsterra no permiten iframe) y **solo se carga si la persona acepta** el aviso
  de cookies. «No, gracias» está a un toque, y se puede cambiar en «Cookies y anuncio», en el pie.
- Si no llega ningún anuncio en 8 segundos, el espacio se quita. La descarga funciona igual sin anuncio o con bloqueador.
- `no-transform` en la portada evita que Cloudflare meta su analítica.
- Se prende en `descarga/ajustes.js`. Mientras esté apagado, la página no dice que tiene anuncios ni pregunta por cookies.

## Sin verificar
- El QR con la cámara de un teléfono.
- Si Adsterra puede bloquear apuestas y citas en el nativo: hay que preguntarles.
- HilltopAds: su panel no ofrece PayPal. CG le pregunta a la gestora.

## Pasos
1. CG: crea su página en Ko-fi, conecta PayPal y pasa el enlace.
2. Hecho el 16-12 con el «publica» de CG: Worker `lifemusic-descarga` (no Pages) en `descarga.lifemusic.app`, sin anuncios. Se publica con
   `npx wrangler deploy --config descarga.wrangler.jsonc`.
3. CG: cuentas de **Adsterra** («Publisher», «Boost CPM» apagado, Native Banner) y **HilltopAds** («Editor», formato Banner
   300×250, no «MultiTag Banner», que suma ventanas emergentes). En las dos agrega `https://descarga.lifemusic.app`. CG pidió
   varias redes: cada espacio lleva la suya. Monetag quedó fuera: no ofrece un banner quieto, solo ventanas, avisos y viñetas.
4. Hecho: banner puesto y probado en una copia local (claro, oscuro y teléfono). El nativo queda por fuera por decisión de CG.
5. Hecho con el «publica» de CG: los botones de `lifemusic.app` llevan a la página nueva. `/apk` se queda directo.
6. Hecho con el sí de CG: `anuncios` prendido en `ajustes.js`, y la privacidad y el README al día.

## Textos aprobados por CG (16-12)

**Privacidad (`web/privacidad` y `PRIVACY_POLICY.md`), sección nueva `#descarga`, «La página de descarga y el café»:**

> La app no tiene anuncios. La página descarga.lifemusic.app puede mostrar uno, para ayudar con los costos del proyecto. Lo pone
> Adsterra, una red externa, y solo se carga si tocas «Aceptar» en el aviso de cookies.
>
> Si lo aceptas, Adsterra y sus anunciantes pueden ver tu dirección IP, tu país y tu tipo de teléfono o navegador, y pueden usar
> cookies. Ellos eligen el anuncio, no CG LABS. No les entregamos nada de la app: ni tu nombre, ni tu cuenta, ni tu música. Puedes
> cambiar tu respuesta en «Cookies y anuncio», al final de esa página. Enlace: https://adsterra.com/privacy-policy/
>
> El botón «Invitar un café» abre Ko-fi, un servicio aparte. Es voluntario y no cambia nada en la app. CG LABS ve lo que Ko-fi y
> PayPal muestran de cada aporte, como el nombre, el correo y el mensaje.

En «Esta página», «La única cookie del dominio es» pasa a «La única cookie que pone CG LABS es». Fecha de revisión: 16-12-2026.

**README:** «no se vende, no lleva publicidad y no acepta donaciones» pasa a «no se vende y la app no lleva publicidad. La página de
descarga puede mostrar un anuncio y hay un botón para invitar un café: ayudan con los costos». En inglés, «No ads, no telemetry»
pasa a «No ads in the app» (desde la 2.2.0 la app puede enviar fallas y uso, y se apaga en Ajustes).

## Prueba con los códigos reales (16-12, en una copia local)
- Adsterra aprobó el sitio: Native Banner 32907118 (clave `16fc36a1178f130147f718f5b0ad05b9`) y Banner 300×250 32907119
  (clave `c10f35654645299fb418b9b206fa46bb`). Los dos cargan desde `bellnewyork.org`.
- **El marco aislado no sirve con Adsterra.** Sus términos (4.7) prohíben el código dentro de un iframe sin permiso escrito, y
  además salió en blanco: sin cookies, el nativo se cae. El código tiene que ir directo en la página.
- Directo sí cargan los dos. El banner trajo AliExpress. El nativo trajo ruleta («Roulette hack»), citas y fútbol «gratis», con
  los anuncios de adultos apagados.
- Términos 4.9: piden política de privacidad y, si se usan cookies, un aviso de cookies a cada visitante.
- La sesión de la Sala sigue a salvo: otra dirección, y su cookie es `__Host-`, HttpOnly y SameSite=Strict.
