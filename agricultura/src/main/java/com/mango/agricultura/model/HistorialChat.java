package com.mango.agricultura.model;


import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "historial_chat")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"cliente"})
public class HistorialChat {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Usuario cliente;

    @Column(name = "mensaje_usuario", nullable = false, columnDefinition = "TEXT")
    private String mensajeUsuario;

    @Column(name = "respuesta_ia", nullable = false, columnDefinition = "TEXT")
    private String respuestaIa;

    /** BD_PREDEFINIDA, IA_EXTERNA o FALLBACK_GUIADO. */
    @Column(length = 30)
    private String fuente;

    /** Tema detectado en la base de conocimiento, si aplica. */
    @Column(name = "tema_detectado", length = 150)
    private String temaDetectado;

    /** 1.0 base local, 0.0 fallback, nulo para IA externa. */
    @Column
    private Double confianza;

    /** Cita visible al productor, ej. "Base AgroCorp — Antracnosis". */
    @Column(length = 255)
    private String cita;

    @Column(name = "token_consumo")
    @Builder.Default
    private Integer tokenConsumo = 0;

    @CreationTimestamp
    @Column(name = "fecha_consulta", updatable = false)
    private LocalDateTime fechaConsulta;
}