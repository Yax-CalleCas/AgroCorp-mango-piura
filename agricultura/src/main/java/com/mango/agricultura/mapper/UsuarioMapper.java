package com.mango.agricultura.mapper;

import com.mango.agricultura.dto.RolDto;
import com.mango.agricultura.dto.UsuarioResponseDto;
import com.mango.agricultura.model.Rol;
import com.mango.agricultura.model.Usuario;
import org.springframework.stereotype.Component;

/**
 * Conversión de Usuario/Rol a sus DTOs de respuesta (sin exponer el hash de contraseña).
 */
@Component
public class UsuarioMapper {

    public UsuarioResponseDto toDto(Usuario usuario) {
        if (usuario == null) {
            return null;
        }
        return UsuarioResponseDto.builder()
                .id(usuario.getId())
                .nombre(usuario.getNombre())
                .email(usuario.getEmail())
                .imagenPerfil(usuario.getImagenPerfil())
                .telefono(usuario.getTelefono())
                .activo(usuario.getActivo())
                .fechaRegistro(usuario.getFechaRegistro())
                .rol(toRolDto(usuario.getRol()))
                .build();
    }

    public RolDto toRolDto(Rol rol) {
        if (rol == null) {
            return null;
        }
        return RolDto.builder()
                .id(rol.getId())
                .nombre(rol.getNombre())
                .build();
    }
}
