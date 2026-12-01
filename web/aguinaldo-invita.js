// El Aguinaldo (2.1.1): lee el codigo de lifemusic.app/i/CODIGO, dice quien invita y deja el codigo copiado.
// Vive fuera de /i/ a proposito: la regla «/i/* -> /i/» de _redirects se lo tragaria.
// El codigo son 6 caracteres de [2-9A-HJ-NP-Z] (como el de la app); se aceptan minusculas, espacios y guiones.
// La app lo busca en el portapapeles al abrirse por primera vez (InvitacionAguinaldo.kt), por eso se copia al tocar
// «Descargar». En Android con la app instalada, el enlace intent:// la abre con el codigo.
(function () {
  var crudo = location.pathname.replace(/^\/i\/?/, "");
  try { crudo = decodeURIComponent(crudo); } catch (e) {}
  var codigo = crudo.replace(/[\s\-\/]/g, "").toUpperCase();
  var nota = document.getElementById("nota");
  if (!/^[2-9A-HJ-NP-Z]{6}$/.test(codigo)) {
    nota.textContent = "Este link no trae un código válido. Pídele a tu amigo que te lo vuelva a mandar.";
    return;
  }
  var link = "https://lifemusic.app/i/" + codigo;
  document.getElementById("codigo").textContent = codigo;

  function copiar() {
    if (!navigator.clipboard) return Promise.resolve(false);
    return navigator.clipboard.writeText(link).then(function () { return true; }, function () { return false; });
  }

  var copiarBoton = document.getElementById("copiar");
  copiarBoton.hidden = false;
  copiarBoton.addEventListener("click", function () {
    copiar().then(function (ok) {
      nota.textContent = ok ? "Código copiado. Ábrelo en Life Music." : "Copia el código a mano: " + codigo;
    });
  });

  // Descargar: primero se copia el codigo (necesita el toque de la persona) y despues va al APK.
  var bajar = document.getElementById("bajar");
  bajar.addEventListener("click", function (ev) {
    ev.preventDefault();
    var destino = bajar.href;
    copiar().then(function () { location.href = destino; });
  });

  if (/Android/i.test(navigator.userAgent)) {
    var abrir = document.getElementById("abrir");
    abrir.href = "intent://lifemusic.app/i/" + codigo +
      "#Intent;scheme=https;package=com.cglabs.lifemusic;S.browser_fallback_url=" +
      encodeURIComponent("https://lifemusic.app/descargar") + ";end";
    abrir.hidden = false;
  }

  // Quien invita: su apodo, que el mismo comparte con este link.
  fetch("https://lifemusic-comunidad.cho--usic.workers.dev/concurso/invita?codigo=" + codigo)
    .then(function (r) { return r.ok ? r.json() : null; })
    .then(function (j) {
      if (j && j.ok && j.apodo) document.getElementById("quien").textContent = j.apodo;
      else if (j && j.error === "codigo") nota.textContent = "No encontramos ese código. Pídele a tu amigo que revise su link en la app.";
    })
    .catch(function () {});
})();
