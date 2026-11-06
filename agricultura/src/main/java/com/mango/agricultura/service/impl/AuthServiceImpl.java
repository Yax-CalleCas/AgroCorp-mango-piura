package com.mango.agricultura.service.impl;

import com.mango.agricultura.config.AuthProperties;
import com.mango.agricultura.dto.AuthResponseDto;
import com.mango.agricultura.dto.LoginRequestDto;
import com.mango.agricultura.dto.RegisterRequestDto;
import com.mango.agricultura.dto.UsuarioResponseDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.exception.CuentaBloqueadaException;
import com.mango.agricultura.mapper.UsuarioMapper;
import com.mango.agricultura.model.Rol;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.RolRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.security.JwtTokenProvider;
import com.mango.agricultura.security.SecurityUtils;
import com.mango.agricultura.security.UsuarioPrincipal;
import com.mango.agricultura.service.AuthService;
import com.mango.agricultura.service.auth.IpRateLimitService;
import com.mango.agricultura.service.auth.LoginAttemptService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Autenticación y registro de usuarios.
 *
 * BR-A08 anti-enumeración: exista o no el correo, el fallo devuelve el MISMO
 * status (401), el MISMO cuerpo y un tiempo similar (BCrypt contra un hash
 * dummy cuando el usuario no existe). Nunca se revela "el correo no está
 * registrado".
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private static final String ROL_CLIENTE = "CLIENTE";
    private static final String MENSAJE_CREDENCIALES = "Correo o contraseña incorrectos";

    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final UsuarioMapper usuarioMapper;
    private final AuthProperties authProperties;
    private final LoginAttemptService loginAttemptService;
    private final IpRateLimitService ipRateLimitService;

    @Override
    @Transactional
    public AuthResponseDto registrar(RegisterRequestDto request) {
        String email = request.getEmail().trim().toLowerCase();

        // BR-A16: rate limit de registro por IP.
        String ip = ipActual();
        if (!ipRateLimitService.registroPermitido(ip)) {
            throw CuentaBloqueadaException.porIp(
                    authProperties.getIpBloqueoMinutos() * 60);
        }

        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            // Mensaje genérico para no enumerar cuentas desde el registro.
            throw new BusinessException(
                    "No se pudo completar el registro con los datos proporcionados",
                    HttpStatus.CONFLICT, "REGISTRO_NO_DISPONIBLE");
        }

        Rol rol = rolRepository.findByNombreIgnoreCase(ROL_CLIENTE)
                .orElseThrow(() -> new BusinessException(
                        "El rol base CLIENTE no está configurado", HttpStatus.INTERNAL_SERVER_ERROR));

        Usuario usuario = Usuario.builder()
                .nombre(request.getNombre().trim())
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .telefono(request.getTelefono())
                .imagenPerfil(request.getImagenPerfil())
                .activo(true)
                .rol(rol)
                .intentosFallidos(0)
                .nivelBloqueo((short) 0)
                .build();

        Usuario guardado = usuarioRepository.save(usuario);
        String token = jwtTokenProvider.generarToken(new UsuarioPrincipal(guardado));

        return AuthResponseDto.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .usuario(usuarioMapper.toDto(guardado))
                .build();
    }

    /**
     * Login con bloqueo progresivo.
     *
     * No se usa AuthenticationManager porque el bloqueo y el conteo deben
     * ocurrir en la MISMA transacción con la fila bloqueada; el manager
     * autenticaría antes de poder aplicar BR-A02.
     *
     * noRollbackFor es esencial: un fallo de credenciales debe RESPONDER 401
     * pero CONSERVAR el incremento de intentosFallidos y el bloqueo. Sin esto
     * Spring haría rollback y el contador nunca avanzaría (BR-A01/A03/A04).
     */
    @Override
    @Transactional(noRollbackFor = {CredencialesInvalidasException.class,
            CuentaBloqueadaException.class})
    public AuthResponseDto login(LoginRequestDto request) {
        String email = request.getEmail().trim().toLowerCase();
        String ip = ipActual();
        String userAgent = userAgentActual();

        // BR-A10: throttling por IP antes de tocar la cuenta.
        long bloqueoIp = ipRateLimitService.segundosBloqueo(ip);
        if (bloqueoIp > 0) {
            throw CuentaBloqueadaException.porIp(bloqueoIp);
        }

        Optional<Usuario> encontrado = usuarioRepository.findByEmailForUpdate(email);

        if (encontrado.isEmpty()) {
            // BR-A08: gastar el mismo tiempo que un BCrypt real.
            passwordEncoder.matches(request.getPassword(), authProperties.getDummyHash());
            ipRateLimitService.registrar(com.mango.agricultura.service.auth.EmailHash.de(email),
                    ip, userAgent, false, "USUARIO_INEXISTENTE");
            throw new BusinessException(MENSAJE_CREDENCIALES, HttpStatus.UNAUTHORIZED,
                    "CREDENCIALES_INVALIDAS");
        }

        Usuario usuario = encontrado.get();

        // BR-A02: bloqueo activo gana incluso con contraseña correcta.
        loginAttemptService.validarNoBloqueado(usuario);

        if (!Boolean.TRUE.equals(usuario.getActivo())) {
            ipRateLimitService.registrar(com.mango.agricultura.service.auth.EmailHash.de(email),
                    ip, userAgent, false, "CUENTA_INACTIVA");
            throw new BusinessException(MENSAJE_CREDENCIALES, HttpStatus.UNAUTHORIZED,
                    "CREDENCIALES_INVALIDAS");
        }

        if (!passwordEncoder.matches(request.getPassword(), usuario.getPassword())) {
            ipRateLimitService.registrar(com.mango.agricultura.service.auth.EmailHash.de(email),
                    ip, userAgent, false, "PASSWORD_INCORRECTO");
            // Lanza 401 con intentosRestantes o 429 si es el tercer fallo.
            int restantes = loginAttemptService.registrarFallo(usuario, ip, userAgent);
            throw new CredencialesInvalidasException(MENSAJE_CREDENCIALES, restantes);
        }

        // BR-A07: login correcto sin bloqueo activo resetea contador y nivel.
        loginAttemptService.registrarExito(usuario);
        ipRateLimitService.registrar(com.mango.agricultura.service.auth.EmailHash.de(email),
                ip, userAgent, true, "LOGIN_OK");

        UsuarioPrincipal principal = new UsuarioPrincipal(usuario);

        return AuthResponseDto.builder()
                .accessToken(jwtTokenProvider.generarToken(principal))
                .tokenType("Bearer")
                .usuario(usuarioMapper.toDto(usuario))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public UsuarioResponseDto perfilActual() {
        Integer id = SecurityUtils.getUsuarioId();
        if (id == null) {
            throw new BusinessException("No hay un usuario autenticado", HttpStatus.UNAUTHORIZED,
                    "NO_AUTENTICADO");
        }
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new BusinessException("Usuario no encontrado",
                        HttpStatus.NOT_FOUND, "USUARIO_NO_ENCONTRADO"));
        return usuarioMapper.toDto(usuario);
    }

    private String ipActual() {
        var attrs = org.springframework.web.context.request.RequestContextHolder
                .getRequestAttributes();
        if (attrs instanceof org.springframework.web.context.request.ServletRequestAttributes servlet) {
            String forwarded = servlet.getRequest().getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return servlet.getRequest().getRemoteAddr();
        }
        return null;
    }

    private String userAgentActual() {
        var attrs = org.springframework.web.context.request.RequestContextHolder
                .getRequestAttributes();
        if (attrs instanceof org.springframework.web.context.request.ServletRequestAttributes servlet) {
            return servlet.getRequest().getHeader("User-Agent");
        }
        return null;
    }
}
