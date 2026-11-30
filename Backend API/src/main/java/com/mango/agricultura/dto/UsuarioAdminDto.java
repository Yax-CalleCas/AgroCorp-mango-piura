package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Datos de usuario para el panel de administración.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UsuarioAdminDto {

    private Integer id;
    private String nombre;
    private String email;
    private String telefono;
    private String imagenPerfil;
    private Boolean activo;
    private String rol;
    private LocalDateTime fechaRegistro;

    // ---- Bloqueo de cuenta (añadido) ----
    private Integer intentosFallidos;
    private Integer nivelBloqueo;
    private LocalDateTime bloqueadoHasta;
}
