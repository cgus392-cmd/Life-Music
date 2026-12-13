// La página del premio de cada ganador del Aguinaldo (11-12-2026). Lee la llave del link (lo que va después del «#»),
// la manda en el cuerpo a la Sala (POST /equipo/api/premio/ver y /datos) y pinta el estado. Nada se guarda en el
// navegador. Los textos que vienen del servidor se ponen como texto, nunca como HTML.
"use strict";

const API = "/equipo/api/premio";
const $ = (id) => document.getElementById(id);
const PUESTO = { 1: "primer", 2: "segundo", 3: "tercer", 4: "cuarto", 5: "quinto" };
const COLORES = ["ambar", "rojo", "verde", "coral"];

const ERRORES = {
  nombre: ["nombre", "Escribe el nombre completo de quien recibe el premio."],
  celular: ["celular", "Escribe un celular válido, solo números (puede empezar con +)."],
  direccion: ["direccion", "Escribe la dirección completa."],
  ciudad: ["ciudad", "Escribe la ciudad o el municipio."],
  departamento: ["departamento", "Escribe el departamento."],
  indicaciones: ["indicaciones", "Las indicaciones son muy largas."],
  correo: ["correo", "Escribe un correo válido."],
  "tipo-id": ["tipoId", "Elige el tipo de documento."],
  "numero-id": ["numeroId", "Escribe el número de documento, sin espacios."],
  titular: ["titular", "Escribe a nombre de quién está la cuenta o la llave."],
  metodo: [null, "Elige si lo recibes con llave Bre-B o con número de cuenta."],
  banco: ["banco", "Escribe el banco o la billetera."],
  "llave-tipo": ["llaveTipo", "Elige el tipo de llave."],
  llave: ["llave", "Escribe tu llave Bre-B."],
  "tipo-cuenta": ["tipoCuenta", "Elige el tipo de cuenta."],
  cuenta: ["cuenta", "Escribe el número de cuenta, solo números."],
  autoriza: ["autoriza", "Para guardar tus datos necesitamos tu autorización."],
  "ya-entregado": [null, "Tu premio ya fue entregado: no hace falta enviar más datos."],
  bloqueado: [null, "Hubo muchos intentos desde esta conexión. Espera 15 minutos y vuelve a abrir el link."],
  red: [null, "No hubo conexión. Revisa tu internet e intenta otra vez."],
};

let llave = "";
let premio = null;

function pedir(ruta, cuerpo) {
  return fetch(`${API}/${ruta}`, {
    method: "POST",
    headers: { "content-type": "application/json", "x-equipo": "1" },
    body: JSON.stringify({ ...cuerpo, t: llave }),
    credentials: "omit",
    cache: "no-store",
  })
    .then((r) => r.json().catch(() => ({ ok: false, error: "red" })))
    .catch(() => ({ ok: false, error: "red" }));
}

