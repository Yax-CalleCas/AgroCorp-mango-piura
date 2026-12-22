package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Producto químico o insumo agrícola expuesto al frontend.
 * Incluye categoría, composición y presentación para las fichas técnicas.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductoQuimicoDto {
    private Integer id;
    private String nombre;
    private String tipo;
    private String categoria;
    private String composicion;
    private String presentacion;
    /** Tamaño legible de la presentación, ej. "50 kg", "100 g", "1 L"; null si no aplica. */
    private String tamanioPresentacion;
    /** Tipo de empaque principal, ej. "Bolsa", "Litro", "Frasco"; null si no aplica. */
    private String presentacionPrincipal;
    private String unidadMedida;
    private String dosisRecomendada;
    private String etapaFisiologicaIdeal;
    private String descripcion;
    private BigDecimal precio;

    /** Stock en unidad base (decimal: 2.5 L es válido). */
    private BigDecimal stock;

    private BigDecimal unidadesPorPresentacion;
    private Boolean activo;
    private String imagenUrl;

    // Bloque 4: ficha técnica y datos regulatorios
    private String ingredienteActivo;
    private String registroSenasa;
    private String categoriaToxica;
    private Integer periodoCarenciaDias;
    private String fichaTecnicaUrl;
    private String hojaSeguridadUrl;
    private String tipoAplicacion;

    /** Presentaciones comerciales con precio y disponibilidad calculada. */
    private List<PresentacionDto> presentaciones;

    // IDs y nombres relacionados para los filtros del catálogo
    private List<Integer> plagasIds;
    private List<String> plagasNombres;
    private List<Integer> etapasIds;
    private List<String> etapasNombres;
}
