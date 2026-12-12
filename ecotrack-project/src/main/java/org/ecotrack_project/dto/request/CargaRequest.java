package org.ecotrack_project.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CargaRequest {

    @NotNull(message = "Debe seleccionar una salida pendiente.")
    private Integer idCola;

    @NotNull(message = "El peso de la carga es obligatorio.")
    @DecimalMin(value = "0.001", message = "El peso debe ser de al menos 0.001 toneladas.")
    @Digits(integer = 8, fraction = 6, message = "Formato de peso inválido (máximo 8 enteros y 6 decimales).")
    private BigDecimal pesoToneladas;

    @Valid
    private List<ArticuloRecuperadoRequest> articulos;
}