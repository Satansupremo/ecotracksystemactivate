package org.ecotrack_project.dto.request;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArticuloRecuperadoRequest {

    private String articulo;
    private Integer cantidad;
}