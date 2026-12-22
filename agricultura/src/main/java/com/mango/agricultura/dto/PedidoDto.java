package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PedidoDto {
    private Integer id;
    private Integer clienteId;
    private String nombreCliente;
    private LocalDateTime fechaCreacion;
    private String estadoPedido;
    private BigDecimal subtotal;
    private BigDecimal igv;
    private BigDecimal total;
    private List<DetallePedidoDto> detalles;

    /** Modalidad de pago elegida (null hasta que el cliente elige). */
    private String modalidadPago;

    /** BR-P21: vencimiento del pedido impago. */
    private LocalDateTime expiraEn;

    // --- N10: entrega y comprobante ---
    private String modoEntrega;
    private String direccionEntrega;
    private BigDecimal costoEnvio;
    private String tipoComprobante;
    private String documentoReceptor;
    private String razonSocial;
    private LocalDateTime canceladoEn;

    /** Pago activo (último intento), o null si no hay ninguno. */
    private PagoDto pago;
}
