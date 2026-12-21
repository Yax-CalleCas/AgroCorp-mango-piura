package com.mango.agricultura.model;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Presentación comercial de un insumo.
 *
 * <p>Cada producto puede venderse en varios formatos con precio propio
 * ("Saco 50 kg", "Quintal 46 kg", "Frasco 250 ml", "Sobre 100 g"). El factor
 * {@code factorBase} indica cuántas unidades base (kg, L...) contiene esa
 * presentación y es el que descuenta el inventario (BR-P20).
 */
@Entity
@Table(name = "producto_presentaciones", uniqueConstraints = {
        @UniqueConstraint(name = "uk_presentacion_producto_nombre",
                columnNames = {"producto_id", "nombre"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"producto"})
public class ProductoPresentacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private ProductoQuimico producto;

    /** Nombre comercial visible, ej. "Saco 50 kg". */
    @Column(nullable = false, length = 60)
    private String nombre;

    /** Unidades base que contiene la presentación (kg, L...). */
    @Column(name = "factor_base", nullable = false, precision = 12, scale = 3)
    private BigDecimal factorBase;

    /** Precio de venta de esta presentación. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    /** Orden de presentación en el selector de compra. */
    @Column
    private Integer orden;

    @Column(nullable = false)
    @Builder.Default
    private Boolean activo = true;
}
