package com.mango.agricultura.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Alta o edición de una plaga/enfermedad (uso administrativo).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlagaRequestDto {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100)
    private String nombre;

    @NotBlank(message = "El tipo es obligatorio")
    private String tipo; // Plaga, Enfermedad, Carencia Nutricional

    private String sintomasDescripcion;

    private String imagenReferencia;

    private String nivelRiesgo; // BAJO, MEDIO, ALTO
}
