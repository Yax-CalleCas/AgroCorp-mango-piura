package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DetallePedidoDto {
    private Integer id;
    private Integer productoId;
    private String nombreProducto;
    private Integer cantidad;
    private BigDecimal precioUnitario;
    private BigDecimal subtotal;

    /** BR-P22: snapshot que no cambia si el producto se edita después. */
    private String unidadMedidaSnapshot;
    private String presentacionSnapshot;
    private BigDecimal unidadesPorPresentacion;
    private BigDecimal cantidadUnidadBase;
}
