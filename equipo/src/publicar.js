// «Publicar» de verdad (decisión 2 de la ficha de la Sala, 04-12; hecho el 09-12). Una sesión de trabajo deja el
// release de GitHub en BORRADOR (draft); CG lo publica con un botón de «Versiones y descargas». La orden de publicar
// llega así de CG, no de algo que una sesión lea en una base.
//
// La clave es el secreto GITHUB_PUBLICAR del Worker. La crea CG: un token «fine-grained» de GitHub con acceso solo al
// repositorio Life-Music y el permiso «Contents: Read and write» (los releases cuelgan de ahí). La guarda él mismo con
// `npx wrangler secret put GITHUB_PUBLICAR` desde equipo/. Nunca pasa por el chat, el código, la base ni el registro.
// Sin la clave, la Sala lo dice y no intenta nada.

export const REPO = "cgus392-cmd/Life-Music";
const API = `https://api.github.com/repos/${REPO}/releases`;
const ID_RELEASE = /^\d{1,12}$/;
// Cualquier tag de GitHub razonable: v2.2.0, v2.2.0-prueba.1 y también carro-v0.3.0-prueba.1 (el carro comparte repo).
const TAG = /^[0-9A-Za-z][0-9A-Za-z._-]{0,59}$/;

/** Un error que la Sala sabe decir en palabras (datos/mensajes.ts). */
export class FallaGitHub extends Error {
  constructor(codigo, estado) {
    super(codigo);
    this.codigo = codigo;
    this.estado = estado;
  }
}

const cabeceras = (clave) => ({
  authorization: `Bearer ${clave}`,
  accept: "application/vnd.github+json",
  "x-github-api-version": "2022-11-28",
  "user-agent": "lifemusic-equipo",
});

// `llamar` es fetch; las pruebas pasan uno falso. Se envuelve para no llamarlo suelto (algunos motores lo rechazan).
async function pedir(llamar, url, clave, opciones = {}) {
  let r;
  try {
    r = await llamar(url, { ...opciones, headers: { ...cabeceras(clave), ...(opciones.headers || {}) }, signal: AbortSignal.timeout(8000) });
  } catch {
    throw new FallaGitHub("github-no-responde", 502);
  }
  if (r.status === 401 || r.status === 403) throw new FallaGitHub("clave-github", 502);
  if (r.status === 404) throw new FallaGitHub("no-existe", 404);
  if (!r.ok) throw new FallaGitHub("github-no-responde", 502);
  return r.json();
}

/** Lo que la Sala muestra de un borrador: sin URLs de subida ni datos de la cuenta. */
export const borradorDe = (r) => ({
  id: String(r.id),
  tag: r.tag_name,
  nombre: r.name || null,
  prueba: !!r.prerelease,
  creado: Date.parse(r.created_at) || null,
  notas: (r.body || "").slice(0, 600),
  archivos: (r.assets || []).map((a) => ({ nombre: a.name, peso: a.size || 0 })),
});

/** Los releases en borrador del repositorio (los publicados no se listan aquí: esos ya salen en las versiones). */
export async function listarBorradores(clave, llamar = (...a) => fetch(...a)) {
  const lista = await pedir(llamar, `${API}?per_page=30`, clave);
  return (Array.isArray(lista) ? lista : []).filter((r) => r.draft).map(borradorDe);
}

/**
 * Publica un borrador. Lo vuelve a leer antes: si ya no es borrador, o el tag no es el que CG vio en la pantalla
 * (alguien lo cambió en GitHub entre tanto), no publica nada.
 */
export async function publicarBorrador(clave, id, tag, llamar = (...a) => fetch(...a)) {
  if (!ID_RELEASE.test(String(id)) || typeof tag !== "string" || !TAG.test(tag)) throw new FallaGitHub("campos", 400);
  const r = await pedir(llamar, `${API}/${id}`, clave);
  if (!r.draft) throw new FallaGitHub("ya-publicada", 409);
  if (r.tag_name !== tag) throw new FallaGitHub("cambio-en-github", 409);
  const hecho = await pedir(llamar, `${API}/${id}`, clave, {
    method: "PATCH",
    headers: { "content-type": "application/json" },
    body: JSON.stringify({ draft: false }),
  });
  return { tag: hecho.tag_name, url: hecho.html_url, prueba: !!hecho.prerelease };
}

/** GET /borradores y POST /borradores/:id/publicar. Solo el dueño: se llama dentro de su bloque en index.js. */
export async function rutasDePublicar(ctx, { yo, m, r0, r1, r2, H }) {
  if (r0 !== "borradores") return null;
  const { respuesta, error, leerCuerpo, anotar } = H;
  const clave = ctx.env.GITHUB_PUBLICAR;
  const responderFalla = (e) => {
    if (e instanceof FallaGitHub) return error(ctx, e.codigo, e.estado);
    throw e;
  };

  if (m === "GET" && !r1) {
    if (!clave) return respuesta(ctx, { ok: true, conectado: false, borradores: [] });
    try {
      return respuesta(ctx, { ok: true, conectado: true, borradores: await listarBorradores(clave) });
    } catch (e) {
      return responderFalla(e);
    }
  }
  if (m === "POST" && ID_RELEASE.test(r1 || "") && r2 === "publicar") {
    if (!clave) return error(ctx, "sin-clave", 409);
    const c = await leerCuerpo(ctx);
    let hecho;
    try {
      hecho = await publicarBorrador(clave, r1, c && c.tag);
    } catch (e) {
      return responderFalla(e);
    }
    await anotar(ctx, yo.id, "publicar", `CG publicó ${hecho.tag} en GitHub${hecho.prueba ? " (de prueba)" : ""}.`);
    // Que «Todas las versiones» la muestre ya, sin esperar los 10 minutos de la lectura guardada de GitHub.
    if (typeof caches !== "undefined") await caches.default.delete(new Request("https://lifemusic.app/equipo/api/_cache/medidores")).catch(() => {});
    return respuesta(ctx, { ok: true, ...hecho });
  }
  return null;
}
