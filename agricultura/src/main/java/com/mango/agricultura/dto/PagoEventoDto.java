package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Evento de auditoría de pago expuesto en la API.
 * No incluye IP ni user-agent completos para el cliente final.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PagoEventoDto {
    private Long id;
    private Integer pagoId;
    private String estadoAnterior;
    private String estadoNuevo;
    private BigDecimal monto;
    private String motivo;
    private Integer actorId;
    private String actorRol;
    private LocalDateTime creadoEn;
}
