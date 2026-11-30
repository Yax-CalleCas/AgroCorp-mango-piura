package com.mango.agricultura.exception;

import org.springframework.http.HttpStatus;

/**
 * El proveedor de pagos no pudo verificar la operación. Fail-closed:
 * el pago queda EN_VERIFICACION y un humano concilia (BR-P19).
 * HTTP 422: la petición es válida pero no se pudo verificar.
 */
public class NoVerificableException extends BusinessException {

    public NoVerificableException(String mensaje) {
        super(mensaje, HttpStatus.UNPROCESSABLE_ENTITY, "NO_VERIFICABLE");
    }
}
