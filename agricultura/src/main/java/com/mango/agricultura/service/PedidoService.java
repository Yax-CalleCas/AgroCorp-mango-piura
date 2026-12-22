package com.mango.agricultura.service;

import com.mango.agricultura.dto.PedidoDto;
import com.mango.agricultura.dto.PedidoRequestDto;

import java.util.List;

/**
 * Registro transaccional de pedidos, control de stock y pagos.
 */
public interface PedidoService {

    PedidoDto registrar(PedidoRequestDto request);

    List<PedidoDto> listar();

    PedidoDto obtenerPorId(Integer id);

    PedidoDto cambiarEstado(Integer id, String nuevoEstado);

    /**
     * N1: cancela un pedido impago vencido sin usuario autenticado (job de
     * expiración). Corre en su propia transacción y sin control de propietario.
     * Devuelve null si el pedido ya no requiere cancelación.
     */
    PedidoDto cancelarPorSistema(Integer id);
}
