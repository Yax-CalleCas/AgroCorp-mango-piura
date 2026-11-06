package com.mango.agricultura.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Alta o edición de una variedad de mango (uso administrativo).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VariedadRequestDto {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 50)
    private String nombre;

    private String descripcion;

    private String imagenPerfil;

    private String caracteristicasClimaticas;

    @Size(max = 100)
    private String origen;

    @Size(max = 50)
    private String temporada;

    @Min(value = 1, message = "El dulzor va de 1 a 5")
    @Max(value = 5, message = "El dulzor va de 1 a 5")
    private Integer dulzor;

    @Min(value = 1, message = "La acidez va de 1 a 5")
    @Max(value = 5, message = "La acidez va de 1 a 5")
    private Integer acidez;

    @Min(value = 1, message = "La fibra va de 1 a 5")
    @Max(value = 5, message = "La fibra va de 1 a 5")
    private Integer fibra;

    @Min(value = 1, message = "El aroma va de 1 a 5")
    @Max(value = 5, message = "El aroma va de 1 a 5")
    private Integer aroma;
}
