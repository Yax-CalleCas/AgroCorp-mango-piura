package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Ficha completa de una variedad de mango, con perfil sensorial y origen.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VariedadMangoDto {
    private Integer id;
    private String nombre;
    private String descripcion;
    private String imagenPerfil;
    private String caracteristicasClimaticas;
    private String origen;
    private String temporada;
    private Integer dulzor;
    private Integer acidez;
    private Integer fibra;
    private Integer aroma;
    private Integer totalEtapas;
}
