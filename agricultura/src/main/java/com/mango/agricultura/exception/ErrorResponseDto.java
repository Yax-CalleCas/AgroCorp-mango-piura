package com.mango.agricultura.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Cuerpo de error uniforme para todas las respuestas fallidas de la API.
 *
 * Se conservan los campos originales y se añaden los nuevos al final para no
 * romper el frontend durante la migración (R3).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponseDto {

    private LocalDateTime timestamp;
    private int status;
    private String error;
    private String message;
    private String path;

    /** Errores de validación por campo: {"email": "formato inválido"}. */
    private Map<String, String> fieldErrors;

    // ---- Añadidos (no rompen el contrato anterior) ----

    /** Trazabilidad de la petición en logs y respuesta. */
    private String correlationId;

    /** Motivo de negocio normalizado (MONTO_NO_COINCIDE, BLOQUEO_TEMPORAL...). */
    private String motivo;

    // Rechazo de pago
    private java.math.BigDecimal montoEsperado;
    private java.math.BigDecimal montoRecibido;
    private String moneda;
    private Integer pedidoId;
    private String accionSugerida;

    // Bloqueo de cuenta
    private Long reintentarEnSegundos;
    private LocalDateTime bloqueadoHasta;
    private Integer nivel;
    private Integer intentosRestantes;
}
