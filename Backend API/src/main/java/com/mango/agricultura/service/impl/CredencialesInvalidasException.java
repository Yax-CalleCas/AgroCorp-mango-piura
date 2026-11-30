package com.mango.agricultura.service.impl;

import com.mango.agricultura.exception.BusinessException;
import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Fallo de credenciales con el número de intentos restantes (BR-A03).
 * GlobalExceptionHandler lo convierte en 401 con {@code intentosRestantes}.
 * El mensaje es siempre el mismo exista o no el correo (BR-A08).
 */
@Getter
public class CredencialesInvalidasException extends BusinessException {

    private final int intentosRestantes;

    public CredencialesInvalidasException(String mensaje, int intentosRestantes) {
        super(mensaje, HttpStatus.UNAUTHORIZED, "CREDENCIALES_INVALIDAS");
        this.intentosRestantes = intentosRestantes;
    }
}
