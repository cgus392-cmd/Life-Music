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

  fetch("https://lifemusic-comunidad.cho--usic.workers.dev/concurso/estado")
    .then(function (r) { return r.ok ? r.json() : null; })
    .then(function (e) {
      if (!e || !e.etapas) { estado.textContent = "La tabla no carga ahora. Vuelve a intentarlo en un rato."; return; }
      var primera = e.etapas[0];
      if (e.actual === "antes") {
        estado.textContent = primera && Date.parse(primera.desde) - Date.now() < 30 * 864e5
          ? "Empieza el " + fecha(primera.desde) + ". Todavía no hay luces en la tabla."
          : "El concurso todavía no empieza.";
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
    })
    .catch(function () { estado.textContent = "La tabla no carga ahora. Vuelve a intentarlo en un rato."; });
})();
