package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Confirmación de cobro en caja para un pedido con modalidad PAGO_EN_TIENDA.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConfirmarTiendaRequestDto {
    private String observacion;
}
