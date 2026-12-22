package com.mango.agricultura.service.payment;

import com.mango.agricultura.dto.PagoDto;
import com.mango.agricultura.dto.PagoIntencionRequestDto;
import com.mango.agricultura.dto.PagoIntencionResponseDto;
import com.mango.agricultura.model.Pedido;

/**
 * Contrato de pagos con QR y conciliación.
 */
public interface PagoService {

    /** BR-P06..P08: crea (o regenera) la intención de pago de un pedido. */
    PagoIntencionResponseDto crearIntencion(Integer pedidoId, PagoIntencionRequestDto request);

    /** BR-P13/P14: el cliente declara que ya transfirió. */
    PagoDto confirmarDeclaracion(Integer pedidoId, com.mango.agricultura.dto.PagoConfirmarRequestDto request);

    /** Estado del pago con su historial de eventos visibles. */
    PagoDto obtenerEstado(Integer pedidoId);

    /** PNG del QR vigente (dueño o ADMIN). */
    byte[] obtenerQrPng(Integer pedidoId);

    /** Conciliación: ADMIN/CAJERO aprueba el abono real. */
    PagoDto aprobar(Integer pagoId, com.mango.agricultura.dto.AprobarPagoRequestDto request);

    /** Conciliación: ADMIN rechaza con motivo. */
    PagoDto rechazar(Integer pagoId, com.mango.agricultura.dto.RechazarPagoRequestDto request);

    /** BR-P12: caja confirma el cobro de un pedido PAGO_EN_TIENDA. */
    PagoDto confirmarCobroTienda(Integer pedidoId, com.mango.agricultura.dto.ConfirmarTiendaRequestDto request);

    /** BR-P17: reembolso por cancelación autorizada, idempotente. */
    void reembolsarPorCancelacion(Pedido pedido, ContextoPeticion contexto);

    /** N6/N2: true si el pedido tiene una transferencia esperando verificación. */
    boolean tienePagoEnVerificacion(Integer pedidoId);

    /** True si el comercio tiene datos reales para ofrecer TRANSFERENCIA_QR. */
    boolean transferenciaQrDisponible();

    /** Job: expira pagos cuyo QR venció sin declaración. */
    boolean expirarSiCorresponde(com.mango.agricultura.model.Pago pago);

    /** Wrapper @Deprecated del contrato anterior. */
    @Deprecated(since = "2026-11", forRemoval = false)
    PagoDto crearIntencionLegacy(Integer pedidoId, com.mango.agricultura.dto.PagoRequestDto request);

    /** Wrapper @Deprecated del contrato anterior. */
    @Deprecated(since = "2026-11", forRemoval = false)
    PagoDto confirmarLegacy(Integer pedidoId, String codigoOperacion);

    /** Webhook bancario idempotente por transactionId. */
    PagoDto confirmarDesdeWebhook(String referenciaQr, String transactionId,
                                  java.math.BigDecimal monto, String moneda);
}
