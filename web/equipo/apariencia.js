// Apariencia de la Sala: pone el tema y las animaciones que la persona eligió ANTES de pintar, para que no parpadee.
// Va en un archivo aparte porque la CSP de /equipo no deja scripts en línea. Lo demás vive en src/datos/apariencia.ts
// (misma clave «sala:apariencia» y mismos colores de la barra del navegador).
(function () {
  try {
    var a = JSON.parse(localStorage.getItem("sala:apariencia") || "{}");
    var raiz = document.documentElement;
    if (a.tema === "claro" || a.tema === "oscuro") {
      raiz.setAttribute("data-tema", a.tema);
      var barra = a.tema === "claro" ? "#F5F5F3" : "#0E0E0E";
      var metas = document.querySelectorAll('meta[name="theme-color"]');
      for (var i = 0; i < metas.length; i++) metas[i].setAttribute("content", barra);
    }
    if (a.animaciones === true) raiz.setAttribute("data-movimiento", "completo");
    if (a.animaciones === false) raiz.setAttribute("data-movimiento", "reducido");
  } catch (e) {
    // Sin almacenamiento: queda como el aparato.
  }
})();