// ── La guirnalda: los bombillos se prenden uno por uno y se quedan prendidos ──
function guirnalda() {
  const caja = $("guirnalda");
  const n = 13;
  const ancho = 640;
  const ns = "http://www.w3.org/2000/svg";
  const svg = document.createElementNS(ns, "svg");
  svg.setAttribute("viewBox", `0 0 ${ancho} 64`);
  svg.setAttribute("preserveAspectRatio", "none");
  // El cable: tres curvas colgadas, como las del barrio en diciembre.
  const tramos = 3;
  const paso = ancho / tramos;
  let d = "M0 8";
  for (let i = 0; i < tramos; i++) d += ` Q${paso * i + paso / 2} 46 ${paso * (i + 1)} 8`;
  const cable = document.createElementNS(ns, "path");
  cable.setAttribute("d", d);
  cable.setAttribute("class", "cable");
  svg.appendChild(cable);
  const bombillos = [];
  for (let i = 0; i < n; i++) {
    const x = (ancho / (n + 1)) * (i + 1);
    const local = (x % paso) / paso; // dónde va dentro de su curva (0 a 1)
    const y = 8 + 76 * local * (1 - local); // sobre la curva: 8 + 2t(1−t)·(46−8)
    const g = document.createElementNS(ns, "g");
    g.setAttribute("class", COLORES[i % COLORES.length]);
    g.setAttribute("transform", `translate(${x} ${y})`);
    const halo = document.createElementNS(ns, "circle");
    halo.setAttribute("class", "halo");
    halo.setAttribute("cx", "0");
    halo.setAttribute("cy", "14");
    halo.setAttribute("r", "13");
    const casquillo = document.createElementNS(ns, "rect");
    casquillo.setAttribute("class", "casquillo");
    casquillo.setAttribute("x", "-3.5");
    casquillo.setAttribute("y", "0");
    casquillo.setAttribute("width", "7");
    casquillo.setAttribute("height", "6");
    casquillo.setAttribute("rx", "1.5");
    const vidrio = document.createElementNS(ns, "path");
    vidrio.setAttribute("class", "vidrio");
    vidrio.setAttribute("d", "M0 24 C-5 19 -6 11 -3.5 6 L3.5 6 C6 11 5 19 0 24 Z");
    g.append(halo, casquillo, vidrio);
    svg.appendChild(g);
    bombillos.push(g);
  }
  caja.appendChild(svg);
  const quieto = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  bombillos.forEach((b, i) => {
    if (quieto) b.classList.add("on");
    else setTimeout(() => b.classList.add("on"), 300 + i * 140);
  });
}

// ── Pintar ──
const fecha = (ms) =>
  new Date(ms).toLocaleString("es-CO", { dateStyle: "long", timeStyle: "short", timeZone: "America/Bogota" });
const mayuscula = (t) => t.charAt(0).toUpperCase() + t.slice(1);
const cifra = (n) => Number(n).toLocaleString("es-CO");

function mostrar(id, si) {
  $(id).classList.toggle("oculto", !si);
}

function pintarPremio() {
  const p = premio;
  $("ceja-puesto").textContent = `${p.puesto}.º puesto · El Aguinaldo de Life Music`;
  $("t-premio").textContent = `¡Felicitaciones, ${p.apodo}!`;
  const lead = $("texto-luces");
  lead.textContent = "";
  const a = document.createElement("strong");
  a.textContent = `${cifra(p.luces)} luces`;
  const b = document.createElement("strong");
  b.textContent = `${PUESTO[p.puesto] || p.puesto + ".º"} puesto`;
  lead.append("Prendiste ", a, " y quedaste en el ", b, " del Aguinaldo. Gracias por iluminar esta Navidad con nosotros.");
  $("valor-premio").textContent = mayuscula(p.premio);
  mostrar("premio", true);

  // Los pasos
  const pasos = { datos: "", revision: "", entrega: "" };
  if (p.estado === "esperando" || p.estado === "corregir") pasos.datos = "ahora";
  if (p.estado === "recibido") Object.assign(pasos, { datos: "hecho", revision: "ahora" });
  if (p.estado === "entregado") Object.assign(pasos, { datos: "hecho", revision: "hecho", entrega: "hecho" });
  for (const li of $("pasos").children) {
    li.className = pasos[li.dataset.paso] || "";
    if (pasos[li.dataset.paso] === "ahora") li.setAttribute("aria-current", "step");
    else li.removeAttribute("aria-current");
  }

  // El aviso y el formulario
  const aviso = $("aviso");
  aviso.className = "aviso";
  mostrar("otra-vez", false);
  if (p.estado === "recibido") {
    aviso.classList.add("ok");
    $("aviso-titulo").textContent = "Recibimos tus datos";
    const cuando = fecha(p.enviadoEn);
    $("aviso-texto").textContent =
      `Llegaron el ${cuando}${cuando.endsWith(".") ? "" : "."}${p.finales ? ` Cuenta o llave terminada en ${p.finales}.` : ""} CG los valida y te escribe para coordinar la entrega.`;
    mostrar("aviso", true);
    mostrar("otra-vez", true);
    mostrar("formulario", false);
  } else if (p.estado === "corregir") {
    aviso.classList.add("atencion");
    $("aviso-titulo").textContent = "CG necesita que corrijas algo";
    $("aviso-texto").textContent = p.motivo || "Revisa tus datos y vuelve a enviarlos.";
    mostrar("aviso", true);
    abrirFormulario();
  } else if (p.estado === "entregado") {
    aviso.classList.add("ok");
    $("aviso-titulo").textContent = "¡Tu premio ya fue entregado!";
    $("aviso-texto").textContent = "Gracias por prender tantas luces con nosotros. ¡Feliz Navidad y feliz 2027!";
    mostrar("aviso", true);
    mostrar("formulario", false);
  } else {
    mostrar("aviso", false);
    abrirFormulario();
  }
}

