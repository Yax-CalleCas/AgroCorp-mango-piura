package com.mango.agricultura.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Aprobación manual de un pago por un ADMIN/CAJERO tras ver el abono real.
 * El monto recibido se compara contra el total con BigDecimal.compareTo.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AprobarPagoRequestDto {

    private String codigoOperacion;

    @NotNull(message = "El monto recibido es obligatorio")
    @DecimalMin(value = "0.01", message = "El monto recibido debe ser mayor a cero")
    private BigDecimal montoRecibido;

    private String observacion;
}
