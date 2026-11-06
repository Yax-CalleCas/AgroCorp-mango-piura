package com.mango.agricultura.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Auditoría de intentos de login (BR-A12).
 * Solo INSERT: el email se guarda hasheado para no almacenar datos personales
 * en claro. La tabla tiene triggers que bloquean UPDATE y DELETE.
 */
@Entity
@Table(name = "intento_login", indexes = {
        @Index(name = "idx_intento_login_email", columnList = "email_hash,creado_en"),
        @Index(name = "idx_intento_login_ip", columnList = "ip,creado_en")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class IntentoLogin {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "email_hash", nullable = false, length = 64)
    private String emailHash;

    @Column(length = 45)
    private String ip;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @Column(nullable = false)
    private boolean exito;

    @Column(length = 40)
    private String motivo;

    @Column(name = "creado_en", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime creadoEn = LocalDateTime.now();
}
