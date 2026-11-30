package com.mango.agricultura.service.payment;

import java.math.BigDecimal;

/**
 * Puerto de salida hacia una pasarela de pagos.
 * Permite sustituir la implementación simulada por Culqi, Mercado Pago, etc.
 * sin modificar la lógica de pedidos.
 */
public interface PaymentGateway {

    /**
     * Registra una intención de cobro.
     *
     * @param pedidoId       identificador del pedido
     * @param monto          importe a cobrar
     * @param metodoPago     YAPE, PLIN, TRANSFERENCIA, PAGO_EFECTIVO, TARJETA
     * @return resultado con el código de operación generado
     */
    PaymentResult crearIntencionPago(Integer pedidoId, BigDecimal monto, String metodoPago);

    /**
     * Confirma la operación ante la pasarela.
     */
    PaymentResult confirmarPago(String codigoOperacion);

    record PaymentResult(boolean exitoso, String codigoOperacion, String mensaje) {
    }
}
