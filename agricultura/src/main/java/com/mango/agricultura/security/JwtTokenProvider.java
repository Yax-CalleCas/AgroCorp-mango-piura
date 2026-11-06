package com.mango.agricultura.security;

import com.mango.agricultura.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Genera y valida los tokens JWT firmados con HMAC-SHA256.
 *
 * Claims emitidos:
 *  - sub: email del usuario
 *  - uid: id del usuario
 *  - rol: nombre del rol (CLIENTE, ADMIN...)
 */
@Component
public class JwtTokenProvider {

    private static final String CLAIM_UID = "uid";
    private static final String CLAIM_ROL = "rol";

    private final SecretKey secretKey;
    private final long expirationMs;

    public JwtTokenProvider(JwtProperties properties) {
        byte[] secret = properties.getSecret().getBytes(StandardCharsets.UTF_8);
        if (secret.length < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret debe tener al menos 32 caracteres (256 bits) para HS256");
        }
        this.secretKey = Keys.hmacShaKeyFor(secret);
        this.expirationMs = properties.getExpirationMs();
    }

    public String generarToken(UsuarioPrincipal principal) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(principal.getUsername())
                .claim(CLAIM_UID, principal.getId())
                .claim(CLAIM_ROL, principal.getRol())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    public Claims parsearClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String obtenerEmail(String token) {
        return parsearClaims(token).getSubject();
    }

    public Integer obtenerUsuarioId(String token) {
        Number uid = parsearClaims(token).get(CLAIM_UID, Number.class);
        return uid != null ? uid.intValue() : null;
    }

    public String obtenerRol(String token) {
        return parsearClaims(token).get(CLAIM_ROL, String.class);
    }

    /** Devuelve true si la firma es válida y el token no ha expirado. */
    public boolean esValido(String token) {
        try {
            parsearClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public long getExpirationMs() {
        return expirationMs;
    }
}
