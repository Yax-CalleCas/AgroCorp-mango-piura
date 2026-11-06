package com.mango.agricultura.service.auth;

import com.mango.agricultura.config.AuthProperties;
import com.mango.agricultura.exception.CuentaBloqueadaException;
import com.mango.agricultura.model.Rol;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.service.messaging.OutboxService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Interpretación vinculante del bloqueo progresivo (BR-A03..A06).
 * El servicio muta la entidad en memoria; el repositorio se mockea.
 */
class LoginAttemptServiceTest {

    private UsuarioRepository usuarioRepository;
    private LoginAttemptService servicio;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        usuarioRepository = mock(UsuarioRepository.class);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        AuthProperties props = new AuthProperties();
        props.setMaxIntentos(3);
        props.setBloqueoNivel1Segundos(60);
        props.setBloqueoNivel2Segundos(600);
        props.setMaxNivel(2);

        servicio = new LoginAttemptService(usuarioRepository, props, mock(OutboxService.class));

        usuario = Usuario.builder()
                .id(1)
                .email("user@test.com")
                .password("x")
                .activo(true)
                .rol(Rol.builder().id(2).nombre("CLIENTE").build())
                .intentosFallidos(0)
                .nivelBloqueo((short) 0)
                .build();
    }

    @Test
    @DisplayName("BR-A03: fallo 1 devuelve 2 intentos restantes (401)")
    void primerFallo() {
        int restantes = servicio.registrarFallo(usuario, "127.0.0.1", "junit");
        assertThat(restantes).isEqualTo(2);
        assertThat(usuario.getIntentosFallidos()).isEqualTo(1);
        assertThat(usuario.getBloqueadoHasta()).isNull();
    }

    @Test
    @DisplayName("BR-A03: fallo 2 devuelve 1 intento restante (401)")
    void segundoFallo() {
        servicio.registrarFallo(usuario, "127.0.0.1", "junit");
        int restantes = servicio.registrarFallo(usuario, "127.0.0.1", "junit");

        assertThat(restantes).isEqualTo(1);
        assertThat(usuario.getIntentosFallidos()).isEqualTo(2);
        assertThat(usuario.getBloqueadoHasta()).isNull();
    }

    @Test
    @DisplayName("BR-A04: fallo 3 activa bloqueo nivel 1 de 60 s (429)")
    void tercerFalloBloqueaUnMinuto() {
        servicio.registrarFallo(usuario, "127.0.0.1", "junit");
        servicio.registrarFallo(usuario, "127.0.0.1", "junit");

        assertThatThrownBy(() -> servicio.registrarFallo(usuario, "127.0.0.1", "junit"))
                .isInstanceOf(CuentaBloqueadaException.class)
                .satisfies(ex -> {
                    CuentaBloqueadaException bloqueo = (CuentaBloqueadaException) ex;
                    assertThat(bloqueo.getNivel()).isEqualTo(1);
                    assertThat(bloqueo.getReintentarEnSegundos()).isBetween(1L, 60L);
                });

        assertThat(usuario.getNivelBloqueo()).isEqualTo((short) 1);
        assertThat(usuario.getBloqueadoHasta()).isAfter(LocalDateTime.now());
        assertThat(usuario.getIntentosFallidos()).isZero();
    }

    @Test
    @DisplayName("BR-A05: tras expirar nivel 1, el siguiente fallo bloquea 600 s")
    void siguienteFalloTrasNivel1BloqueaDiezMinutos() {
        // Simula que ya hubo un bloqueo nivel 1 y expiró.
        usuario.setNivelBloqueo((short) 1);
        usuario.setIntentosFallidos(2);

        assertThatThrownBy(() -> servicio.registrarFallo(usuario, "127.0.0.1", "junit"))
                .isInstanceOf(CuentaBloqueadaException.class)
                .satisfies(ex -> {
                    CuentaBloqueadaException bloqueo = (CuentaBloqueadaException) ex;
                    assertThat(bloqueo.getNivel()).isEqualTo(2);
                    assertThat(bloqueo.getReintentarEnSegundos()).isBetween(1L, 600L);
                });

        assertThat(usuario.getNivelBloqueo()).isEqualTo((short) 2);
    }

    @Test
    @DisplayName("BR-A06: nivel 2 se mantiene en 600 s por cada fallo posterior")
    void nivel2EsTope() {
        usuario.setNivelBloqueo((short) 2);
        usuario.setIntentosFallidos(2);

        assertThatThrownBy(() -> servicio.registrarFallo(usuario, "127.0.0.1", "junit"))
                .isInstanceOf(CuentaBloqueadaException.class)
                .extracting("nivel").isEqualTo(2);

        assertThat(usuario.getNivelBloqueo()).isEqualTo((short) 2);
    }

    @Test
    @DisplayName("BR-A02: bloqueadoHasta futuro bloquea incluso con contraseña correcta")
    void bloqueoActivoImpideEntrar() {
        usuario.setBloqueadoHasta(LocalDateTime.now().plusSeconds(45));
        usuario.setNivelBloqueo((short) 1);

        assertThatThrownBy(() -> servicio.validarNoBloqueado(usuario))
                .isInstanceOf(CuentaBloqueadaException.class)
                .satisfies(ex -> {
                    CuentaBloqueadaException bloqueo = (CuentaBloqueadaException) ex;
                    assertThat(bloqueo.getReintentarEnSegundos()).isBetween(1L, 45L);
                    assertThat(bloqueo.getMotivo()).isEqualTo("BLOQUEO_TEMPORAL");
                });
    }

    @Test
    @DisplayName("BR-A02: bloqueo expirado no impide intentar")
    void bloqueoExpiradoPermiteIntentar() {
        usuario.setBloqueadoHasta(LocalDateTime.now().minusSeconds(5));

        assertThatCode(() -> servicio.validarNoBloqueado(usuario))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("BR-A07: login correcto resetea contador, nivel y bloqueo")
    void loginCorrectoResetea() {
        usuario.setIntentosFallidos(2);
        usuario.setNivelBloqueo((short) 1);
        usuario.setBloqueadoHasta(LocalDateTime.now().minusSeconds(1));

        servicio.registrarExito(usuario);

        assertThat(usuario.getIntentosFallidos()).isZero();
        assertThat(usuario.getNivelBloqueo()).isZero();
        assertThat(usuario.getBloqueadoHasta()).isNull();
        assertThat(usuario.getUltimoLogin()).isNotNull();
    }
}
