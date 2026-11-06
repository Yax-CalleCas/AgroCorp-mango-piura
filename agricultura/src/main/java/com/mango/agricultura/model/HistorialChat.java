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

    @Column(name = "token_consumo")
    @Builder.Default
    private Integer tokenConsumo = 0;

    @CreationTimestamp
    @Column(name = "fecha_consulta", updatable = false)
    private LocalDateTime fechaConsulta;
}