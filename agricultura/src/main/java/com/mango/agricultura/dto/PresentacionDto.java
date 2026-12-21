package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Presentación comercial expuesta al catálogo (solo lectura).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PresentacionDto {

    private Integer id;
    /** Ej. "Saco 50 kg", "Frasco 250 ml", "Sobre 100 g". */
    private String nombre;
    /** Unidades base que contiene (kg, L...). */
    private BigDecimal factorBase;
    /** Precio de esta presentación. */
    private BigDecimal precio;
    /** Unidad base del producto: KG, L... */
    private String unidadBase;
    /** Empaque comercial derivado del nombre: Saco, Bolsa, Frasco, Sobre... */
    private String empaque;
    /** Presentaciones completas que el stock actual permite comprar. */
    private Integer disponibles;
}
