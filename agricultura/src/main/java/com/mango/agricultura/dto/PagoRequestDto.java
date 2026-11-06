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
 * Contrato antigua de registro de pago. Se conserva como wrapper @Deprecated
 * (sección 11 del contrato). El monto recibido del cliente no se usa para
 * aprobar: solo se registra como declaración.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PagoRequestDto {

    @NotBlank(message = "El método de pago es obligatorio")
    private String metodoPago;

    @NotNull(message = "El monto es obligatorio")
    @DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
    private BigDecimal monto;

    private String codigoOperacion;

    private String referenciaQr;
}
