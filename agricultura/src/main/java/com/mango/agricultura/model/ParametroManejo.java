package com.mango.agricultura.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Parámetro agronómico versionado y aprobado (BR-FLO02).
 *
 * Ningún umbral se hardcodea: se carga aquí con su fuente y aprobador.
 * La tabla nace vacía; sin parámetro aprobado no se afirma un valor.
 */
@Entity
@Table(name = "parametros_manejo", indexes = {
        @Index(name = "idx_parametro_clave", columnList = "clave"),
        @Index(name = "idx_parametro_variedad", columnList = "variedad_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class ParametroManejo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** Variedad a la que aplica; nulo = parámetro general. */
    @Column(name = "variedad_id")
    private Integer variedadId;

    @Column(nullable = false, length = 80)
    private String clave;

    @Column(name = "valor_numerico", precision = 14, scale = 4)
    private BigDecimal valorNumerico;

    @Column(length = 30)
    private String unidad;

    @Column(nullable = false, length = 120)
    private String fuente;

    @Column(name = "fuente_ref", nullable = false, length = 500)
    private String fuenteRef;

    /** Usuario que aprobó el parámetro; se toma del usuario autenticado. */
    @Column(name = "aprobado_por_id", nullable = false)
    private Integer aprobadoPorId;

    @Version
    @Column(nullable = false)
    @Builder.Default
    private Long version = 0L;

    @Column(nullable = false)
    @Builder.Default
    private Boolean activo = true;

    @CreationTimestamp
    @Column(name = "creado_en", updatable = false)
    private LocalDateTime creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en")
    private LocalDateTime actualizadoEn;
}
