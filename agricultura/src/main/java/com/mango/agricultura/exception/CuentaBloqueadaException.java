package com.mango.agricultura.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

/**
 * Bloqueo de cuenta o rate limit por IP (BR-A02/A14).
 * Se traduce a HTTP 429 con Retry-After y los campos exigidos.
 */
@Getter
public class CuentaBloqueadaException extends BusinessException {

    private final long reintentarEnSegundos;
    private final LocalDateTime bloqueadoHasta;
    private final int nivel;
    private final String motivo;

    public CuentaBloqueadaException(long reintentarEnSegundos, LocalDateTime bloqueadoHasta,
                                    int nivel, String motivo) {
        super("Cuenta bloqueada temporalmente. Intenta de nuevo en "
                + reintentarEnSegundos + " segundos.", HttpStatus.TOO_MANY_REQUESTS, motivo);
        this.reintentarEnSegundos = Math.max(1, reintentarEnSegundos);
        this.bloqueadoHasta = bloqueadoHasta;
        this.nivel = nivel;
        this.motivo = motivo;
    }

    public static CuentaBloqueadaException porIp(long segundos) {
        return new CuentaBloqueadaException(segundos, LocalDateTime.now().plusSeconds(segundos),
                0, "RATE_LIMIT_IP");
    }
}
