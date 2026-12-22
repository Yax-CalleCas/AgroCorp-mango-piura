package com.mango.agricultura.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Insumo agrícola.
 *
 * El stock se controla en unidad base con tres decimales (permite 2.5 L) y el
 * factor {@code unidadesPorPresentacion} convierte presentaciones enteras a
 * unidad base (BR-P20).
 */
@Entity
@Table(name = "productos_quimicos", indexes = {
        @Index(name = "idx_producto_categoria", columnList = "categoria"),
        @Index(name = "idx_producto_tipo", columnList = "tipo"),
        @Index(name = "idx_producto_nombre", columnList = "nombre"),
        @Index(name = "idx_producto_activo", columnList = "activo")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"plagas", "etapas", "presentaciones"})
public class ProductoQuimico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 50)
    private String tipo;

    /**
     * Familia comercial usada por el catálogo y sus filtros:
     * NITROGENADO, POTASICO, FOSFORADO, FOLIAR, MICRONUTRIENTE,
     * FUNGICIDA, INSECTICIDA, HERBICIDA, OTRO.
     */
    @Column(length = 40)
    private String categoria;

    /** Fórmula o composición química legible, ej. "N 20% - P2O5 10% - K2O 20%". */
    @Column(length = 150)
    private String composicion;

    /** Envase comercial, ej. "Saco 25 kg", "Bidón 20 L", "Granel". */
    @Column(length = 80)
    private String presentacion;

    /** Tamaño legible de la presentación, ej. "50 kg", "1000 ml", "100 g", "1 L". */
    @Column(name = "tamanio_presentacion", length = 60)
    private String tamanioPresentacion;

    /** Tipo de empaque principal, ej. "Bolsa", "Litro", "Frasco". */
    @Column(name = "presentacion_principal", length = 40)
    private String presentacionPrincipal;

    /** Unidad base del stock: KG, G, TM, L, ML, UNIDAD. */
    @Column(name = "unidad_medida", length = 10)
    private String unidadMedida;

    @Column(name = "dosis_recomendada", length = 255)
    private String dosisRecomendada;

    @Column(name = "etapa_fisiologica_ideal", length = 50)
    private String etapaFisiologicaIdeal;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    /** Stock en unidad base; admite decimales (2.5 L). */
    @Column(nullable = false, precision = 14, scale = 3)
    @Builder.Default
    private BigDecimal stock = BigDecimal.ZERO;

    /**
     * Cuántas unidades base contiene una presentación completa.
     * Ej.: "Saco 25 kg" → 25.000. Si es null se asume 1 (BR-P20).
     */
    @Column(name = "unidades_por_presentacion", precision = 12, scale = 3)
    private BigDecimal unidadesPorPresentacion;

    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;

    // --- Bloque 4: ficha técnica y datos regulatorios agrícolas ---

    /** Ingrediente activo, ej. "Mancozeb 80%". */
    @Column(name = "ingrediente_activo", length = 150)
    private String ingredienteActivo;

    /** Registro SENASA del producto; dato oficial, no inventar. */
    @Column(name = "registro_senasa", length = 60)
    private String registroSenasa;

    /** Categoría toxica del envase: I, II, III, IV (o la que indique el registro). */
    @Column(name = "categoria_toxica", length = 20)
    private String categoriaToxica;

    /** Días mínimos entre la última aplicación y la cosecha (0 = sin carencia). */
    @Column(name = "periodo_carencia_dias")
    private Integer periodoCarenciaDias;

    /** URL del PDF de ficha técnica del producto (servida por el backend). */
    @Column(name = "ficha_tecnica_url", length = 500)
    private String fichaTecnicaUrl;

    /** URL del PDF de hoja de seguridad del producto. */
    @Column(name = "hoja_seguridad_url", length = 500)
    private String hojaSeguridadUrl;

    /** FORLIAR, RADICULAR, SISTEMICO, TRATAMIENTO_SEMILLA, OTRO... */
    @Column(name = "tipo_aplicacion", length = 40)
    private String tipoAplicacion;

    /** Borrado lógico: los pedidos históricos siguen apuntando al producto. */
    @Column(nullable = false)
    @Builder.Default
    private Boolean activo = true;

    @Column(name = "creado_en")
    @CreationTimestamp
    private java.time.LocalDateTime creadoEn;

    @Column(name = "actualizado_en")
    @UpdateTimestamp
    private java.time.LocalDateTime actualizadoEn;

    @Version
    @Column(nullable = false)
    @Builder.Default
    private Long version = 0L;

    @ManyToMany
    @JoinTable(
            name = "producto_plaga",
            joinColumns = @JoinColumn(name = "producto_id"),
            inverseJoinColumns = @JoinColumn(name = "plaga_id")
    )
    @Builder.Default
    private List<PlagaEnfermedad> plagas = new ArrayList<>();

    @ManyToMany
    @JoinTable(
            name = "producto_etapa",
            joinColumns = @JoinColumn(name = "producto_id"),
            inverseJoinColumns = @JoinColumn(name = "etapa_id")
    )
    @Builder.Default
    private List<EtapaFenologica> etapas = new ArrayList<>();

    /**
     * Formatos comerciales del insumo (saco, quintal, bolsa, frasco, sobre...).
     * Son la fuente de verdad para el precio de venta y la conversión a unidad
     * base al descontar inventario.
     */
    @OneToMany(mappedBy = "producto", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden ASC, id ASC")
    @Builder.Default
    private List<ProductoPresentacion> presentaciones = new ArrayList<>();
}
