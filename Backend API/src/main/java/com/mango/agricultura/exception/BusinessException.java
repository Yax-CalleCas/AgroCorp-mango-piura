package com.mango.agricultura.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Excepción base para errores de negocio controlados.
 * Lleva el estado HTTP que debe devolver el controlador y, opcionalmente,
 * datos estructurados para que el frontend pueda reaccionar.
 */
@Getter
public class BusinessException extends RuntimeException {

    private final HttpStatus status;
    private final String motivo;

    public BusinessException(String message, HttpStatus status) {
        this(message, status, null);
    }

    public BusinessException(String message, HttpStatus status, String motivo) {
        super(message);
        this.status = status;
        this.motivo = motivo;
    }

    public BusinessException(String message) {
        this(message, HttpStatus.BAD_REQUEST, null);
    }
}
