package com.mango.agricultura.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Desbloqueo manual de una cuenta por un ADMIN (BR-A13).
 * Se exige motivo para la auditoría.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DesbloqueoRequestDto {

    @NotBlank(message = "El motivo del desbloqueo es obligatorio")
    private String motivo;
}
