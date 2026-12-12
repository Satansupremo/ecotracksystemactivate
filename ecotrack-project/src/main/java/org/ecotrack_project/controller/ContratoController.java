package org.ecotrack_project.controller;

import lombok.RequiredArgsConstructor;
import org.ecotrack_project.dto.response.ApiResponse;
import org.ecotrack_project.dto.response.SolicitudDetalleResponse;
import org.ecotrack_project.service.Implement.ContratoService;
import org.ecotrack_project.service.SolicitudService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/contrato")
@RequiredArgsConstructor
public class ContratoController {

    private static final Logger LOGGER = LoggerFactory.getLogger(ContratoController.class);

    private final ContratoService contratoService;
    private final SolicitudService solicitudService;

    @GetMapping("/generar/{idSolicitud}")
    public ResponseEntity<?> generarContrato(
            @PathVariable int idSolicitud
    ) {

        ApiResponse<SolicitudDetalleResponse> response =
                solicitudService.obtenerSolicitud(idSolicitud);

        if (!response.isSuccess()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error(response.getMessage()));
        }

        SolicitudDetalleResponse solicitud = response.getData();

        if (solicitud.getEstado() == null
                || !"FINALIZADO".equals(solicitud.getEstado())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ApiResponse.error(
                            "No se puede generar la constancia porque la solicitud no ha finalizado."
                    ));
        }

        if (solicitud.getPagoInicial() == null
                || solicitud.getPagoTotal() == null
                || solicitud.getFechaFinalizacion() == null
                || solicitud.getPagoInicial().getMonto() == null
                || solicitud.getPagoTotal().getMonto() == null) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(ApiResponse.error(
                            "No se puede generar la constancia porque faltan datos necesarios de la solicitud."
                    ));
        }

        try {
            byte[] pdf = contratoService.generarContrato(solicitud);

            return ResponseEntity.ok()
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            "attachment; filename=constancia_servicio_ecotrack.pdf"
                    )
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);

        } catch (Exception e) {
            LOGGER.error("Error al generar la constancia de la solicitud {}", idSolicitud, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error(
                            "Ocurrió un error al generar la constancia."
                    ));
        }
    }
}