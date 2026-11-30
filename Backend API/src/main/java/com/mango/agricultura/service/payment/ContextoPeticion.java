package com.mango.agricultura.service.payment;

/**
 * Contexto de la petición para la auditoría de pagos (BR-P18).
 * IP y user-agent son datos técnicos; nunca se incluyen datos personales.
 */
public record ContextoPeticion(
        Integer actorId,
        String actorRol,
        String ip,
        String userAgent) {

    public static ContextoPeticion sistema() {
        return new ContextoPeticion(null, "SISTEMA", null, null);
    }
}