function abrirFormulario() {
  const f = $("formulario");
  const tipo = premio.tipo;
  for (const g of f.querySelectorAll("[data-para]")) g.classList.toggle("oculto", g.dataset.para !== tipo);
  const efectivo = tipo === "dinero";
  $("leyenda-dinero").textContent = efectivo ? "Dónde recibes el dinero" : "Tu saldo por amigos invitados (opcional)";
  mostrar("quiere-dinero", !efectivo);
  pintarDinero();
  mostrar("formulario", true);
}

function pintarDinero() {
  const f = $("formulario");
  const usa = premio.tipo === "dinero" || f.elements.dinero.checked;
  mostrar("campos-dinero", usa);
  const metodo = f.elements.metodo.value;
  for (const el of f.querySelectorAll("[data-metodo]")) el.classList.toggle("oculto", el.dataset.metodo !== metodo);
}

function decir(codigo) {
  const [campo, texto] = ERRORES[codigo] || [null, "No se pudo enviar. Intenta otra vez en un momento."];
  $("error").textContent = texto;
  const f = $("formulario");
  for (const el of f.querySelectorAll("[aria-invalid]")) el.removeAttribute("aria-invalid");
  const el = campo && f.elements[campo];
  if (el && el.focus) {
    el.setAttribute("aria-invalid", "true");
    el.focus();
  }
}

async function enviar(e) {
  e.preventDefault();
  const f = $("formulario");
  $("error").textContent = "";
  const c = {};
  for (const [k, v] of new FormData(f)) c[k] = typeof v === "string" ? v.trim() : v;
  c.autoriza = f.elements.autoriza.checked;
  c.dinero = f.elements.dinero.checked;
  if (!c.autoriza) return decir("autoriza");
  const boton = $("enviar");
  boton.disabled = true;
  boton.textContent = "Enviando…";
  const r = await pedir("datos", c);
  boton.disabled = false;
  boton.textContent = "Enviar mis datos";
  if (!r.ok) return decir(r.error);
  premio = r.premio;
  f.reset();
  pintarPremio();
  $("aviso").scrollIntoView({ behavior: "smooth", block: "center" });
  $("aviso-titulo").focus?.();
}

function sinLink(detalle) {
  mostrar("cargando", false);
  $("sin-link-detalle").textContent = detalle || "";
  mostrar("sin-link", true);
}

async function arrancar() {
  guirnalda();
  const f = $("formulario");
  f.addEventListener("submit", enviar);
  f.elements.dinero.addEventListener("change", pintarDinero);
  for (const r of f.elements.metodo) r.addEventListener("change", pintarDinero);
  $("otra-vez").addEventListener("click", () => {
    mostrar("otra-vez", false);
    abrirFormulario();
    f.elements.nombre.focus();
  });

  llave = decodeURIComponent(location.hash.slice(1)).trim().toLowerCase();
  if (!/^[0-9a-f]{64}$/.test(llave)) return sinLink();
  const r = await pedir("ver", {});
  if (!r.ok) {
    if (r.error === "bloqueado") return sinLink(ERRORES.bloqueado[1]);
    if (r.error === "red") return sinLink(ERRORES.red[1]);
    return sinLink();
  }
  premio = r.premio;
  mostrar("cargando", false);
  pintarPremio();
}

document.addEventListener("DOMContentLoaded", arrancar);
