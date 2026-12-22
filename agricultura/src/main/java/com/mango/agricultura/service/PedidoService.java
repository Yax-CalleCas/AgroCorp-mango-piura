package com.mango.agricultura.service;

import com.mango.agricultura.dto.PagoDto;
import com.mango.agricultura.dto.PagoRequestDto;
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

    /**
     * @deprecated usar {@code PagoService.crearIntencion}.
     * Se conserva como wrapper hasta que los clientes migren (sección 11).
     */
    @Deprecated(since = "2026-11", forRemoval = false)
    PagoDto registrarPago(Integer pedidoId, PagoRequestDto request);

    /**
     * @deprecated usar {@code PagoService.confirmarDeclaracion}.
     */
    @Deprecated(since = "2026-11", forRemoval = false)
    PagoDto confirmarPago(Integer pedidoId, String codigoOperacion);
}
