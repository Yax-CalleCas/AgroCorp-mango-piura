package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Intención de pago creada. Para TRANSFERENCIA_QR incluye el bloque qr;
 * para PAGO_EN_TIENDA incluye instrucciones.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PagoIntencionResponseDto {
    private Integer pagoId;
    private String modalidadPago;
    private String estadoPago;
    private BigDecimal montoEsperado;
    private String moneda;
    private String instrucciones;
    private QrDto qr;
    private PedidoResumenDto pedido;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class QrDto {
        private String imagenBase64;
        private String payload;
        private String referencia;
        private LocalDateTime expiraEn;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class PedidoResumenDto {
        private Integer id;
        private String estadoPedido;
        private BigDecimal subtotal;
        private BigDecimal igv;
        private BigDecimal total;
    }
}
