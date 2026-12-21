package com.mango.agricultura.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Alta o edición de una presentación comercial de un insumo.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PresentacionRequestDto {

    @NotBlank(message = "El nombre de la presentación es obligatorio")
    @Size(max = 60, message = "El nombre de la presentación no puede superar 60 caracteres")
    private String nombre;

    /** Unidades base que contiene la presentación (ej. 50 kg, 0.25 L). */
    @NotNull(message = "El factor de la presentación es obligatorio")
    @DecimalMin(value = "0.001", message = "El factor debe ser al menos 0.001")
    @DecimalMax(value = "999999999.999", message = "El factor es demasiado grande")
    @Digits(integer = 9, fraction = 3, message = "El factor admite como máximo 3 decimales")
    private BigDecimal factorBase;

    @NotNull(message = "El precio de la presentación es obligatorio")
    @DecimalMin(value = "0.00", message = "El precio no puede ser negativo")
    @DecimalMax(value = "99999999.99", message = "El precio no puede superar 99,999,999.99")
    @Digits(integer = 8, fraction = 2, message = "El precio admite como máximo 2 decimales")
    private BigDecimal precio;

    private Integer orden;
}
