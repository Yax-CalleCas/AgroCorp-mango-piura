package com.mango.agricultura.model;



import jakarta.persistence.*;
import lombok.*;
import java.util.List;

@Entity
@Table(name = "variedades_mango", indexes = {
        @Index(name = "idx_variedad_nombre", columnList = "nombre")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"etapas"})
public class VariedadMango {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 50)
    private String nombre;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @Column(name = "imagen_perfil", length = 500)
    private String imagenPerfil;

    @Column(name = "caracteristicas_climaticas", columnDefinition = "TEXT")
    private String caracteristicasClimaticas;

    /** País o región de origen de la variedad, ej. "Florida, EE.UU.". */
    @Column(length = 100)
    private String origen;

    /** Ventana de cosecha habitual, ej. "Diciembre - Febrero". */
    @Column(length = 50)
    private String temporada;

    /* Perfil sensorial en escala 1-5, usado por las barras del frontend. */
    @Column
    private Integer dulzor;

    @Column
    private Integer acidez;

    @Column
    private Integer fibra;

    @Column
    private Integer aroma;

    @OneToMany(mappedBy = "variedad", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EtapaFenologica> etapas;
}