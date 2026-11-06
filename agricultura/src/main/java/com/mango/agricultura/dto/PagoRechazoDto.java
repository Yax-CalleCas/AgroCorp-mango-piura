package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Cuerpo del 409 cuando el pago no se puede aplicar (BR-P13).
 * El cliente muestra el monto exacto que debe transferir.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PagoRechazoDto {
    private int status;
    private String motivo;
    private String mensaje;
    private BigDecimal montoEsperado;
    private BigDecimal montoRecibido;
    private String moneda;
    private Integer pedidoId;
    private String accionSugerida;
}
