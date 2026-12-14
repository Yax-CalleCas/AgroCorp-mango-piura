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

    @ManyToMany(mappedBy = "etapas")
    private List<ProductoQuimico> productos;
}