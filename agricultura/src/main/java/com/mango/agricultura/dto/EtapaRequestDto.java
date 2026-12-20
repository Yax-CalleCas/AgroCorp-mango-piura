package com.mango.agricultura.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Alta o edición de una etapa fenológica (uso administrativo).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EtapaRequestDto {

    @NotNull(message = "La variedad es obligatoria")
    private Integer variedadId;

    @NotBlank(message = "El nombre de la etapa es obligatorio")
    private String nombreEtapa;

    @NotBlank(message = "La fase fisiológica es obligatoria")
    private String faseFisiologica; // ESTRES_NECESARIO | ENERGIA_BALANCE

    private String descripcion;

    private String recomendacionesRiego;

    private String imagenUrl;

    private String recomendacionesGenerales;

    private String erroresComunes;

    @Min(value = 1, message = "El orden inicia en 1")
    private Integer orden;

    @Min(value = 1, message = "La duración debe ser al menos 1 día")
    private Integer diasDuracion;
}
