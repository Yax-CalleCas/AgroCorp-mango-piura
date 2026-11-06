package com.mango.agricultura.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Evento inmutable de cambio de estado de un pago.
 *
 * Regla BR-P18: todo cambio de estado genera una fila aquí con actor, rol, IP,
 * user-agent, estado anterior/nuevo, monto, motivo y timestamp. La aplicación
 * solo inserta; el esquema de base de datos impide UPDATE y DELETE mediante
 * triggers (ver V2__pagos_qr.sql).
 */
@Entity
@Table(name = "pago_evento", indexes = {
        @Index(name = "idx_pago_evento_pago", columnList = "pago_id,creado_en"),
        @Index(name = "idx_pago_evento_creado", columnList = "creado_en")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"pago"})
public class PagoEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Solo se guarda el id para que el evento sobreviva a cambios del pago. */
    @Column(name = "pago_id", nullable = false)
    private Integer pagoId;

    @Column(name = "estado_anterior", length = 30)
    private String estadoAnterior;

    @Column(name = "estado_nuevo", nullable = false, length = 30)
    private String estadoNuevo;

    @Column(precision = 12, scale = 2)
    private BigDecimal monto;

    @Column(length = 40)
    private String motivo;

    @Column(name = "actor_id")
    private Integer actorId;

    @Column(name = "actor_rol", length = 30)
    private String actorRol;

    @Column(length = 45)
    private String ip;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(name = "creado_en", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime creadoEn = LocalDateTime.now();

    /** Contexto de infraestructura que no forma parte del dominio del pago. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", columnDefinition = "jsonb")
    private String metadata;
}
