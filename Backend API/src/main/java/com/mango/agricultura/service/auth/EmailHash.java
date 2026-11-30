package com.mango.agricultura.service.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Hash de email para auditoría (BR-A12): nunca se guarda el correo en claro en
 * intento_login ni se publica en RabbitMQ.
 */
public final class EmailHash {

    private EmailHash() {
    }

    public static String de(String email) {
        if (email == null) {
            return null;
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(email.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo hashear el email", ex);
        }
    }
}
