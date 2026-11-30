package com.mango.agricultura.model;



import jakarta.persistence.*;
import lombok.*;
import java.util.List;

@Entity
@Table(name = "plagas_enfermedades")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"productos"})
public class PlagaEnfermedad {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true, length = 100)
    private String nombre;

    @Column(nullable = false, length = 50)
    private String tipo;

    @Column(name = "sintomas_descripcion", columnDefinition = "TEXT")
    private String sintomasDescripcion;

    @Column(name = "imagen_referencia", length = 500)
    private String imagenReferencia;

    /** Severidad estimada: BAJO, MEDIO, ALTO. */
    @Column(name = "nivel_riesgo", length = 20)
    private String nivelRiesgo;

    @ManyToMany(mappedBy = "plagas")
    private List<ProductoQuimico> productos;
}