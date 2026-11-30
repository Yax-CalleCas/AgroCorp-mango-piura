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
public class UsuarioResponseDto {
    private Integer id;
    private String nombre;
    private String email;
    private String imagenPerfil;
    private String telefono;
    private Boolean activo;
    private LocalDateTime fechaRegistro;
    private RolDto rol;
}