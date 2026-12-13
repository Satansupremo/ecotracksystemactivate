package org.ecotrack_project.service.Implement;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.ecotrack_project.dto.response.EjecucionRecojoResponse;
import org.ecotrack_project.dto.response.FaseSolicitudResponse;
import org.ecotrack_project.dto.response.MaterialRecuperadoResponse;
import org.ecotrack_project.dto.response.SolicitudDetalleResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContratoServiceTest {

    private final ContratoService service = new ContratoService();

    @Test
    void generarContratoDevuelveUnPdfNoVacio() throws Exception {
        SolicitudDetalleResponse solicitud = SolicitudDetalleResponse.builder()
                .idSolicitud(15)
                .titulo("Contrato de prueba")
                .descripcion("Retiro de materiales reciclables")
                .estado("FINALIZADO")
                .build();

        byte[] pdf = service.generarContrato(solicitud);

        assertTrue(pdf.length > 4);
        assertEquals("%PDF", new String(pdf, 0, 4, java.nio.charset.StandardCharsets.US_ASCII));
    }

    @Test
    void reporteIncluyeConversionDelPesoTotalALibras() throws Exception {
        SolicitudDetalleResponse solicitud = SolicitudDetalleResponse.builder()
                .idSolicitud(17)
                .titulo("Contrato con conversión de peso")
                .descripcion("Retiro de materiales reciclables")
                .estado("FINALIZADO")
                .ejecucion(EjecucionRecojoResponse.builder()
                        .estado("FINALIZADO")
                        .pesoTotal(new BigDecimal("2.75"))
                        .build())
                .build();

        PdfReader reader = new PdfReader(service.generarContrato(solicitud));
        try {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            StringBuilder textoCompleto = new StringBuilder();
            for (int pagina = 1; pagina <= reader.getNumberOfPages(); pagina++) {
                textoCompleto.append(extractor.getTextFromPage(pagina)).append(' ');
            }
            assertTrue(textoCompleto.toString().replaceAll("\\s+", " ")
                    .contains("La conversión a libras es de: 6062.71 lb"));
        } finally {
            reader.close();
        }
    }

    @Test
    void tablasSePaginanYElPieIndicaPaginaActualYTotal() throws Exception {
        List<FaseSolicitudResponse> fases = IntStream.rangeClosed(1, 6)
                .mapToObj(numero -> FaseSolicitudResponse.builder()
                        .nombreFase("Fase " + numero)
                        .estado("COMPLETADA")
                        .fechaInicio(numero == 1 ? null : LocalDateTime.of(2024, 9, 18, 10, 15)
                                .plusDays(numero))
                        .fechaFinalizacion(numero == 1 ? null : LocalDateTime.of(2024, 9, 18, 12, 0)
                                .plusDays(numero))
                        .descripcion("Detalle de la fase " + numero)
                        .build())
                .toList();
        List<MaterialRecuperadoResponse> materiales = IntStream.rangeClosed(1, 45)
                .mapToObj(numero -> MaterialRecuperadoResponse.builder()
                        .articulo("Material recuperado " + numero)
                        .cantidad(numero)
                        .build())
                .toList();
        SolicitudDetalleResponse solicitud = SolicitudDetalleResponse.builder()
                .idSolicitud(16)
                .titulo("Contrato con varias páginas")
                .descripcion("Retiro y recuperación de materiales")
                .estado("FINALIZADO")
                .fases(fases)
                .ejecucion(EjecucionRecojoResponse.builder()
                        .estado("FINALIZADO")
                        .fechaInicio(LocalDateTime.of(2024, 9, 26, 10, 0))
                        .fechaFinalizacion(LocalDateTime.of(2024, 9, 27, 12, 0))
                        .pesoTotal(new BigDecimal("2.75"))
                        .materiales(materiales)
                        .build())
                .build();

        byte[] pdf = service.generarContrato(solicitud);
        PdfReader reader = new PdfReader(pdf);
        try {
            int totalPaginas = reader.getNumberOfPages();
            assertTrue(totalPaginas >= 3);
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            String textoPrimeraPagina = extractor.getTextFromPage(1);
            assertTrue(textoPrimeraPagina.replaceAll("\\s+", "")
                    .contains("Página1de" + totalPaginas), textoPrimeraPagina);
            assertFalse(textoPrimeraPagina.contains("Coordinador:"));
            String textoUltimaPagina = extractor.getTextFromPage(totalPaginas);
            assertTrue(textoUltimaPagina.replaceAll("\\s+", "")
                    .contains("Página" + totalPaginas + "de" + totalPaginas),
                    textoUltimaPagina);
            String textoSegundaPagina = extractor.getTextFromPage(2);
            assertTrue(textoSegundaPagina.contains("SEGUIMIENTO DE FASES"), textoSegundaPagina);
            assertTrue(textoSegundaPagina.contains("Fase 1"), textoSegundaPagina);
            assertTrue(textoSegundaPagina.contains("Fase 6"), textoSegundaPagina);
            assertFalse(textoSegundaPagina.contains("-"), textoSegundaPagina);
            assertFalse(textoSegundaPagina.contains("null"), textoSegundaPagina);
            String textoTerceraPagina = extractor.getTextFromPage(3);
            assertTrue(textoTerceraPagina.contains("Material recuperado"), textoTerceraPagina);
            assertTrue(textoTerceraPagina.contains("Material recuperado 42"), textoTerceraPagina);
            assertTrue(extractor.getTextFromPage(totalPaginas).contains("Material recuperado 45"));
        } finally {
            reader.close();
        }
    }
}
