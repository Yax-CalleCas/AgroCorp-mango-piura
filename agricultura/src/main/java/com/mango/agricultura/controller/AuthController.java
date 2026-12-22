package com.mango.agricultura.controller;

import com.mango.agricultura.dto.AuthResponseDto;
import com.mango.agricultura.dto.LoginRequestDto;
import com.mango.agricultura.dto.RegisterRequestDto;
import com.mango.agricultura.dto.RegistroResponseDto;
import com.mango.agricultura.dto.UsuarioResponseDto;
import com.mango.agricultura.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints públicos de autenticación.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * Registra un cliente nuevo. H15: la respuesta es neutra e idéntica exista
     * o no el correo; el registro ya no devuelve token (no hay auto-login).
     */
    @PostMapping("/register")
    public ResponseEntity<RegistroResponseDto> registrar(
            @Valid @RequestBody RegisterRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registrar(request));
    }

    /** Autentica por email y contraseña. */
    @PostMapping("/login")
    public ResponseEntity<AuthResponseDto> login(@Valid @RequestBody LoginRequestDto request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /** Datos del usuario dueño del token. */
    @GetMapping("/me")
    public ResponseEntity<UsuarioResponseDto> perfil() {
        return ResponseEntity.ok(authService.perfilActual());
    }
}
