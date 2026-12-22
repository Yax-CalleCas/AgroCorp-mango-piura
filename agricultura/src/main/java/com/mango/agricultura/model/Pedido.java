package com.mango.agricultura.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Pedido de insumos.
 *
 * El estado solo cambia por transiciones validadas en el servicio; un pedido
 * nunca pasa a PAGADO sin un pago COMPLETADO (BR-P11).
 */
@Entity
@Table(name = "pedidos", indexes = {
        @Index(name = "idx_pedido_estado", columnList = "estado_pedido"),
        @Index(name = "idx_pedido_cliente", columnList = "cliente_id"),
        @Index(name = "idx_pedido_expira", columnList = "expira_en")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"cliente", "detalles", "pagos"})
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Usuario cliente;

    @CreationTimestamp
    @Column(name = "fecha_creacion", updatable = false)
    private LocalDateTime fechaCreacion;

    @Column(name = "estado_pedido", nullable = false, length = 30)
    @Builder.Default
    private String estadoPedido = "PENDIENTE";

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal igv;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    /** Modalidad de pago elegida al crear la intención (BR-P01). */
    @Column(name = "modalidad_pago", length = 30)
    private String modalidadPago;

    /** Momento en que el pedido impago deja de ser válido (BR-P21). */
    @Column(name = "expira_en")
    private LocalDateTime expiraEn;

    // --- N10: datos de entrega y comprobante ---

    /** RECOJO (en tienda) o ENVIO (a domicilio). */
    @Column(name = "modo_entrega", length = 20)
    private String modoEntrega;

    /** Dirección de entrega; obligatoria cuando modoEntrega = ENVIO. */
    @Column(name = "direccion_entrega", length = 255)
    private String direccionEntrega;

    /** Costo de envío calculado por el servidor (0 para RECOJO). */
    @Column(name = "costo_envio", precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal costoEnvio = BigDecimal.ZERO;

    /** BOLETA (DNI de 8 dígitos) o FACTURA (RUC de 11 dígitos + razón social). */
    @Column(name = "tipo_comprobante", length = 20)
    private String tipoComprobante;

    /** DNI o RUC del receptor del comprobante. */
    @Column(name = "documento_receptor", length = 20)
    private String documentoReceptor;

    /** Razón social del receptor; obligatoria para FACTURA. */
    @Column(name = "razon_social", length = 200)
    private String razonSocial;

    /**
     * Marca de idempotencia de la devolución de stock (BR-P17).
     * Si es true, una segunda cancelación no vuelve a sumar inventario.
     */
    @Column(name = "stock_devuelto", nullable = false)
    @Builder.Default
    private boolean stockDevuelto = false;

    @Column(name = "cancelado_en")
    private LocalDateTime canceladoEn;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<DetallePedido> detalles = new ArrayList<>();

    /** Historial completo de intentos de pago. */
    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Pago> pagos = new ArrayList<>();
}
