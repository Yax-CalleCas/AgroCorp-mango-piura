package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Mensaje retenido en una dead letter queue (BR-M12).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DlqMensajeDto {
    private String id;
    private String cola;
    private String routingKey;
    private String eventType;
    private String motivo;
    private LocalDateTime recibidoEn;
    private String payload;
}
