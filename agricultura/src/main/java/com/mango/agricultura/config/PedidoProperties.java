package com.mango.agricultura.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/**
 * Parámetros de negocio para el cálculo de pedidos (prefijo app.pedido).
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.pedido")
public class PedidoProperties {

    /** Tasa de IGV aplicada al subtotal (Perú: 0.18). */
    private BigDecimal igv = new BigDecimal("0.18");

    /** BR-P21: horas tras las cuales un pedido impago se cancela solo. */
    private long expiracionHoras = 24;

    /** N9: máximo de pedidos PENDIENTES que un cliente puede tener abiertos. */
    private int maxPendientesPorCliente = 3;

    /** BR-P07/N9: horas de vigencia de la reserva cuando se paga por QR. */
    private long expiracionQrHoras = 2;

    /** N10: costo de envío fijo cuando el modo de entrega es ENVIO. */
    private BigDecimal costoEnvio = new BigDecimal("15.00");
}
