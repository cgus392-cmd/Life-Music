// El Aguinaldo (2.1.1): la tabla publica. El servidor ya manda cada apodo censurado (solo la inicial), asi que aqui
// no hay nada que ocultar: se pinta lo que llega. Sin red, la pagina queda con las bases.
(function () {
  var estado = document.getElementById("tabla-estado");
  var lista = document.getElementById("tabla-lista");
  var NOMBRES = { inscripcion: "Inscripción", ronda1: "Ronda 1", semifinal: "Semifinal", final: "Final" };

  function fecha(iso) {
    try {
      return new Date(iso).toLocaleDateString("es-CO", { day: "numeric", month: "long", timeZone: "America/Bogota" });
    } catch (e) { return ""; }
  }

  var SERVIDOR = "https://lifemusic-comunidad.cho--usic.workers.dev";
  var padrinosLista = document.getElementById("padrinos-lista");
  function pintarPadrinos(padrinos) {
    padrinosLista.textContent = "";
    if (!padrinos || !padrinos.length) {
      var vacio = document.createElement("li");
      vacio.textContent = "Todavía no hay padrinos.";
      padrinosLista.appendChild(vacio);
      return;
    }
    padrinos.forEach(function (p) {
      var li = document.createElement("li");
      li.textContent = p.apodo + " · " + p.luces + (p.luces === 1 ? " luz" : " luces");
      padrinosLista.appendChild(li);
    });
  }

  // ─── Padrinos de luces (iPhone, 01-12) ───────────────────────────────────
  var CLAVE = "aguinaldo-padrino";
  var form = document.getElementById("form-padrino");
  var listo = document.getElementById("padrino-listo");
  var resultado = document.getElementById("padrino-resultado");
  var abierto = Date.now();
  var ERRORES = {
    apodo: "El apodo va de 2 a 20 letras o números.", nombre: "Escribe tu nombre.", correo: "Revisa tu correo.",
    edad: "Hay que ser mayor de edad.", bases: "Tienes que aceptar las bases.", cerrado: "El concurso no está abierto en este momento.",
    "correo-inscrito": "Ese correo ya es padrino.", "apodo-tomado": "Ese apodo ya lo tiene alguien. Prueba otro.",
    rapido: "Espera un momento y vuelve a intentarlo.", muchas: "Muchos intentos seguidos. Prueba en una hora.",
  };
  function leer() { try { return JSON.parse(localStorage.getItem(CLAVE) || "null"); } catch (e) { return null; } }
  function guardar(d) { try { localStorage.setItem(CLAVE, JSON.stringify(d)); } catch (e) {} }
  function mostrarPadrino(d) {
    form.hidden = true;
    listo.hidden = false;
    document.getElementById("padrino-codigo").textContent = d.codigo;
    document.getElementById("padrino-link").textContent = d.link;
    document.getElementById("padrino-copiar").onclick = function () {
      if (navigator.clipboard) navigator.clipboard.writeText(d.link).then(function () {
        document.getElementById("padrino-luces").textContent = "Link copiado. Pásalo a tus amigos con Android.";
      });
    };
    fetch(SERVIDOR + "/concurso/mi-estado", { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify({ id: d.id, secreto: d.secreto }) })
      .then(function (r) { return r.ok ? r.json() : null; })
      .then(function (m) {
        if (m && m.ok && m.invitados) {
          var n = m.invitados.activos || 0;
          document.getElementById("padrino-luces").textContent = n === 1 ? "Tus amigos ya prendieron 1 luz." : "Tus amigos ya prendieron " + n + " luces.";
        }
      }).catch(function () {});
  }
  var guardado = leer();
  if (guardado && guardado.codigo) mostrarPadrino(guardado);
  form.addEventListener("submit", function (ev) {
    ev.preventDefault();
    var boton = document.getElementById("padrino-enviar");
    boton.disabled = true;
    resultado.textContent = "Enviando…";
    var cuerpo = {
      apodo: document.getElementById("padrino-apodo").value.trim(),
      nombre: document.getElementById("padrino-nombre").value.trim(),
      correo: document.getElementById("padrino-correo").value.trim(),
      mayor: document.getElementById("padrino-mayor").checked,
      acepta: document.getElementById("padrino-acepta").checked,
      sitio: document.getElementById("padrino-sitio").value,
      espera: Date.now() - abierto,
    };
    fetch(SERVIDOR + "/concurso/padrino", { method: "POST", headers: { "content-type": "application/json" }, body: JSON.stringify(cuerpo) })
      .then(function (r) { return r.json().catch(function () { return null; }); })
      .then(function (d) {
        boton.disabled = false;
        if (d && d.ok && d.codigo) { guardar(d); resultado.textContent = ""; mostrarPadrino(d); return; }
        resultado.textContent = (d && ERRORES[d.error]) || "No se pudo ahora. Inténtalo en un rato.";
      })
      .catch(function () { boton.disabled = false; resultado.textContent = "Sin conexión. Inténtalo en un rato."; });
  });

  fetch(SERVIDOR + "/concurso/estado")
    .then(function (r) { return r.ok ? r.json() : null; })
    .then(function (e) {
      if (!e || !e.etapas) { estado.textContent = "La tabla no carga ahora. Vuelve a intentarlo en un rato."; return; }
      var primera = e.etapas[0];
      if (e.actual === "antes") {
        estado.textContent = primera && Date.parse(primera.desde) - Date.now() < 30 * 864e5
          ? "Empieza el " + fecha(primera.desde) + ". Todavía no hay luces en la tabla."
          : "El concurso todavía no empieza.";
        pintarPadrinos(e.padrinos);
        return;
      }
      // Semifinal y final (CG, 03-12): las luces van ocultas. Solo quienes siguen, sin numeros ni orden por luces.
      if (e.oculta) {
        var quienes = e.enCarrera || [];
        estado.textContent = (NOMBRES[e.actual] || "En curso") + ". Las luces van ocultas hasta que termine la final: nadie ve las de nadie. " +
          (quienes.length === 1 ? "Sigue en carrera:" : "Siguen en carrera " + quienes.length + ":");
        var sinPuestos = document.createElement("ul");
        sinPuestos.id = "tabla-lista";
        quienes.forEach(function (f) {
          var li = document.createElement("li");
          li.textContent = f.apodo;
          sinPuestos.appendChild(li);
        });
        lista.replaceWith(sinPuestos);
        pintarPadrinos(e.padrinos);
        return;
      }
      var filas = e.actual === "terminado" ? e.ganadores : e.tabla;
      estado.textContent = (e.actual === "terminado" ? "Terminó. " : (NOMBRES[e.actual] || "En curso") + ". ") +
        e.participantes + (e.participantes === 1 ? " participante" : " participantes") + " · " +
        (e.luces || 0).toLocaleString("es-CO") + " luces de la comunidad.";
      (filas || []).forEach(function (f) {
        var li = document.createElement("li");
        li.textContent = f.apodo + " · " + f.puntos + (f.puntos === 1 ? " luz" : " luces");
        lista.appendChild(li);
      });
      pintarPadrinos(e.padrinos);
    })
    .catch(function () { estado.textContent = "La tabla no carga ahora. Vuelve a intentarlo en un rato."; });
})();
