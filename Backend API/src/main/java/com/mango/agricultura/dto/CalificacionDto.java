package com.mango.agricultura.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Calificación de un pedido entregado (1 a 5 estrellas).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CalificacionDto {

    private Integer id;
    private Integer clienteId;
    private String nombreCliente;
    private Integer pedidoId;

    @NotNull(message = "La puntuación es obligatoria")
    @Min(value = 1, message = "La puntuación mínima es 1 estrella")
    @Max(value = 5, message = "La puntuación máxima es 5 estrellas")
    private Integer puntuacion;

    @Size(max = 500, message = "El comentario no debe superar los 500 caracteres")
    private String comentario;

    private LocalDateTime fechaCalificacion;
}
