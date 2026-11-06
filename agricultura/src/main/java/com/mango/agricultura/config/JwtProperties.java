package com.mango.agricultura.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración del token JWT (prefijo app.jwt).
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {

    /** Clave secreta HMAC; mínimo 32 caracteres. */
    private String secret = "cambia-esta-clave-secreta-de-desarrollo-de-32-caracteres";

    /** Vigencia del token en milisegundos (por defecto 24 horas). */
    private long expirationMs = 86_400_000L;
}
