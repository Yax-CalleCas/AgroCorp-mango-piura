package com.mango.agricultura.service.messaging;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Envelope obligatorio de todos los mensajes RabbitMQ (BR-M08):
 * { messageId, type, version, occurredAt, correlationId, aggregateId, payload }
 *
 * Regla BR-M10: el payload solo contiene IDs, montos, estados y motivos.
 * Nunca tokens, contraseñas, documentos ni datos de tarjeta.
 */
public record EventoEnvelope(
        String messageId,
        String type,
        int version,
        Instant occurredAt,
        String correlationId,
        String aggregateId,
        Map<String, Object> payload) {

    public static final int VERSION_ACTUAL = 1;

    public static EventoEnvelope crear(String tipo, String aggregateId,
                                       String correlationId, Map<String, Object> payload) {
        return new EventoEnvelope(
                UUID.randomUUID().toString(),
                tipo,
                VERSION_ACTUAL,
                Instant.now(),
                correlationId != null && !correlationId.isBlank()
                        ? correlationId : UUID.randomUUID().toString(),
                aggregateId,
                payload);
    }

    /** Routing keys permitidas (BR-M02). */
    public static final class Tipo {
        public static final String PAGO_INTENCION_CREADA = "pago.intencion_creada";
        public static final String PAGO_COMPROBANTE_DECLARADO = "pago.comprobante_declarado";
        public static final String PAGO_COMPLETADO = "pago.completado";
        public static final String PAGO_RECHAZADO = "pago.rechazado";
        public static final String PAGO_EXPIRADO = "pago.expirado";
        public static final String PAGO_REEMBOLSADO = "pago.reembolsado";
        public static final String PEDIDO_CANCELADO = "pedido.cancelado";
        public static final String INVENTARIO_STOCK_BAJO = "inventario.stock_bajo";
        public static final String AUTH_LOGIN_FALLIDO = "auth.login_fallido";
        public static final String AUTH_CUENTA_BLOQUEADA = "auth.cuenta_bloqueada";
        public static final String AUTH_CUENTA_DESBLOQUEADA = "auth.cuenta_desbloqueada";
        public static final String NOTIFICACION_ENVIAR = "notificacion.enviar";

        private Tipo() {
        }
    }
}
