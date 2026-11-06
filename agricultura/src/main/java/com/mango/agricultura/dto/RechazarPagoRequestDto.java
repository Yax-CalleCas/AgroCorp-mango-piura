package com.mango.agricultura.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Rechazo manual de un pago por un ADMIN. El motivo se normaliza contra la
 * lista de MotivoRechazo.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RechazarPagoRequestDto {

    @NotBlank(message = "El motivo del rechazo es obligatorio")
    private String motivo;

    private String observacion;
}
