package com.mango.agricultura.service;

import com.mango.agricultura.dto.BloqueoCuentaDto;
import com.mango.agricultura.dto.CrearUsuarioRequestDto;
import com.mango.agricultura.dto.DashboardDto;
import com.mango.agricultura.dto.UsuarioAdminDto;

import java.util.List;

/**
 * Gestión de usuarios y métricas para el panel de administración.
 */
public interface AdminService {

    List<UsuarioAdminDto> listarUsuarios(String rol, Boolean activo);

    UsuarioAdminDto crearUsuario(CrearUsuarioRequestDto request);

    UsuarioAdminDto cambiarRol(Integer usuarioId, String nombreRol);

    UsuarioAdminDto cambiarEstado(Integer usuarioId, boolean activo);

    DashboardDto dashboard();

    BloqueoCuentaDto estadoBloqueo(Integer usuarioId);
}
