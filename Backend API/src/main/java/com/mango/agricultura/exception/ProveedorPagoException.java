package com.mango.agricultura.exception;

import org.springframework.http.HttpStatus;

/**
 * El proveedor reportó un estado ambiguo. Se devuelve 502 pero el pago NO se
 * aprueba (fail-closed, BR-P19).
 */
public class ProveedorPagoException extends BusinessException {

    public ProveedorPagoException(String mensaje) {
        super(mensaje, HttpStatus.BAD_GATEWAY, "PROVEEDOR_ERROR");
    }
}
