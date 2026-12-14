package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HistorialChatDto {
    private Integer id;
    private Integer clienteId;
    private String mensajeUsuario;
    private String respuestaIa;
    private String fuente;
    private String temaDetectado;
    private Double confianza;
    private String cita;
    private Integer tokenConsumo;
    private LocalDateTime fechaConsulta;
}