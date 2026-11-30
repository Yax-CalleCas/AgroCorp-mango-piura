package com.mango.agricultura.service.payment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Conciliación manual (comportamiento por defecto).
 *
 * IMPORTANTE: NO simula una verificación bancaria. Cuando el cliente declara
 * el pago, el pago queda EN_VERIFICACION y un ADMIN/CAJERO lo aprueba o
 * rechaza viendo el abono real en la cuenta del comercio.
 *
 * Este proveedor nunca devuelve APROBADO.
 */
@Component
@ConditionalOnProperty(name = "app.pago.verificacion.proveedor", havingValue = "MANUAL", matchIfMissing = true)
@Slf4j
public class ManualReconciliationProvider implements PaymentVerificationProvider {

    @Override
    public ResultadoVerificacion verificar(SolicitudVerificacion solicitud) {
        log.info("Pago {} del pedido {} queda en verificación manual (referencia {}).",
                solicitud.pagoId(), solicitud.pedidoId(), solicitud.referenciaQr());

        return ResultadoVerificacion.pendiente(
                "El pago fue declarado y está pendiente de conciliación manual. "
                        + "Un administrador verificará el abono antes de aprobarlo.");
    }

    @Override
    public String nombre() {
        return "MANUAL";
    }
}
