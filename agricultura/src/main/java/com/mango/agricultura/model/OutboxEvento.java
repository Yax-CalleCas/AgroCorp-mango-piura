package com.mango.agricultura.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Patrón TRANSACTIONAL OUTBOX (BR-M09).
 *
 * El cambio de estado del pago y esta fila se escriben en la MISMA transacción
 * de base de datos. El relay programado publica después en RabbitMQ; si el
 * broker está caído el evento permanece aquí y se reintenta.
 */
@Entity
@Table(name = "outbox_evento", indexes = {
        @Index(name = "idx_outbox_pendiente", columnList = "estado,disponible_en"),
        @Index(name = "idx_outbox_agregado", columnList = "aggregate_type,aggregate_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class OutboxEvento {

    public static final String PENDIENTE = "PENDIENTE";
    public static final String PUBLICADO = "PUBLICADO";
    public static final String FALLIDO = "FALLIDO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "aggregate_type", nullable = false, length = 60)
    private String aggregateType;

    @Column(name = "aggregate_id", nullable = false, length = 60)
    private String aggregateId;

    @Column(name = "event_type", nullable = false, length = 80)
    private String eventType;

    /** Envelope completo serializado (messageId, type, version, payload...). */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    private String payload;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String estado = PENDIENTE;

    @Column(nullable = false)
    @Builder.Default
    private int intentos = 0;

    @Column(name = "disponible_en", nullable = false)
    @Builder.Default
    private LocalDateTime disponibleEn = LocalDateTime.now();

    @Column(name = "creado_en", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime creadoEn = LocalDateTime.now();

    @Column(name = "publicado_en")
    private LocalDateTime publicadoEn;

    @Column(name = "ultimo_error", length = 500)
    private String ultimoError;
}
