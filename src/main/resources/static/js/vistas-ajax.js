/*
 * Recarga por AJAX del contenido principal de las vistas de campus,
 * zonas, espacios, vehículos, garita, monitoreo y reportes.
 *
 * Los formularios u enlaces con data-ajax-vista no navegan: piden la
 * misma página, extraen #contenido-principal y reemplazan solo esa
 * sección. Los POST usan el contrato JSON de AjaxUtil.
 */
(function () {
  var secuencia = 0;

  function esGet(formulario) {
    return (
      (formulario.getAttribute("method") || "get").toLowerCase() === "get"
    );
  }

  /* URL actual sin el parámetro de edición, para volver a la lista. */
  function urlBase() {
    var parametros = new URLSearchParams(window.location.search);
    parametros.delete("editar");

    var consulta = parametros.toString();

    return window.location.pathname + (consulta ? "?" + consulta : "");
  }

  function mostrarErrorCarga() {
    if (typeof mostrarToast === "function") {
      mostrarToast("error", "Error", "No se pudo cargar la vista.");
    }
  }

  function cargarContenido(url, actualizarHistorial, selectorDestino) {
    var solicitud = ++secuencia;
    var selector = selectorDestino || "#contenido-principal";

    fetch(url, {
      headers: { "X-Requested-With": "XMLHttpRequest" },
    })
      .then(function (respuesta) {
        if (!respuesta.ok) {
          throw new Error("HTTP " + respuesta.status);
        }

        return respuesta.text();
      })
      .then(function (html) {
        if (solicitud !== secuencia) {
          return;
        }

        var documento = new DOMParser().parseFromString(html, "text/html");
        var nuevo = documento.querySelector(selector);
        var contenedor = document.querySelector(selector);

        if (!nuevo || !contenedor) {
          mostrarErrorCarga();
          return;
        }

        contenedor.innerHTML = nuevo.innerHTML;

        if (actualizarHistorial) {
          window.history.replaceState(null, "", url);
        }

        if (window.lucide) {
          lucide.createIcons();
        }
      })
      .catch(function () {
        if (solicitud === secuencia) {
          mostrarErrorCarga();
        }
      });
  }

  function recargarActual() {
    cargarContenido(window.location.pathname + window.location.search, false);
  }

  /* La cabecera reutiliza esta función tras confirmar acciones. */
  window.recargarVistaActual = recargarActual;

  /* Formularios de filtro (GET) y de alta/edición (POST). */
  document.addEventListener("submit", function (evento) {
    var formulario = evento.target.closest("form[data-ajax-vista]");

    if (!formulario) {
      return;
    }

    evento.preventDefault();

    if (esGet(formulario)) {
      var url = new URL(
        formulario.getAttribute("action") || window.location.pathname,
        window.location.origin
      );

      url.search = new URLSearchParams(
        new FormData(formulario)
      ).toString();

      cargarContenido(url.toString(), true, formulario.getAttribute("data-ajax-destino"));
      return;
    }

    if (typeof enviarFormAjax !== "function") {
      formulario.submit();
      return;
    }

    enviarFormAjax(formulario, {
      alExito: function (mensaje) {
        if (typeof mostrarToast === "function") {
          mostrarToast("ok", "Listo", mensaje);
        }

        var destino = formulario.getAttribute("data-recargar");

        cargarContenido(destino || urlBase(), true);
      },
      alError: function (datos) {
        if (typeof mostrarToast === "function") {
          var campos = datos.campos || {};

          var mensaje =
            (datos.global && datos.global[0]) ||
            Object.keys(campos)
              .map(function (campo) {
                return campos[campo];
              })
              .filter(Boolean)[0] ||
            "Error inesperado.";

          mostrarToast("error", "No se pudo completar", mensaje);
        }
      },
    });
  });

  /* Enlaces «Editar» y «Nuevo». */
  document.addEventListener("click", function (evento) {
    var enlace = evento.target.closest("a[data-ajax-vista]");

    if (!enlace) {
      return;
    }

    if (enlace.target && enlace.target !== "_self") {
      return;
    }

    if (evento.metaKey || evento.ctrlKey) {
      return;
    }

    evento.preventDefault();

    cargarContenido(enlace.href, true);
  });
})();
