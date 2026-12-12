package org.ecotrack_project.service.Implement;

import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.JREmptyDataSource;
import org.ecotrack_project.dto.response.SolicitudDetalleResponse;
import org.ecotrack_project.initialize.Initialize;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

@Service
public class ContratoService {

    public byte[] generarContrato(
            SolicitudDetalleResponse solicitud
    ) throws Exception {

        ClassPathResource recurso = new ClassPathResource(
                "reports/constancia_servicio_ecotrack.jrxml"
        );
        ClassPathResource recursoFirma = new ClassPathResource("static/firma.png");

        try (InputStream plantilla = recurso.getInputStream();
             InputStream firmaAdministrador = recursoFirma.getInputStream()) {

            JasperReport reporte = JasperCompileManager.compileReport(plantilla);

            Map<String, Object> parametros = new HashMap<>();
            parametros.put("solicitud", solicitud);
            parametros.put("administrador", Initialize.ADMINISTRADOR);
            parametros.put("firmaAdministrador", firmaAdministrador);

            JasperPrint documento = JasperFillManager.fillReport(
                    reporte,
                    parametros,
                    new JREmptyDataSource(1)
            );

            return JasperExportManager.exportReportToPdf(documento);
        }
    }
}