package com.mango.agricultura.service.impl;

import com.mango.agricultura.dto.CrearUsuarioRequestDto;
import com.mango.agricultura.dto.UsuarioAdminDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.model.Rol;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.CalificacionRepository;
import com.mango.agricultura.repository.PedidoRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.repository.RolRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Alta de usuarios desde el panel de administración.
 */
class AdminServiceImplTest {

    private UsuarioRepository usuarioRepository;
    private RolRepository rolRepository;
    private PasswordEncoder passwordEncoder;
    private AdminServiceImpl servicio;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        rolRepository = mock(RolRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        servicio = new AdminServiceImpl(
                usuarioRepository,
                rolRepository,
                mock(PedidoRepository.class),
                mock(ProductoQuimicoRepository.class),
                mock(CalificacionRepository.class),
                passwordEncoder);
    }

    @Test
    @DisplayName("crea el usuario con el rol indicado, email normalizado y contraseña cifrada")
    void creaUsuarioConRolElegido() {
        Rol rol = Rol.builder().id(3).nombre("AGRONOMO").build();
        when(usuarioRepository.existsByEmailIgnoreCase("ana@agrocorp.com")).thenReturn(false);
        when(rolRepository.findByNombreIgnoreCase("AGRONOMO")).thenReturn(Optional.of(rol));
        when(passwordEncoder.encode("Secreta123")).thenReturn("$2a$10$hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(9);
            return u;
        });

        CrearUsuarioRequestDto request = CrearUsuarioRequestDto.builder()
                .nombre("  Ana Pérez ")
                .email("  Ana@AgroCorp.com ")
                .password("Secreta123")
                .telefono(" 999111222 ")
                .rol("AGRONOMO")
                .build();

        UsuarioAdminDto creado = servicio.crearUsuario(request);

        assertThat(creado.getId()).isEqualTo(9);
        assertThat(creado.getNombre()).isEqualTo("Ana Pérez");
        assertThat(creado.getEmail()).isEqualTo("ana@agrocorp.com");
        assertThat(creado.getTelefono()).isEqualTo("999111222");
        assertThat(creado.getRol()).isEqualTo("AGRONOMO");
        assertThat(creado.getActivo()).isTrue();

        verify(passwordEncoder).encode("Secreta123");
        verify(usuarioRepository).save(any(Usuario.class));
    }

    @Test
    @DisplayName("rechaza con 409 un correo ya registrado")
    void rechazaCorreoDuplicado() {
        when(usuarioRepository.existsByEmailIgnoreCase("ana@agrocorp.com")).thenReturn(true);

        CrearUsuarioRequestDto request = CrearUsuarioRequestDto.builder()
                .nombre("Ana")
                .email("ana@agrocorp.com")
                .password("Secreta123")
                .rol("CLIENTE")
                .build();

        assertThatThrownBy(() -> servicio.crearUsuario(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException business = (BusinessException) ex;
                    assertThat(business.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(business.getMotivo()).isEqualTo("EMAIL_DUPLICADO");
                });

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    @DisplayName("rechaza con 400 un rol inexistente")
    void rechazaRolInexistente() {
        when(usuarioRepository.existsByEmailIgnoreCase("ana@agrocorp.com")).thenReturn(false);
        when(rolRepository.findByNombreIgnoreCase("SUPERADMIN")).thenReturn(Optional.empty());

        CrearUsuarioRequestDto request = CrearUsuarioRequestDto.builder()
                .nombre("Ana")
                .email("ana@agrocorp.com")
                .password("Secreta123")
                .rol("SUPERADMIN")
                .build();

        assertThatThrownBy(() -> servicio.crearUsuario(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getStatus())
                        .isEqualTo(HttpStatus.BAD_REQUEST));

        verify(passwordEncoder, never()).encode(anyString());
        verify(usuarioRepository, never()).save(any());
    }
}
