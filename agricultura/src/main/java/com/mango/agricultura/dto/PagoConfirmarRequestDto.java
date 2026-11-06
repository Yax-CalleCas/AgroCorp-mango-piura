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
 * Declaración del cliente de que ya transfirió.
 * El monto declarado NUNCA fija el estado: solo se compara contra el total y,
 * si coincide, el pago pasa a EN_VERIFICACION para conciliación humana.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PagoConfirmarRequestDto {

    @NotBlank(message = "El código de operación es obligatorio")
    private String codigoOperacion;

    @NotNull(message = "El monto declarado es obligatorio")
    @DecimalMin(value = "0.01", message = "El monto declarado debe ser mayor a cero")
    private BigDecimal montoDeclarado;

    @NotBlank(message = "La referencia del QR es obligatoria")
    private String referenciaQr;
}
