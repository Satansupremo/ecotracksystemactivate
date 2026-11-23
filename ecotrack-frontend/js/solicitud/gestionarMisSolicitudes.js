
document.addEventListener("DOMContentLoaded", async () => {

    if (!verificarAutenticacion()) {
        return;
    }

    const API_URL = "http://localhost:8080/api/solicitud";

    const tabla = document.getElementById("tabla-solicitudes");
    const totalLabel = document.getElementById("total-solicitudes");
    const mensajeContainer = document.getElementById("mensaje-container");
    const informacionPaginacion = document.getElementById("informacion-paginacion");
    const modalCancelarElemento = document.getElementById("modal-cancelar-solicitud");
    const modalCancelar = bootstrap.Modal.getOrCreateInstance(modalCancelarElemento);
    const codigoSolicitudCancelar = document.getElementById("codigo-solicitud-cancelar");
    const mensajeErrorCancelacion = document.getElementById("mensaje-error-cancelacion");
    const botonConfirmarCancelacion = document.getElementById("btn-confirmar-cancelacion");

    const botonAnterior = document.getElementById("pagina-anterior");
    const botonSiguiente = document.getElementById("pagina-siguiente");

    let paginaActual = Number(sessionStorage.getItem("paginaMisSolicitudes")) || 0;
    let totalPaginas = 0;
    let idSolicitudPendienteCancelar = null;

    botonAnterior.addEventListener("click", () => {
        if (paginaActual > 0) {
            paginaActual--;
            sessionStorage.setItem("paginaMisSolicitudes", paginaActual);
            cargarSolicitudes();
        }
    });

    botonSiguiente.addEventListener("click", () => {
        if (paginaActual < totalPaginas - 1) {
            paginaActual++;
            sessionStorage.setItem("paginaMisSolicitudes", paginaActual);
            cargarSolicitudes();
        }
    });

    tabla.addEventListener("click", event => {
        const botonCancelar = event.target instanceof Element
            ? event.target.closest("[data-accion='cancelar']")
            : null;

        if (!botonCancelar || !tabla.contains(botonCancelar)) {
            return;
        }

        const idSolicitud = Number(botonCancelar.dataset.id);
        if (!Number.isInteger(idSolicitud) || idSolicitud <= 0) {
            mostrarMensaje("El código de la solicitud no es válido.", "danger");
            return;
        }

        idSolicitudPendienteCancelar = idSolicitud;
        codigoSolicitudCancelar.textContent = `#${idSolicitud}`;
        mensajeErrorCancelacion.innerHTML = "";
        modalCancelar.show();
    });

    botonConfirmarCancelacion.addEventListener("click", confirmarCancelacion);
    modalCancelarElemento.addEventListener("hidden.bs.modal", () => {
        idSolicitudPendienteCancelar = null;
        mensajeErrorCancelacion.innerHTML = "";
    });

    await cargarSolicitudes();

    async function cargarSolicitudes(limpiarMensaje = true, mostrarError = true) {
        try {
            if (limpiarMensaje) {
                mensajeContainer.innerHTML = "";
            }

            const [respuestaTotal, respuestaPaginas, respuestaLista] =
                await Promise.all([
                    fetchAutenticado(`${API_URL}/total`),
                    fetchAutenticado(`${API_URL}/paginas`),
                    fetchAutenticado(`${API_URL}/listar?pagina=${paginaActual}`)
                ]);

            const total = await leerRespuesta(respuestaTotal, "Total");
            const paginas = await leerRespuesta(respuestaPaginas, "Páginas");
            const listado = await leerRespuesta(respuestaLista, "Listado");

            if (!respuestaTotal.ok || !total.success) {
                throw new Error(total.message || "No se pudo obtener el total.");
            }

            if (!respuestaPaginas.ok || !paginas.success) {
                throw new Error(paginas.message || "No se pudieron obtener las páginas.");
            }

            if (!respuestaLista.ok || !listado.success) {
                throw new Error(listado.message || "No se pudieron cargar las solicitudes.");
            }

            totalLabel.textContent = total.data;
            totalPaginas = paginas.data;
            if (totalPaginas === 0) {
                paginaActual = 0;
            } else if (paginaActual >= totalPaginas) {
                paginaActual = totalPaginas - 1;
            }

            sessionStorage.setItem("paginaMisSolicitudes", paginaActual);

            renderizarSolicitudes(listado.data || []);
            actualizarPaginacion();
            return { success: true };

        } catch (error) {
            tabla.innerHTML = `
                <tr>
                    <td colspan="5" class="text-center text-danger py-4">
                        No se pudieron cargar las solicitudes.
                    </td>
                </tr>
            `;

            if (mostrarError) {
                mostrarMensaje(error.message, "danger");
            }
            return { success: false, error };
        }
    }

    async function confirmarCancelacion() {
        if (!Number.isInteger(idSolicitudPendienteCancelar)
            || idSolicitudPendienteCancelar <= 0
            || botonConfirmarCancelacion.disabled) {
            return;
        }

        const idSolicitud = idSolicitudPendienteCancelar;
        botonConfirmarCancelacion.disabled = true;
        botonConfirmarCancelacion.innerHTML = `
            <span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>
            Cancelando...
        `;

        try {
            const respuesta = await fetchAutenticado(
                `${API_URL}/cancelar/${idSolicitud}`,
                { method: "PUT" }
            );
            const resultado = await leerRespuesta(respuesta, "Cancelación");

            if (!respuesta.ok || !resultado.success) {
                throw new Error(resultado.message || "No se pudo cancelar la solicitud.");
            }

            modalCancelar.hide();
            const actualizacion = await cargarSolicitudes(false, false);
            const mensajeExito = resultado.message || "La solicitud se canceló correctamente.";

            mostrarMensaje(
                actualizacion.success
                    ? mensajeExito
                    : `${mensajeExito} No se pudo actualizar el listado: ${actualizacion.error.message}`,
                actualizacion.success ? "success" : "warning"
            );
        } catch (error) {
            mensajeErrorCancelacion.innerHTML = `
                <div class="alert alert-danger mb-0" role="alert">
                    ${escaparHTML(error.message || "No se pudo cancelar la solicitud.")}
                </div>
            `;
        } finally {
            botonConfirmarCancelacion.disabled = false;
            botonConfirmarCancelacion.innerHTML = `
                <i class="bi bi-x-circle me-1"></i>
                Sí, cancelar solicitud
            `;
        }
    }

    function renderizarSolicitudes(solicitudes) {
        tabla.innerHTML = "";

        if (solicitudes.length === 0) {
            tabla.innerHTML = `
            <tr>
                <td colspan="5" class="text-center py-5">
                    <i class="bi bi-inbox display-5 text-secondary"></i>
                    <p class="text-secondary mt-3 mb-0">
                        Todavía no tienes solicitudes registradas.
                    </p>
                </td>
            </tr>
        `;
            return;
        }

        solicitudes.forEach(solicitud => {
            const fila = document.createElement("tr");

            const fecha = solicitud.fechaRegistro
                ? new Date(solicitud.fechaRegistro).toLocaleDateString("es-PE")
                : "-";

            const botonPagoInicial =
                solicitud.estado === "PAGO_INICIAL_PENDIENTE"
                    ? `
                    <a href="/pages/solicitud/registrarPagoInicial.html?id=${solicitud.idSolicitud}"
                       class="btn btn-sm btn-accion-registrar">
                        <i class="bi bi-credit-card me-1"></i>
                        Registrar pago inicial
                    </a>
                `
                    : "";
            const botonPagoTotal =
                solicitud.estado === "PAGO_TOTAL_PENDIENTE"
                    ? `
                    <a href="/pages/solicitud/registrarPagoTotal.html?id=${solicitud.idSolicitud}"
                    class="btn btn-sm btn-accion-registrar">
                        <i class="bi bi-credit-card me-1"></i>
                        Registrar pago total
                    </a>
                `
                    : "";
            const botonCancelar =
                solicitud.estado === "PAGO_TOTAL_PENDIENTE"
                    ? `
                    <button type="button" class="btn btn-sm btn-outline-danger"
                        data-accion="cancelar" data-id="${escaparHTML(solicitud.idSolicitud)}">
                        <i class="bi bi-x-circle me-1"></i>
                        Cancelar
                    </button>
                `
                    : "";

            fila.innerHTML = `
            <td class="fw-semibold">#${solicitud.idSolicitud}</td>
            <td>${escaparHTML(solicitud.titulo)}</td>
            <td>${fecha}</td>
            <td>
                <span class="badge rounded-pill estado-badge"
                    data-estado="${escaparHTML(solicitud.estado)}">
                    ${escaparHTML(solicitud.estado)}
                </span>
            </td>
            <td class="text-center">
                <div class="d-flex justify-content-center gap-2 flex-wrap">
                    <a href="/pages/solicitud/verSolicitud.html?id=${solicitud.idSolicitud}"
                       class="btn btn-sm btn-accion-consultar">
                        <i class="bi bi-eye me-1"></i>
                        Ver
                    </a>
                    ${botonPagoInicial}
                    ${botonPagoTotal}
                    ${botonCancelar}
                </div>
            </td>
        `;


            tabla.appendChild(fila);
        });
    }


    function actualizarPaginacion() {
        const totalVisible = totalPaginas > 0 ? totalPaginas : 0;

        informacionPaginacion.textContent =
            `Página ${totalVisible === 0 ? 0 : paginaActual + 1} de ${totalVisible}`;

        botonAnterior.parentElement.classList.toggle("disabled", paginaActual <= 0);

        botonSiguiente.parentElement.classList.toggle(
            "disabled",
            paginaActual >= totalPaginas - 1
        );
    }

    async function leerRespuesta(respuesta, nombre) {
        const contenido = await respuesta.text();

        try {
            return JSON.parse(contenido);
        } catch (error) {
            throw new Error(
                `${nombre} no devolvió JSON. Revisa la URL y la respuesta del servidor.`
            );
        }
    }

    function mostrarMensaje(mensaje, tipo) {
        mensajeContainer.innerHTML = `
            <div class="alert alert-${tipo} alert-dismissible fade show" role="alert">
                ${escaparHTML(mensaje)}
                <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
            </div>
        `;
    }

    function escaparHTML(valor) {
        return String(valor ?? "").replace(/[&<>"']/g, caracter => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#39;"
        })[caracter]);
    }
});
