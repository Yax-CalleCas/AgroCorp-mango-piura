package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Plaga, enfermedad o carencia nutricional del cultivo.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlagaEnfermedadDto {
    private Integer id;
    private String nombre;
    private String tipo; // Plaga, Enfermedad, Carencia Nutricional
    private String sintomasDescripcion;
    private String imagenReferencia;
    private String nivelRiesgo; // BAJO, MEDIO, ALTO
}
