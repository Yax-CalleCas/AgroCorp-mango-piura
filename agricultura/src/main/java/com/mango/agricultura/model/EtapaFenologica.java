package com.mango.agricultura.model;


import jakarta.persistence.*;
import lombok.*;
import java.util.List;

@Entity
@Table(name = "etapas_fenologicas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"variedad", "productos"})
public class EtapaFenologica {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variedad_id", nullable = false)
    private VariedadMango variedad;

    @Column(name = "nombre_etapa", nullable = false, length = 100)
    private String nombreEtapa;

    /** Código operativo estable (BR-FLO01), ej. BROTACION, FLORACION. Anulable en etapas legadas. */
    @Column(length = 40)
    private String codigo;

    @Column(name = "fase_fisiologica", nullable = false, length = 50)
    private String faseFisiologica; // 'ESTRES_NECESARIO' o 'ENERGIA_BALANCE'

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Column(name = "recomendaciones_riego", columnDefinition = "TEXT")
    private String recomendacionesRiego;

    /** Posición de la etapa dentro del ciclo de la variedad (1, 2, 3...). */
    @Column
    private Integer orden;

    /** Duración estimada de la etapa en días. */
    @Column(name = "dias_duracion")
    private Integer diasDuracion;

    /** URL de la ilustración de la etapa (S3, CDN o ruta local como /img/etapas/...). */
    @Column(name = "imagen_url", length = 500)
    private String imagenUrl;

    /** Recomendaciones clave para el agricultor durante esta fase. */
    @Column(name = "recomendaciones_generales", columnDefinition = "TEXT")
    private String recomendacionesGenerales;

    /** Advertencias de qué NO hacer en esta fase. */
    @Column(name = "errores_comunes", columnDefinition = "TEXT")
    private String erroresComunes;

    /**
     * Insumos asociados a la etapa (lado inverso de la relación ManyToMany).
     * El DTO expone sus IDs como {@code insumosRecomendados}; no se duplica en
     * una columna para que la fuente de verdad sea {@code producto_etapa}.
     */
    @ManyToMany(mappedBy = "etapas")
    private List<ProductoQuimico> productos;
}