package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Resumen estadístico para el panel de administración.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardDto {

    private long totalUsuarios;
    private long totalProductos;
    private long totalPedidos;
    private long pedidosPendientes;
    private BigDecimal ventasTotales;
    private Double promedioCalificaciones;

    /** Pedidos agrupados por estado: PENDIENTE, PAGADO, ENVIADO... */
    private Map<String, Long> pedidosPorEstado;

    /** Stock por debajo del mínimo configurado. */
    private long productosStockBajo;
}
