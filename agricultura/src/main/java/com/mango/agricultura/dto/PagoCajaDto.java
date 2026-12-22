package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Fila de la cola de caja (S4/F1): pago en tienda PENDIENTE de un pedido
 * PENDIENTE, listo para que ADMIN o CAJERO confirme el cobro.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PagoCajaDto {
    private Integer pagoId;
    private Integer pedidoId;
    private String clienteNombre;
    private String clienteEmail;
    private String estadoPago;
    private String metodoPago;
    private BigDecimal total;
    private BigDecimal montoEsperado;
    private LocalDateTime fechaPago;
    private LocalDateTime expiraEn;
    private String modoEntrega;
    private String direccionEntrega;
    private String tipoComprobante;
    private String documentoReceptor;
    private String razonSocial;
}
