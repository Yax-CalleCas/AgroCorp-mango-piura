package com.mango.agricultura.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Línea de pedido.
 *
 * BR-P22: guarda snapshot de unidad, presentación y factor para que el
 * historial no cambie si el producto se edita después. Los campos snapshot
 * son nullable para no romper pedidos históricos creados antes de la V5.
 */
@Entity
@Table(name = "detalle_pedido")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"pedido", "producto"})
public class DetallePedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "producto_id", nullable = false)
    private ProductoQuimico producto;

    /** Presentaciones enteras compradas (nunca fracciones). */
    @Column(nullable = false)
    private Integer cantidad;

    @Column(name = "precio_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "nombre_producto_snapshot", length = 100)
    private String nombreProductoSnapshot;

    @Column(name = "unidad_medida_snapshot", length = 10)
    private String unidadMedidaSnapshot;

    @Column(name = "presentacion_snapshot", length = 120)
    private String presentacionSnapshot;

    @Column(name = "unidades_por_presentacion", precision = 12, scale = 3)
    private BigDecimal unidadesPorPresentacion;
}
