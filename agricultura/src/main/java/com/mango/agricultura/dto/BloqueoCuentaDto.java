package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Estado de bloqueo de una cuenta para el panel de administración (BR-A13).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BloqueoCuentaDto {
    private Integer usuarioId;
    private String email;
    private String nombre;
    private int intentosFallidos;
    private int nivelBloqueo;
    private boolean bloqueado;
    private LocalDateTime bloqueadoHasta;
    private Long reintentarEnSegundos;
    private LocalDateTime ultimoLogin;
    private String bloqueadoPor;
    private String motivo;
}
