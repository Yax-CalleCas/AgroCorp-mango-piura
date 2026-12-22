package com.mango.agricultura.controller;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.mango.agricultura.dto.PagoDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.exception.PagoRechazadoException;
import com.mango.agricultura.service.payment.PagoService;
import com.mango.agricultura.service.payment.WebhookFirmaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Webhook del banco (producción).
 *
 * Contrato mínimo:
 *   POST /api/pagos/webhook
 *   X-Signature: <HMAC-SHA256 hex del cuerpo crudo>
 *   body: { "referencia": "QR-...", "transactionId": "...",
 *           "monto": 258.00, "moneda": "PEN" }
 *
 * La firma es OBLIGATORIA; si no coincide se devuelve 403 y no se toca nada.
 * Es idempotente por transactionId.
 */
@RestController
@RequestMapping("/api/pagos")
@RequiredArgsConstructor
@Slf4j
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
        name = "app.pago.verificacion.proveedor", havingValue = "BANK_WEBHOOK")
public class WebhookController {

    private final PagoService pagoService;
    private final ObjectMapper objectMapper;
    private final WebhookFirmaService firmaService;

    @PostMapping("/webhook")
    public ResponseEntity<Map<String, Object>> webhook(
            @RequestBody String cuerpo,
            @RequestHeader(value = "X-Signature", required = false) String firma) {

        if (!firmaService.firmaValida(cuerpo, firma)) {
            log.warn("Webhook rechazado por firma inválida o ausente");
            throw new BusinessException("La firma del webhook no es válida",
                    HttpStatus.FORBIDDEN, "FIRMA_INVALIDA");
        }

        JsonNode json;
        try {
            json = objectMapper.readTree(cuerpo);
        } catch (Exception ex) {
            throw new BusinessException("El cuerpo del webhook no es JSON válido",
                    HttpStatus.BAD_REQUEST, "CUERPO_INVALIDO");
        }

        String transactionId = texto(json, "transactionId");
        String referencia = texto(json, "referencia");
        String moneda = texto(json, "moneda");
        BigDecimal monto = json.hasNonNull("monto") ? json.get("monto").decimalValue() : null;

        if (referencia == null || transactionId == null || monto == null) {
            throw new BusinessException("El webhook no incluye referencia, transactionId o monto",
                    HttpStatus.BAD_REQUEST, "WEBHOOK_INCOMPLETO");
        }

        PagoDto pago = pagoService.confirmarDesdeWebhook(referencia, transactionId, monto, moneda);

        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("status", 200);
        respuesta.put("pagoId", pago.getId());
        respuesta.put("estadoPago", pago.getEstadoPago());
        respuesta.put("transactionId", transactionId);
        return ResponseEntity.ok(respuesta);
    }

    private String texto(JsonNode json, String campo) {
        return json.hasNonNull(campo) ? json.get(campo).asText() : null;
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(PagoRechazadoException.class)
    public ResponseEntity<Map<String, Object>> rechazo(PagoRechazadoException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", 409);
        body.put("motivo", ex.getMotivo());
        body.put("mensaje", ex.getMessage());
        body.put("montoEsperado", ex.getMontoEsperado());
        body.put("montoRecibido", ex.getMontoRecibido());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }
}
