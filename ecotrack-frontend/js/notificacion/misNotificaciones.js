
const API_NOTIFICACIONES = "http://localhost:8080/api/notificacion";
const CLAVE_PAGINA = "paginaNotificaciones";
const INTERVALO_ACTUALIZACION_MS = 30000;

let paginaActual = Number(sessionStorage.getItem(CLAVE_PAGINA)) || 0;
let totalPaginas = 0;
let notificacionesActuales = [];
let cargaNotificacionesEnCurso = false;

document.addEventListener("DOMContentLoaded", async () => {
    if (!verificarAutenticacion()) {
        return;
    }

    await cargarNotificaciones();

    window.setInterval(() => {
        if (document.visibilityState === "visible") {
            cargarNotificaciones(true);
        }
    }, INTERVALO_ACTUALIZACION_MS);

    document.addEventListener("visibilitychange", () => {
        if (document.visibilityState === "visible") {
            cargarNotificaciones(true);
        }
    });
});

async function cargarNotificaciones(silenciosa = false) {
    if (cargaNotificacionesEnCurso) {
        return;
    }

    cargaNotificacionesEnCurso = true;
    const lista = document.getElementById("lista-notificaciones");

    if (!silenciosa) {
        lista.innerHTML = `
            <div class="text-center py-5">
                <div class="spinner-border text-success" role="status"></div>
                <p class="text-muted mt-3 mb-0">
                    Cargando notificaciones...
                </p>
            </div>
        `;
    }

    try {
        const respuestaPaginas = await fetchAutenticado(
            `${API_NOTIFICACIONES}/paginas`
        );

        const resultadoPaginas = await respuestaPaginas.json();

        if (!respuestaPaginas.ok || !resultadoPaginas.success) {
            throw new Error(resultadoPaginas.message);
        }

        totalPaginas = resultadoPaginas.data;

        if (totalPaginas === 0) {
            paginaActual = 0;
            sessionStorage.setItem(CLAVE_PAGINA, paginaActual);
            notificacionesActuales = [];
            renderizarNotificaciones();
            renderizarPaginacion();
            const contadorActualizado = await actualizarContadorNotificaciones();
            if (contadorActualizado) {
                limpiarAvisoActualizacion();
            } else {
                mostrarAvisoActualizacion(
                    "Las notificaciones se actualizaron, pero no se pudo actualizar el contador del encabezado."
                );
            }
            return;
        }

        if (paginaActual >= totalPaginas) {
            paginaActual = totalPaginas - 1;
            sessionStorage.setItem(CLAVE_PAGINA, paginaActual);
        }

        const respuesta = await fetchAutenticado(
            `${API_NOTIFICACIONES}/mis-notificaciones?pagina=${paginaActual}`
        );

        const resultado = await respuesta.json();

        if (!respuesta.ok || !resultado.success) {
            throw new Error(resultado.message);
        }

        notificacionesActuales = resultado.data || [];

        renderizarNotificaciones();
        renderizarPaginacion();

        const contadorActualizado = await actualizarContadorNotificaciones();
        if (contadorActualizado) {
            limpiarAvisoActualizacion();
        } else {
            mostrarAvisoActualizacion(
                "Las notificaciones se actualizaron, pero no se pudo actualizar el contador del encabezado."
            );
        }

    } catch (error) {
        console.error("No se pudieron cargar las notificaciones.", error);
        if (silenciosa) {
            mostrarAvisoActualizacion(
                "No se pudieron actualizar las notificaciones. Se volverá a intentar automáticamente."
            );
        } else {
            lista.innerHTML = `
                <div class="text-center py-5">
                    <i class="bi bi-exclamation-circle text-danger fs-1"></i>
                    <p class="text-danger mt-3 mb-0">
                        No se pudieron cargar las notificaciones.
                    </p>
                </div>
            `;

            document.getElementById(
                "paginacion-notificaciones"
            ).innerHTML = "";
        }
    } finally {
        cargaNotificacionesEnCurso = false;
        ocultarCargaCambioPagina();
    }
}

function mostrarAvisoActualizacion(mensaje) {
    const contenedor = document.getElementById("mensaje-actualizacion-notificaciones");
    const aviso = document.createElement("div");
    aviso.className = "alert alert-warning py-2 mb-0";
    aviso.setAttribute("role", "status");
    aviso.textContent = mensaje;
    contenedor.replaceChildren(aviso);
}

