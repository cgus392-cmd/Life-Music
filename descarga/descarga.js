/* descarga.lifemusic.app: version y peso desde GitHub, el anuncio (con permiso) y el cafe.
   Sin este archivo la pagina igual descarga: los botones son enlaces directos. */
(() => {
  "use strict";
  const $ = (id) => document.getElementById(id);
  const ajustes = window.DESCARGA || {};

  // ── Version y peso ──────────────────────────────────────────────────────
  const CLAVE = "lm-descarga-v1", CACHE_MS = 10 * 60 * 1000;
  const mb = (n) => Math.round(n / 1e6) + " MB";
  function pintar(d) {
    if (!d || !/^\d+(\.\d+){1,3}$/.test(d.version)) return;
    $("titulo-version").textContent = "Life Music " + d.version;
    if (d.peso > 0) $("detalle-version").textContent = "Para Android 8 o superior. Pesa " + mb(d.peso) + ".";
    if (d.pesoLigera > 0) $("peso-ligera").textContent = " (" + mb(d.pesoLigera) + "), para la mayoría de los teléfonos de los últimos años";
  }
  async function version() {
    let guardado = null;
    try { guardado = JSON.parse(localStorage.getItem(CLAVE)); } catch { /* sin almacenamiento */ }
    if (guardado) pintar(guardado);
    if (guardado && Date.now() - guardado.cuando < CACHE_MS) return;
    try {
      const r = await fetch("https://api.github.com/repos/cgus392-cmd/Life-Music/releases/latest");
      if (!r.ok) return;
      const j = await r.json();
      const peso = (n) => ((j.assets || []).find((a) => a.name === n) || {}).size || 0;
      const d = { version: String(j.tag_name || "").replace(/^v/, ""), peso: peso("lifemusic.apk"), pesoLigera: peso("lifemusic-arm64.apk"), cuando: Date.now() };
      pintar(d);
      try { localStorage.setItem(CLAVE, JSON.stringify(d)); } catch { /* igual funciona */ }
    } catch { /* sin red o con limite: quedan los textos fijos */ }
  }
  version();

  // ── Que paso al tocar descargar ─────────────────────────────────────────
  if (/iPhone|iPad|iPod/i.test(navigator.userAgent)) $("aviso-descarga").textContent = "Life Music es para Android: en un iPhone no se puede instalar.";
  document.querySelectorAll("[data-bajar]").forEach((a) => a.addEventListener("click", () => {
    $("aviso-descarga").textContent = "La descarga empezó. Búscala en las notificaciones y sigue los pasos de aquí abajo.";
  }));

  // ── El anuncio: Adsterra, Banner 300x250 (32907119) ─────────────────────
  // Va directo en la pagina y sin cambios: sus terminos (4.7) no permiten meterlo en un iframe propio. Solo se carga si la
  // persona acepta las cookies. Si en 8 segundos no llego nada (bloqueador o sin anuncio), el espacio se quita.
  const ELECCION = "lm-descarga-anuncio";
  const leer = () => { try { return localStorage.getItem(ELECCION); } catch { return null; } };
  const guardar = (v) => { try { localStorage.setItem(ELECCION, v); } catch { /* se vuelve a preguntar */ } };
  let puesto = false;
  function mostrar(si) { $("anuncio").hidden = !si; $("principal").classList.toggle("sola", !si); }
  function lleno() {
    const marco = $("marco-anuncio").querySelector("iframe");
    if (!marco) return false;
    try { return !marco.contentDocument || marco.contentDocument.body.childElementCount > 0; } catch { return true; }
  }
  function ponerAnuncio() {
    if (puesto) return;
    puesto = true;
    window.atOptions = { key: "c10f35654645299fb418b9b206fa46bb", format: "iframe", height: 250, width: 300, params: {} };
    const s = document.createElement("script");
    s.setAttribute("data-cfasync", "false");
    s.src = "https://bellnewyork.org/22/c10f35654645299fb418b9b206fa46bb";
    s.onerror = () => mostrar(false);
    mostrar(true);
    $("marco-anuncio").append(s);
    setTimeout(() => { if (!lleno()) mostrar(false); }, 8000);
  }
  function preguntar(si) { $("galletas").hidden = !si; document.body.classList.toggle("con-galletas", si); }
  function elegir(v) {
    guardar(v);
    preguntar(false);
    if (v === "si") ponerAnuncio();
    else if (puesto) location.reload();
  }
  mostrar(false);
  if (ajustes.anuncios) {
    document.querySelectorAll("[data-con-anuncios]").forEach((t) => { t.hidden = false; });
    $("anuncio-si").addEventListener("click", () => elegir("si"));
    $("anuncio-no").addEventListener("click", () => elegir("no"));
    $("cambiar-galletas").addEventListener("click", () => { preguntar(true); $("anuncio-no").focus(); });
    if (leer() === "si") ponerAnuncio(); else if (leer() !== "no") preguntar(true);
  }

  // ── El cafe ─────────────────────────────────────────────────────────────
  if (/^https:\/\/ko-fi\.com\/[\w-]+$/.test(ajustes.cafe || "")) {
    $("enlace-cafe").href = ajustes.cafe;
    $("cafe").hidden = false;
  }
})();
