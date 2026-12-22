package com.mango.agricultura.service;

import com.mango.agricultura.dto.AuthResponseDto;
import com.mango.agricultura.dto.LoginRequestDto;
import com.mango.agricultura.dto.RegisterRequestDto;
import com.mango.agricultura.dto.RegistroResponseDto;
import com.mango.agricultura.dto.UsuarioResponseDto;

/**
 * Registro, login y perfil del usuario autenticado.
 */
public interface AuthService {

    RegistroResponseDto registrar(RegisterRequestDto request);

    AuthResponseDto login(LoginRequestDto request);

    UsuarioResponseDto perfilActual();
}
