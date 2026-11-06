package com.mango.agricultura.service.payment;

import com.mango.agricultura.config.PagoProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Proveedor de producción basado en el webhook del banco.
 *
 * La evidencia llega por POST /api/pagos/webhook, firmado con HMAC y validado
 * por WebhookFirmaService; después PagoService.confirmarDesdeWebhook aplica la
 * regla única. Este proveedor NO consulta al banco en línea: si no hay webhook
 * para la referencia, el pago queda EN_VERIFICACION (fail-closed).
 *
 * Se activa con app.pago.verificacion.proveedor=BANK_WEBHOOK.
 */
@Component
@ConditionalOnProperty(name = "app.pago.verificacion.proveedor", havingValue = "BANK_WEBHOOK")
@RequiredArgsConstructor
@Slf4j
public class BankWebhookProvider implements PaymentVerificationProvider {

    private final PagoProperties pagoProperties;

    @Override
    public ResultadoVerificacion verificar(SolicitudVerificacion solicitud) {
        log.warn("Verificación bancaria solicitada sin webhook para referencia {}. "
                + "El pago queda en verificación.", solicitud.referenciaQr());
        return ResultadoVerificacion.pendiente(
                "No se ha recibido la confirmación firmada del banco. "
                        + "El pago queda en verificación.");
    }

    @Override
    public String nombre() {
        return "BANK_WEBHOOK";
    }
}
