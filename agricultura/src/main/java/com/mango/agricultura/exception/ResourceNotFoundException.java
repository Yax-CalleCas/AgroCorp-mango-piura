package com.mango.agricultura.exception;

import org.springframework.http.HttpStatus;

/**
 * Se lanza cuando un recurso solicitado no existe. Devuelve 404.
 */
public class ResourceNotFoundException extends BusinessException {

    public ResourceNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND);
    }

    public ResourceNotFoundException(String recurso, Object id) {
        this(recurso + " no encontrado con id: " + id);
    }
}
