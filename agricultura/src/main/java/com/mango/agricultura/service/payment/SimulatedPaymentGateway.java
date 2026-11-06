package com.mango.agricultura.service.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Pasarela simulada para desarrollo: genera códigos de operación locales.
 * Reemplazar por un adaptador real cuando se integre el proveedor de pagos.
 */
@Component
@Slf4j
public class SimulatedPaymentGateway implements PaymentGateway {

    @Override
    public PaymentResult crearIntencionPago(Integer pedidoId, BigDecimal monto, String metodoPago) {
        String codigo = "SIM-" + metodoPago.toUpperCase() + "-" + pedidoId + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.info("Intención de pago simulada creada: pedido={}, monto={}, codigo={}",
                pedidoId, monto, codigo);
        return new PaymentResult(true, codigo, "Intención de pago registrada");
    }

    @Override
    public PaymentResult confirmarPago(String codigoOperacion) {
        return new PaymentResult(true, codigoOperacion, "Pago confirmado (simulado)");
    }
}