function limpiarAvisoActualizacion() {
    document.getElementById("mensaje-actualizacion-notificaciones").replaceChildren();
}

function renderizarNotificaciones() {

    const lista = document.getElementById("lista-notificaciones");

    lista.innerHTML = "";

    if (notificacionesActuales.length === 0) {
        lista.innerHTML = `
            <div class="text-center py-5">
                <i class="bi bi-bell-slash text-muted fs-1"></i>
                <p class="text-muted mt-3 mb-0">
                    No tienes notificaciones.
                </p>
            </div>
        `;
        return;
    }

    notificacionesActuales.forEach(notificacion => {

        const boton = document.createElement("button");
        const esAvisoImportante = notificacion.descripcion
            ?.startsWith("¡Aviso importante!") ?? false;
        const esBuenaNoticia = !notificacion.estado
            && (notificacion.descripcion?.includes("¡Buenas noticias!") ?? false);
        const esNotificacionDestacada = esAvisoImportante || esBuenaNoticia;

        boton.type = "button";
        boton.className = `
            notificacion-item
            w-100
            text-start
            p-3
            ${esNotificacionDestacada
                ? "bg-warning-subtle border border-warning rounded-3 my-2"
                : `border-0 border-bottom ${notificacion.estado ? "bg-light" : "bg-white"}`}
        `;

        const fila = document.createElement("div");
        fila.className = "d-flex align-items-center gap-3";

        const icono = document.createElement("i");
        icono.className = `
            bi
            ${esAvisoImportante
                ? "bi-exclamation-triangle-fill text-warning"
                : esBuenaNoticia
                    ? "bi-stars texto-dorado"
                : notificacion.estado
                    ? "bi-envelope-open text-danger"
                    : "bi-envelope-fill text-danger"}
            fs-4
        `;

        const contenido = document.createElement("div");
        contenido.className = "flex-grow-1 overflow-hidden";

        const descripcion = document.createElement("p");
        descripcion.className = `
            mb-0
            ${esNotificacionDestacada
                ? "text-warning-emphasis fw-bold"
                : notificacion.estado
                    ? "text-secondary fw-normal"
                    : "text-dark fw-semibold"}
        `;

        descripcion.textContent = notificacion.descripcion;

        descripcion.style.overflow = "hidden";
        descripcion.style.whiteSpace = "nowrap";
        descripcion.style.textOverflow = "ellipsis";

        contenido.appendChild(descripcion);

        fila.appendChild(icono);
        fila.appendChild(contenido);

        if (esNotificacionDestacada) {
            const badge = document.createElement("span");
            badge.className = `badge text-bg-warning ${esAvisoImportante ? "text-dark" : ""}`;
            badge.textContent = esAvisoImportante ? "Aviso importante" : "Buena noticia";
            fila.appendChild(badge);
        }

        if (!notificacion.estado) {
            const badge = document.createElement("span");
            badge.className = "badge bg-success";
            badge.textContent = "Nueva";
            fila.appendChild(badge);
        }

        boton.appendChild(fila);

        boton.addEventListener("click", () => {
            verNotificacion(notificacion.idNotificacion);
        });

        lista.appendChild(boton);
    });
}

async function verNotificacion(idNotificacion) {

    const notificacion = notificacionesActuales.find(
        n => n.idNotificacion === idNotificacion
    );

    if (!notificacion) {
        return;
    }

    if (!notificacion.estado) {

        try {
            const respuesta = await fetchAutenticado(
                `${API_NOTIFICACIONES}/${idNotificacion}/leer`,
                {
                    method: "PUT"
                }
            );

            const resultado = await respuesta.json();

            if (!respuesta.ok || !resultado.success) {
                throw new Error(resultado.message);
            }

            notificacion.estado = true;

            renderizarNotificaciones();

            await actualizarContadorNotificaciones();

        } catch (error) {
            alert("No se pudo marcar la notificación como leída.");
            return;
        }
    }

    const esAvisoImportante = notificacion.descripcion
        ?.startsWith("¡Aviso importante!") ?? false;
    const iconoTitulo = document.getElementById("icono-titulo-modal-notificacion");
    const textoTitulo = document.getElementById("texto-titulo-modal-notificacion");
    const descripcion = document.getElementById("descripcion-notificacion");

    iconoTitulo.className = `bi ${esAvisoImportante
        ? "bi-exclamation-triangle-fill text-warning"
        : "bi-bell"} me-2`;
    textoTitulo.textContent = esAvisoImportante ? "Aviso importante" : "Notificación";
    descripcion.className = `mb-0 ${esAvisoImportante
        ? "p-3 bg-warning-subtle border border-warning rounded-3"
        : ""}`;
    descripcion.textContent = esAvisoImportante
        ? notificacion.descripcion.replace(/^¡Aviso importante!\s*/, "")
        : notificacion.descripcion;

    const modal = bootstrap.Modal.getOrCreateInstance(
        document.getElementById("modal-notificacion")
    );

    modal.show();
}

