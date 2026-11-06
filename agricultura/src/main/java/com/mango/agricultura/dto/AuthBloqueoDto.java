package com.mango.agricultura.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Respuesta de login.
 *
 * En un fallo de credenciales devuelve {@code intentosRestantes} (BR-A03) sin
 * revelar si el correo existe (BR-A08: mismo cuerpo siempre). En un bloqueo,
 * el 429 lo construye GlobalExceptionHandler con ErrorResponseDto y este mismo
 * bloque de campos de bloqueo.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthBloqueoDto {
    private Integer intentosRestantes;
    private Long reintentarEnSegundos;
    private LocalDateTime bloqueadoHasta;
    private Integer nivel;
    private String motivo;
}
