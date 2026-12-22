package com.mango.agricultura.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Auditoría de intentos de registro por IP (H16).
 *
 * <p>Separada de {@code intento_login} para que los registros no consuman la
 * cuota de login y viceversa. Solo INSERT; no guarda datos personales.
 */
@Entity
@Table(name = "intento_registro", indexes = {
        @Index(name = "idx_intento_registro_ip", columnList = "ip,creado_en")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class IntentoRegistro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 45)
    private String ip;

    @Column(nullable = false)
    private boolean exito;

    @Column(length = 40)
    private String motivo;

    @Column(name = "creado_en", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime creadoEn = LocalDateTime.now();
}
