package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Respuesta del chatbot híbrido.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatResponseDto {

    private String respuesta;

    /** BD_PREDEFINIDA, IA_EXTERNA o FALLBACK_GUIADO. */
    private String fuente;

    /** Plaga o enfermedad detectada en la base de conocimiento, si aplica. */
    private String temaDetectado;

    /** 1.0 base local, 0.0 fallback, nulo para IA externa. */
    private Double confianza;

    /** Cita visible al productor, solo cuando hay fuente verificable. */
    private String cita;

    /** Productos recomendados con su dosis (solo para respuestas desde BD). */
    private List<ProductoRecomendado> productos;

    private Integer tokensConsumidos;
    private LocalDateTime fechaConsulta;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ProductoRecomendado {
        private Integer id;
        private String nombre;
        private String dosisRecomendada;
        private String tipo;
    }
}
