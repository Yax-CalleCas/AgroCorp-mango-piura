package com.mango.agricultura.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * H09: el código de operación duplicado debe ser un 409 de negocio.
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("Violación del índice único de codigo_operacion → 409 CODIGO_DUPLICADO")
    void codigoOperacionDuplicado() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "ERROR: duplicate key value violates unique constraint "
                        + "\"uk_pago_codigo_operacion_ci\"");

        ResponseEntity<ErrorResponseDto> respuesta = handler.handleIntegrity(ex, request());

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(respuesta.getBody()).isNotNull();
        assertThat(respuesta.getBody().getMotivo()).isEqualTo("CODIGO_DUPLICADO");
        assertThat(respuesta.getBody().getMessage())
                .isEqualTo("El código de operación ya fue registrado en otro pago.");
    }

    @Test
    @DisplayName("Otra restricción de integridad conserva el 409 genérico")
    void otraRestriccionGenerica() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "ERROR: duplicate key value violates unique constraint \"uk_presentacion_producto_nombre\"");

        ResponseEntity<ErrorResponseDto> respuesta = handler.handleIntegrity(ex, request());

        assertThat(respuesta.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(respuesta.getBody()).isNotNull();
        assertThat(respuesta.getBody().getMotivo()).isEqualTo("CONFLICTO_DATOS");
    }

    private HttpServletRequest request() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/pedidos/1/pago/confirmar");
        when(request.getMethod()).thenReturn("POST");
        return request;
    }
}
