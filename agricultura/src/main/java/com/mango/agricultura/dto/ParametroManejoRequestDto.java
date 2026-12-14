package com.mango.agricultura.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Alta de un parámetro de manejo. El aprobador nunca viene del body:
 * se toma del usuario autenticado (BR-FLO02).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParametroManejoRequestDto {

    private Integer variedadId;

    @NotBlank(message = "La clave es obligatoria")
    private String clave;

    private BigDecimal valorNumerico;

    private String unidad;

    @NotBlank(message = "La fuente es obligatoria")
    private String fuente;

    @NotBlank(message = "La referencia de la fuente es obligatoria")
    private String fuenteRef;
}
