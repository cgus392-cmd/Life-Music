// Pruebas de «Publicar» (borradores de release de GitHub): `node --test equipo/test/publicar.test.mjs`.
// GitHub es falso: nada sale a la red y no hace falta ninguna clave real.
import { test } from "node:test";
import assert from "node:assert/strict";
import { FallaGitHub, borradorDe, listarBorradores, publicarBorrador, rutasDePublicar } from "../src/publicar.js";

const CLAVE = "clave-de-prueba";
const RELEASE = {
  id: 123456,
  tag_name: "v2.2.0",
  name: "Life Music 2.2.0",
  draft: true,
  prerelease: false,
  created_at: "2026-12-09T15:00:00Z",
  body: "Notas",
  html_url: "https://github.com/cgus392-cmd/Life-Music/releases/tag/v2.2.0",
  upload_url: "https://uploads.github.com/no-debe-salir",
  author: { login: "no-debe-salir" },
  assets: [{ name: "LifeMusic-2.2.0-arm64.apk", size: 31_000_000, browser_download_url: "x" }],
};

/** Un GitHub falso: guarda cada llamada y responde según la tabla. */
function githubFalso(respuestas) {
  const llamadas = [];
  const llamar = async (url, op = {}) => {
    llamadas.push({ url, metodo: op.method || "GET", cuerpo: op.body ? JSON.parse(op.body) : null, auth: op.headers?.authorization });
    const r = respuestas[`${op.method || "GET"} ${url}`];
    if (r instanceof Error) throw r;
    const [estado, cuerpo] = r ?? [404, {}];
    return { status: estado, ok: estado >= 200 && estado < 300, json: async () => cuerpo };
  };
  return { llamar, llamadas };
}
const API = "https://api.github.com/repos/cgus392-cmd/Life-Music/releases";

test("el borrador no saca la URL de subida ni la cuenta", () => {
  const b = borradorDe(RELEASE);
  assert.deepEqual(Object.keys(b).sort(), ["archivos", "creado", "id", "nombre", "notas", "prueba", "tag"]);
  assert.equal(b.id, "123456");
  assert.deepEqual(b.archivos, [{ nombre: "LifeMusic-2.2.0-arm64.apk", peso: 31_000_000 }]);
});

test("lista solo los borradores, con la clave en la cabecera", async () => {
  const g = githubFalso({ [`GET ${API}?per_page=30`]: [200, [RELEASE, { ...RELEASE, id: 9, draft: false }]] });
  const lista = await listarBorradores(CLAVE, g.llamar);
  assert.equal(lista.length, 1);
  assert.equal(g.llamadas[0].auth, `Bearer ${CLAVE}`);
});

test("publica: lee, comprueba y manda draft:false", async () => {
  const g = githubFalso({
    [`GET ${API}/123456`]: [200, RELEASE],
    [`PATCH ${API}/123456`]: [200, { ...RELEASE, draft: false }],
  });
  const hecho = await publicarBorrador(CLAVE, "123456", "v2.2.0", g.llamar);
  assert.deepEqual(hecho, { tag: "v2.2.0", url: RELEASE.html_url, prueba: false });
  assert.deepEqual(g.llamadas.map((l) => l.metodo), ["GET", "PATCH"]);
  assert.deepEqual(g.llamadas[1].cuerpo, { draft: false });
});

test("acepta el tag del carro, que comparte repositorio", async () => {
  const carro = { ...RELEASE, tag_name: "carro-v0.3.0-prueba.1", prerelease: true };
  const g = githubFalso({ [`GET ${API}/123456`]: [200, carro], [`PATCH ${API}/123456`]: [200, { ...carro, draft: false }] });
  const hecho = await publicarBorrador(CLAVE, "123456", "carro-v0.3.0-prueba.1", g.llamar);
  assert.equal(hecho.prueba, true);
});

const falla = (codigo) => (e) => e instanceof FallaGitHub && e.codigo === codigo;

test("no publica si ya no es borrador, ni si el tag cambió en GitHub", async () => {
  const ya = githubFalso({ [`GET ${API}/123456`]: [200, { ...RELEASE, draft: false }] });
  await assert.rejects(publicarBorrador(CLAVE, "123456", "v2.2.0", ya.llamar), falla("ya-publicada"));
  assert.equal(ya.llamadas.length, 1, "no manda el PATCH");
  const otro = githubFalso({ [`GET ${API}/123456`]: [200, { ...RELEASE, tag_name: "v2.2.1" }] });
  await assert.rejects(publicarBorrador(CLAVE, "123456", "v2.2.0", otro.llamar), falla("cambio-en-github"));
  assert.equal(otro.llamadas.length, 1);
});

test("rechaza id o tag raros sin llamar a GitHub", async () => {
  const g = githubFalso({});
  await assert.rejects(publicarBorrador(CLAVE, "12/../34", "v2.2.0", g.llamar), falla("campos"));
  await assert.rejects(publicarBorrador(CLAVE, "123456", "v2.2.0 ; x", g.llamar), falla("campos"));
  await assert.rejects(publicarBorrador(CLAVE, "123456", undefined, g.llamar), falla("campos"));
  assert.equal(g.llamadas.length, 0);
});

test("clave vencida, release que no existe y GitHub caído se dicen en palabras", async () => {
  await assert.rejects(listarBorradores(CLAVE, githubFalso({ [`GET ${API}?per_page=30`]: [401, {}] }).llamar), falla("clave-github"));
  await assert.rejects(publicarBorrador(CLAVE, "1", "v2.2.0", githubFalso({}).llamar), falla("no-existe"));
  await assert.rejects(listarBorradores(CLAVE, githubFalso({ [`GET ${API}?per_page=30`]: new Error("red") }).llamar), falla("github-no-responde"));
});

// Las rutas, con el ayudante de index.js imitado: sin clave no llaman a nadie.
const H = {
  respuesta: (_c, cuerpo, estado = 200) => ({ estado, cuerpo }),
  error: (_c, codigo, estado = 400) => ({ estado, cuerpo: { ok: false, error: codigo } }),
  leerCuerpo: async () => ({ tag: "v2.2.0" }),
  anotar: async () => {},
};
const yo = { id: "cg" };

test("sin la clave: la lista dice «no conectado» y publicar responde sin-clave", async () => {
  const ctx = { env: {} };
  const lista = await rutasDePublicar(ctx, { yo, m: "GET", r0: "borradores", r1: undefined, r2: undefined, H });
  assert.deepEqual(lista, { estado: 200, cuerpo: { ok: true, conectado: false, borradores: [] } });
  const pub = await rutasDePublicar(ctx, { yo, m: "POST", r0: "borradores", r1: "123456", r2: "publicar", H });
  assert.deepEqual(pub, { estado: 409, cuerpo: { ok: false, error: "sin-clave" } });
  assert.equal(await rutasDePublicar(ctx, { yo, m: "GET", r0: "otra", H }), null);
});
