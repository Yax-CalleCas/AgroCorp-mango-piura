package com.mango.agricultura.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Solicitud de intención de pago. El cliente SOLO elige la modalidad:
 * el monto lo calcula el servidor desde pedido.total (BR-P02).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PagoIntencionRequestDto {

    @NotBlank(message = "La modalidad de pago es obligatoria")
    private String modalidadPago;

    /** BANCO | YAPE | PLIN | CAJA. Opcional; por defecto BANCO. */
    private String proveedor;
}
