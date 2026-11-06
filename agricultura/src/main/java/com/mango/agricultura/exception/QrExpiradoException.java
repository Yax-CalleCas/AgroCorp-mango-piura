package com.mango.agricultura.exception;

import org.springframework.http.HttpStatus;

/**
 * QR vencido: HTTP 410 (BR-P07).
 */
public class QrExpiradoException extends BusinessException {

    public QrExpiradoException(String mensaje) {
        super(mensaje, HttpStatus.GONE, "QR_EXPIRADO");
    }
}