function renderizarPaginacion() {

    const paginacion = document.getElementById(
        "paginacion-notificaciones"
    );
    const informacion = document.getElementById(
        "informacion-paginacion-notificaciones"
    );

    paginacion.innerHTML = "";
    informacion.textContent =
        `Página ${totalPaginas === 0 ? 0 : paginaActual + 1} de ${totalPaginas}`;

    agregarBotonPaginacion(
        paginacion,
        "Anterior",
        paginaActual - 1,
        totalPaginas <= 1 || paginaActual === 0
    );

    agregarBotonPaginacion(
        paginacion,
        "Siguiente",
        paginaActual + 1,
        totalPaginas <= 1 || paginaActual >= totalPaginas - 1
    );
}

function agregarBotonPaginacion(
    contenedor,
    texto,
    pagina,
    deshabilitado
) {

    const elemento = document.createElement("li");

    elemento.className = `
        page-item
        ${deshabilitado ? "disabled" : ""}
    `;

    const boton = document.createElement("button");
    boton.type = "button";
    boton.className = "page-link";
    boton.textContent = texto;
    boton.disabled = deshabilitado;

    boton.addEventListener("click", () => {
        cambiarPagina(pagina);
    });

    elemento.appendChild(boton);
    contenedor.appendChild(elemento);
}

async function cambiarPagina(nuevaPagina) {

    if (
        nuevaPagina < 0 ||
        nuevaPagina >= totalPaginas ||
        nuevaPagina === paginaActual
    ) {
        return;
    }

    paginaActual = nuevaPagina;

    sessionStorage.setItem(CLAVE_PAGINA, paginaActual);

    mostrarCargaCambioPagina();
    await new Promise(resolve => requestAnimationFrame(resolve));
    await cargarNotificaciones();
}

function mostrarCargaCambioPagina() {
    if (document.getElementById("pantalla-carga")) {
        return;
    }

    const pantalla = document.createElement("div");
    pantalla.id = "pantalla-carga";

    const indicador = document.createElement("div");
    indicador.className = "spinner-border text-danger";
    indicador.setAttribute("role", "status");

    const textoAccesible = document.createElement("span");
    textoAccesible.className = "visually-hidden";
    textoAccesible.textContent = "Cargando...";
    indicador.appendChild(textoAccesible);

    const mensaje = document.createElement("p");
    mensaje.className = "mt-3 text-secondary fw-semibold";
    mensaje.textContent = "Cargando...";

    pantalla.append(indicador, mensaje);
    document.body.appendChild(pantalla);
}

function ocultarCargaCambioPagina() {
    const pantalla = document.getElementById("pantalla-carga");

    if (!pantalla) {
        return;
    }

    pantalla.classList.add("oculto");
    setTimeout(() => pantalla.remove(), 300);
}

async function actualizarContadorNotificaciones() {

    const contador = document.getElementById(
        "contador-notificaciones"
    );

    if (!contador) {
        return true;
    }

    try {
        const respuesta = await fetchAutenticado(
            `${API_NOTIFICACIONES}/no-leidas/total`
        );

        const resultado = await respuesta.json();

        if (!respuesta.ok || !resultado.success) {
            throw new Error(resultado.message);
        }

        const cantidad = Number(resultado.data);

        contador.textContent = cantidad;
        contador.classList.toggle("d-none", cantidad <= 0);
        return true;

    } catch (error) {
        console.error("No se pudo actualizar el contador de notificaciones.", error);
        return false;
    }
}
