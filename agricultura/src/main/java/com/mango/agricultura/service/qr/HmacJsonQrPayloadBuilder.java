package com.mango.agricultura.service.qr;

import com.mango.agricultura.config.PagoProperties;
import com.mango.agricultura.model.Pago;
import com.mango.agricultura.model.Pedido;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.StringJoiner;

/**
 * QR dinámico por defecto: JSON compacto + firma HMAC-SHA256.
 *
 * Contenido (BR-P06): referencia única, pedidoId, monto, moneda, expiración y
 * firma. Sin datos personales (ni email, ni teléfono, ni documento).
 */
@Component
@ConditionalOnProperty(name = "app.pago.qr.builder", havingValue = "HMAC_JSON", matchIfMissing = true)
@RequiredArgsConstructor
public class HmacJsonQrPayloadBuilder implements QrPayloadBuilder {

    private final PagoProperties pagoProperties;

    @Override
    public String construir(Pedido pedido, Pago pago) {
        String payloadSinFirma = json(pedido, pago);
        String firma = firmar(payloadSinFirma);
        return payloadSinFirma.substring(0, payloadSinFirma.length() - 1)
                + ",\"firma\":\"" + firma + "\"}";
    }

    private String json(Pedido pedido, Pago pago) {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("ref", pago.getReferenciaQr());
        datos.put("pedidoId", String.valueOf(pedido.getId()));
        datos.put("monto", pago.getMontoEsperado().toPlainString());
        datos.put("moneda", pago.getMoneda());
        datos.put("expiraEn", pago.getQrExpiraEn().toString());

        StringJoiner joiner = new StringJoiner(",", "{", "}");
        datos.forEach((k, v) -> joiner.add("\"" + k + "\":\"" + escapar(v) + "\""));
        return joiner.toString();
    }

    private String firmar(String contenido) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                    pagoProperties.getQr().getSecret().getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"));
            byte[] firma = mac.doFinal(contenido.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(firma);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo firmar el payload del QR", ex);
        }
    }

    private String escapar(String valor) {
        return valor.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    @Override
    public String nombre() {
        return "HMAC_JSON";
    }
}
