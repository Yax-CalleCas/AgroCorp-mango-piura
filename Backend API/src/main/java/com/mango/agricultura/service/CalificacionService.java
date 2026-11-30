package com.mango.agricultura.service;

import com.mango.agricultura.dto.CalificacionDto;

import java.util.List;

/**
 * Calificaciones de pedidos entregados.
 */
public interface CalificacionService {

    /** Registra la calificación de un pedido entregado del propio cliente. */
    CalificacionDto registrar(Integer pedidoId, CalificacionDto request);

    /** Listado público de reseñas, opcionalmente filtrado por estrellas. */
    List<CalificacionDto> listar(Integer puntuacion);

    List<CalificacionDto> listarMias();

    Double promedioGeneral();

    void eliminar(Integer id);
}
