package com.mango.agricultura.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;

/**
 * Cuenta de usuario.
 *
 * BR-A01: el bloqueo progresivo se persiste aquí, nunca en memoria.
 * Los campos de bloqueo son la única fuente de verdad para el login.
 */
@Entity
@Table(name = "usuarios", indexes = {
        @Index(name = "idx_usuario_email", columnList = "email"),
        @Index(name = "idx_usuario_bloqueo", columnList = "bloqueado_hasta")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"rol", "password"})
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false, length = 255)
    private String password;

    @Column(name = "imagen_perfil", length = 500)
    private String imagenPerfil;

    @Column(length = 20)
    private String telefono;

    @Column(nullable = false)
    @Builder.Default
    private Boolean activo = true;

    @CreationTimestamp
    @Column(name = "fecha_registro", updatable = false)
    private LocalDateTime fechaRegistro;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rol_id", nullable = false)
    private Rol rol;

    // ------------------------------------------------------------------
    // Bloqueo progresivo de cuenta (BR-A01)
    // ------------------------------------------------------------------

    @Column(name = "intentos_fallidos", nullable = false)
    @Builder.Default
    private int intentosFallidos = 0;

    /** 0 = sin bloqueo previo, 1 = bloqueo de 1 min, 2 = bloqueo de 10 min. */
    @Column(name = "nivel_bloqueo", nullable = false)
    @Builder.Default
    private short nivelBloqueo = 0;

    @Column(name = "bloqueado_hasta")
    private LocalDateTime bloqueadoHasta;

    @Column(name = "ultimo_login")
    private LocalDateTime ultimoLogin;

    /** Número de versión para el desbloqueo optimista desde el panel admin. */
    @Version
    @Column(nullable = false)
    @Builder.Default
    private Long version = 0L;
}
