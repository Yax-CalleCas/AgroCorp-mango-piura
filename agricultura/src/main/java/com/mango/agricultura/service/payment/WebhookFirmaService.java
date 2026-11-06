package com.mango.agricultura.service.payment;

import com.mango.agricultura.config.PagoProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Validación HMAC-SHA256 del webhook bancario. Siempre disponible, con
 * independencia del proveedor de verificación configurado.
 *
 * Sin firma válida no se procesa nada: 403 y cero efectos laterales.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookFirmaService {

    private final PagoProperties pagoProperties;

    public boolean firmaValida(String cuerpoCrudo, String firmaRecibida) {
        String secreto = pagoProperties.getWebhook().getSecret();

        if (secreto == null || secreto.isBlank()) {
            log.error("PAYMENT_WEBHOOK_SECRET no configurado: se rechaza el webhook");
            return false;
        }
        if (cuerpoCrudo == null || firmaRecibida == null || firmaRecibida.isBlank()) {
            return false;
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secreto.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] esperado = mac.doFinal(cuerpoCrudo.getBytes(StandardCharsets.UTF_8));
            byte[] recibido = HexFormat.of().parseHex(firmaRecibida.trim());
            return MessageDigest.isEqual(esperado, recibido);
        } catch (Exception ex) {
            log.warn("Firma de webhook mal formada: {}", ex.getMessage());
            return false;
        }
    }
}
