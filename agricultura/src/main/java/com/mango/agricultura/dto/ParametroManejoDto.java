package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParametroManejoDto {

    private Integer id;
    private Integer variedadId;
    private String clave;
    private BigDecimal valorNumerico;
    private String unidad;
    private String fuente;
    private String fuenteRef;
    private Integer aprobadoPorId;
    private Long version;
    private Boolean activo;
    private LocalDateTime creadoEn;
    private LocalDateTime actualizadoEn;
}
