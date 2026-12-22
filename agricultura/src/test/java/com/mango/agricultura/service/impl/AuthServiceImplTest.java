package com.mango.agricultura.service.impl;

import com.mango.agricultura.config.AuthProperties;
import com.mango.agricultura.dto.LoginRequestDto;
import com.mango.agricultura.dto.RegisterRequestDto;
import com.mango.agricultura.dto.RegistroResponseDto;
import com.mango.agricultura.mapper.UsuarioMapper;
import com.mango.agricultura.model.Rol;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.RolRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.security.JwtTokenProvider;
import com.mango.agricultura.service.auth.IpRateLimitService;
import com.mango.agricultura.service.auth.LoginAttemptService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * H15: registro y login no deben permitir enumerar correos.
 */
class AuthServiceImplTest {

    private UsuarioRepository usuarioRepository;
    private RolRepository rolRepository;
    private PasswordEncoder passwordEncoder;
    private UsuarioMapper usuarioMapper;
    private LoginAttemptService loginAttemptService;
    private IpRateLimitService ipRateLimitService;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        rolRepository = mock(RolRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        usuarioMapper = mock(UsuarioMapper.class);
        loginAttemptService = mock(LoginAttemptService.class);
        ipRateLimitService = mock(IpRateLimitService.class);

        AuthProperties propiedades = new AuthProperties();
        authService = new AuthServiceImpl(
                usuarioRepository,
                rolRepository,
                passwordEncoder,
                mock(JwtTokenProvider.class),
                usuarioMapper,
                propiedades,
                loginAttemptService,
                ipRateLimitService);
    }

    @Test
    @DisplayName("Registro: correo nuevo y correo existente devuelven el MISMO cuerpo")
    void registroNoEnumeraCorreos() {
        when(ipRateLimitService.registroPermitido(any())).thenReturn(true);
        when(passwordEncoder.encode(anyString())).thenReturn("hash-bcrypt");

        // Correo existente
        when(usuarioRepository.existsByEmailIgnoreCase("existe@test.com")).thenReturn(true);
        RegistroResponseDto existente = authService.registrar(request("existe@test.com"));

        // Correo nuevo
        when(usuarioRepository.existsByEmailIgnoreCase("nuevo@test.com")).thenReturn(false);
        when(rolRepository.findByNombreIgnoreCase("CLIENTE"))
                .thenReturn(Optional.of(Rol.builder().id(2).nombre("CLIENTE").build()));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));
        RegistroResponseDto nuevo = authService.registrar(request("nuevo@test.com"));

        assertThat(nuevo.getMensaje()).isEqualTo(existente.getMensaje());
        assertThat(nuevo.getMensaje()).contains("podrás iniciar sesión");

        // El existente no crea usuario; el nuevo sí.
        verify(usuarioRepository).save(any(Usuario.class));
    }

    @Test
    @DisplayName("Login: usuario inexistente y contraseña incorrecta tienen el MISMO status, mensaje y restantes")
    void loginNoEnumeraCorreos() {
        // Contraseña incorrecta sobre cuenta existente.
        Usuario usuario = Usuario.builder()
                .id(9)
                .nombre("Cliente")
                .email("existe@test.com")
                .password("hash")
                .activo(true)
                .intentosFallidos(0)
                .nivelBloqueo((short) 0)
                .build();
        when(usuarioRepository.findByEmailForUpdate("existe@test.com"))
                .thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches(anyString(), eq("hash"))).thenReturn(false);
        when(loginAttemptService.registrarFallo(any(), any(), any())).thenReturn(2);

        CredencialesInvalidasException passwordIncorrecto = catchThrowableOfType(
                () -> authService.login(login("existe@test.com")),
                CredencialesInvalidasException.class);

        // Correo inexistente.
        when(usuarioRepository.findByEmailForUpdate("nuevo@test.com")).thenReturn(Optional.empty());
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);
        when(ipRateLimitService.fallosPorEmail(anyString())).thenReturn(0L);

        CredencialesInvalidasException inexistente = catchThrowableOfType(
                () -> authService.login(login("nuevo@test.com")),
                CredencialesInvalidasException.class);

        assertThat(inexistente).isNotNull();
        assertThat(passwordIncorrecto).isNotNull();
        assertThat(inexistente.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(inexistente.getStatus()).isEqualTo(passwordIncorrecto.getStatus());
        assertThat(inexistente.getMessage()).isEqualTo(passwordIncorrecto.getMessage());
        assertThat(inexistente.getMotivo()).isEqualTo(passwordIncorrecto.getMotivo());
        assertThat(inexistente.getIntentosRestantes())
                .isEqualTo(passwordIncorrecto.getIntentosRestantes())
                .isEqualTo(2);
    }

    @Test
    @DisplayName("H14: el fallo de login con correo inexistente intenta persistir la auditoría")
    void loginInexistenteRegistraIntento() {
        when(usuarioRepository.findByEmailForUpdate("nuevo@test.com")).thenReturn(Optional.empty());
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);
        when(ipRateLimitService.fallosPorEmail(anyString())).thenReturn(0L);

        catchThrowableOfType(() -> authService.login(login("nuevo@test.com")),
                CredencialesInvalidasException.class);

        verify(ipRateLimitService).registrar(anyString(), any(), any(), eq(false),
                eq("USUARIO_INEXISTENTE"));
    }

    @Test
    @DisplayName("Registro: no se guarda usuario cuando el correo ya existe")
    void registroExistenteNoCreaUsuario() {
        when(ipRateLimitService.registroPermitido(any())).thenReturn(true);
        when(passwordEncoder.encode(anyString())).thenReturn("hash-bcrypt");
        when(usuarioRepository.existsByEmailIgnoreCase("existe@test.com")).thenReturn(true);

        authService.registrar(request("existe@test.com"));

        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    private RegisterRequestDto request(String email) {
        return RegisterRequestDto.builder()
                .nombre("Cliente Prueba")
                .email(email)
                .password("secreto123")
                .build();
    }

    private LoginRequestDto login(String email) {
        return LoginRequestDto.builder().email(email).password("secreto123").build();
    }
}
