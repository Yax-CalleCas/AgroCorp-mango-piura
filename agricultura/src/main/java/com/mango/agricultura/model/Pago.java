package com.mango.agricultura.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Intento de pago de un pedido.
 *
 * Reglas clave (ver BR-P):
 *  - Un pedido puede acumular varios pagos: RECHAZADO y EXPIRADO no bloquean
 *    un intento nuevo. Solo hay uno activo a la vez (índice único parcial).
 *  - {@code montoEsperado} lo copia el servidor desde pedido.total.
 *  - {@code montoRecibido} es lo que el cliente declara haber transferido y
 *    jamás se usa para fijar el estado del pedido: eso depende de la
 *    verificación (proveedor) y de la conciliación humana.
 *  - El QR se guarda hasheado; el token en claro solo se entrega al dueño.
 */
@Entity
@Table(name = "pagos", indexes = {
        @Index(name = "idx_pago_estado_qr", columnList = "estado_pago,qr_expira_en"),
        @Index(name = "idx_pago_pedido", columnList = "pedido_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"pedido"})
public class Pago {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /**
     * Varios intentos por pedido. La unicidad del pago activo la garantiza un
     * índice único parcial en base de datos, no la anotación JPA.
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @Column(name = "metodo_pago", nullable = false, length = 30)
    private String metodoPago;

    @Column(length = 30)
    private String proveedor;

    /** Compatibilidad con el contrato anterior: monto que el cliente declaró. */
    @Column(precision = 12, scale = 2)
    private BigDecimal monto;

    @Column(name = "monto_esperado", nullable = false, precision = 12, scale = 2)
    private BigDecimal montoEsperado;

    @Column(name = "monto_recibido", precision = 12, scale = 2)
    private BigDecimal montoRecibido;

    @Column(nullable = false, length = 3)
    @Builder.Default
    private String moneda = "PEN";

    @Column(name = "estado_pago", nullable = false, length = 30)
    @Builder.Default
    private String estadoPago = "PENDIENTE";

    @Column(name = "codigo_operacion", length = 100)
    private String codigoOperacion;

    @Column(name = "referencia_qr", nullable = false, unique = true, length = 64)
    private String referenciaQr;

    @Column(name = "qr_token_hash", nullable = false, length = 128)
    private String qrTokenHash;

    @Column(name = "qr_payload", columnDefinition = "TEXT")
    private String qrPayload;

    @Column(name = "qr_expira_en", nullable = false)
    private LocalDateTime qrExpiraEn;

    @Column(name = "verificado_por")
    private Integer verificadoPor;

    @Column(name = "verificado_en")
    private LocalDateTime verificadoEn;

    @Column(name = "motivo_rechazo", length = 40)
    private String motivoRechazo;

    @Column(length = 255)
    private String observacion;

    @CreationTimestamp
    @Column(name = "fecha_pago", updatable = false)
    private LocalDateTime fechaPago;
}
