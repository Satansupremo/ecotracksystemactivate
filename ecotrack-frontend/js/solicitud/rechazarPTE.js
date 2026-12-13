
document.addEventListener("DOMContentLoaded", () => {

    if (!verificarAutenticacion()) {
        return;
    }

    const API_URL = window.API_BASE_URL + "/pago-total/ptt";

    const parametros = new URLSearchParams(window.location.search);
    const idSolicitud = parametros.get("id");

    const descripcionRechazo = document.getElementById("descripcion-rechazo");
    const botonCancelar = document.getElementById("cancelar");
    const botonAbrirModal = document.getElementById("btn-abrir-modal");
    const botonRechazar = document.getElementById("rechazar-pago");
    const modalConfirmacion = new bootstrap.Modal(document.getElementById("modal-confirmacion"));

    if (!idSolicitud || !/^\d+$/.test(idSolicitud) || Number(idSolicitud) <= 0) {
        mostrarMensaje("El código de solicitud no es válido.", "danger");
        botonAbrirModal.disabled = true;
        return;
    }

    botonCancelar.addEventListener("click", () => {
        window.location.href =
            "/pages/solicitud/gestionarSolicitudesPagoTotal.html";
    });

    botonAbrirModal.addEventListener("click", () => {
        const descripcion = descripcionRechazo.value.trim();

        if (!descripcion) {
            mostrarMensaje("Debes ingresar el motivo del rechazo.", "danger");
            return;
        }

        if (descripcion.length > 1000) {
            mostrarMensaje("El motivo no puede superar los 1000 caracteres.", "danger");
            return;
        }

        modalConfirmacion.show();
    });

    botonRechazar.addEventListener("click", rechazarPagoTotal);

    cargarDetallePagoTotal();

    async function cargarDetallePagoTotal() {

        try {

            const respuesta = await fetchAutenticado(
                `${API_URL}/detalle/${idSolicitud}`
            );

            const resultado = await respuesta.json();

            if (!respuesta.ok || !resultado.success) {
                throw new Error(
                    resultado.message || "No se pudo obtener el detalle del pago total."
                );
            }

            mostrarDetalle(resultado.data);

        } catch (error) {

            mostrarMensaje(error.message, "danger");
            botonRechazar.disabled = true;
        }
    }

    function mostrarDetalle(pago) {

        document.getElementById("id-solicitud").textContent =
            pago.idSolicitud;

        document.getElementById("titulo-solicitud").textContent =
            pago.tituloSolicitud || "-";

        document.getElementById("fecha-solicitud").textContent =
            formatearFecha(pago.fechaRegistroSolicitud);

        document.getElementById("id-asignacion").textContent =
            pago.idAsignacionTotal ?? "-";

        document.getElementById("monto-asignado").textContent =
            formatearMonto(pago.montoAsignadoTotal);

        document.getElementById("monto-descontado").textContent =
            formatearMonto(pago.montoDescontado);

        document.getElementById("monto-por-cobrar").textContent =
            formatearMonto(pago.montoPorCobrar);

        document.getElementById("fecha-asignacion").textContent =
            formatearFecha(pago.fechaRegistroAsignacion);

        document.getElementById("id-pago").textContent =
            pago.idPagoTotal;

        document.getElementById("monto-pago").textContent =
            formatearMonto(pago.montoPago);

        const estadoPago = document.getElementById("estado-pago");
        estadoPago.textContent = pago.estadoPago || "-";
        estadoPago.dataset.estado = pago.estadoPago || "";

        document.getElementById("medio-pago").textContent =
            pago.nombreMedioPago || "-";

        document.getElementById("fecha-operacion").textContent =
            formatearFecha(pago.fechaOperacion);

        document.getElementById("hora-operacion").textContent =
            pago.horaOperacion || "-";

        document.getElementById("numero-operacion").textContent =
            pago.numeroOperacion || "-";
    }

    async function rechazarPagoTotal() {

        const descripcion = descripcionRechazo.value.trim();

        if (!descripcion) {
            mostrarMensaje("Debes ingresar el motivo del rechazo.", "danger");
            descripcionRechazo.focus();
            return;
        }

        if (descripcion.length > 1000) {
            mostrarMensaje("El motivo no puede superar los 1000 caracteres.", "danger");
            descripcionRechazo.focus();
            return;
        }

        modalConfirmacion.hide();
        botonRechazar.disabled = true;
        botonCancelar.disabled = true;

        try {

            const respuesta = await fetchAutenticado(
                `${API_URL}/rechazar/${idSolicitud}`,
                {
                    method: "PUT",
                    body: JSON.stringify({
                        descripcion: descripcion
                    })
                }
            );

            const resultado = await respuesta.json();

            if (!respuesta.ok || !resultado.success) {
                throw new Error(
                    resultado.message || "No se pudo rechazar el pago total."
                );
            }

            mostrarMensaje(
                resultado.message || "El pago total fue rechazado correctamente.",
                "success"
            );

            setTimeout(() => {
                window.location.href =
                    "/pages/solicitud/gestionarSolicitudesPagoTotal.html";
            }, 1500);

        } catch (error) {

            mostrarMensaje(error.message, "danger");

            botonRechazar.disabled = false;
            botonCancelar.disabled = false;
        }
    }

    function formatearMonto(monto) {

        if (monto === null || monto === undefined) {
            return "-";
        }

        return `S/ ${Number(monto).toFixed(2)}`;
    }

    
function formatearFecha(fecha) {

    if (!fecha) {
        return "-";
    }

    return new Date(fecha.replace(" ", "T")).toLocaleDateString("es-PE");
}


    function mostrarMensaje(mensaje, tipo) {

        const contenedor = document.getElementById("mensaje-container");

        contenedor.innerHTML = "";

        const alerta = document.createElement("div");
        alerta.className = `alert alert-${tipo} alert-dismissible fade show`;
        alerta.setAttribute("role", "alert");
        alerta.tabIndex = -1;
        alerta.textContent = mensaje;

        const botonCerrar = document.createElement("button");
        botonCerrar.type = "button";
        botonCerrar.className = "btn-close";
        botonCerrar.setAttribute("data-bs-dismiss", "alert");
        botonCerrar.setAttribute("aria-label", "Cerrar");

        alerta.appendChild(botonCerrar);
        contenedor.appendChild(alerta);
        alerta.focus();
    }
});
