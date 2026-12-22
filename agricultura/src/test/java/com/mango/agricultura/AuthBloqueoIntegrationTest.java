package com.mango.agricultura;

import com.mango.agricultura.dto.LoginRequestDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.exception.CuentaBloqueadaException;
import com.mango.agricultura.model.Rol;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.IntentoLoginRepository;
import com.mango.agricultura.repository.OutboxEventoRepository;
import com.mango.agricultura.repository.RolRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.service.AuthService;
import com.mango.agricultura.service.auth.LoginAttemptService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Bloqueo progresivo real contra PostgreSQL (BR-A01..A09).
 */
class AuthBloqueoIntegrationTest extends AbstractIntegrationTest {

    @Autowired private AuthService authService;
    @Autowired private LoginAttemptService loginAttemptService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private RolRepository rolRepository;
    @Autowired private IntentoLoginRepository intentoLoginRepository;
    @Autowired private OutboxEventoRepository outboxRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private static final String EMAIL = "bloqueo@test.com";
    private static final String PASSWORD = "correcta123";

    @BeforeEach
    void setUp() {
        outboxRepository.deleteAll();
        // intento_login es inmutable por trigger (BR-A12): NO se limpia.
        // Para aislar el bloqueo por cuenta del throttling por IP, las pruebas
        // de integración elevan app.auth.ip-max-fallos (ver AbstractIntegrationTest).
        usuarioRepository.deleteAll();
        rolRepository.deleteAll();

        Rol rol = rolRepository.save(Rol.builder().nombre("CLIENTE").build());
        usuarioRepository.save(Usuario.builder()
                .nombre("Usuario Bloqueo")
                .email(EMAIL)
                .password(passwordEncoder.encode(PASSWORD))
                .activo(true)
                .rol(rol)
                .intentosFallidos(0)
                .nivelBloqueo((short) 0)
                .build());
    }

    @Test
    @DisplayName("BR-A03: fallos 1 y 2 → 401 con intentos restantes 2 y 1")
    void fallosUnoYDos() {
        assertThatThrownBy(() -> login("mala"))
                .isInstanceOf(BusinessException.class)
                .extracting("intentosRestantes").isEqualTo(2);

        assertThatThrownBy(() -> login("mala"))
                .isInstanceOf(BusinessException.class)
                .extracting("intentosRestantes").isEqualTo(1);

        assertThat(usuarioRepository.findByEmailIgnoreCase(EMAIL).orElseThrow()
                .getBloqueadoHasta()).isNull();
    }

    @Test
    @DisplayName("BR-A04: tercer fallo → 429 nivel 1 y bloqueo de ~60 s")
    void tercerFalloBloquea() {
        loginFallido();
        loginFallido();

        assertThatThrownBy(() -> login("mala"))
                .isInstanceOf(CuentaBloqueadaException.class)
                .satisfies(ex -> {
                    CuentaBloqueadaException bloqueo = (CuentaBloqueadaException) ex;
                    assertThat(bloqueo.getNivel()).isEqualTo(1);
                    assertThat(bloqueo.getReintentarEnSegundos()).isBetween(1L, 60L);
                });

        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();
        assertThat(usuario.getNivelBloqueo()).isEqualTo((short) 1);
        assertThat(usuario.getBloqueadoHasta()).isAfter(LocalDateTime.now());
    }

    @Test
    @DisplayName("BR-A02: login correcto durante bloqueo → 429 (no entra)")
    void loginCorrectoDuranteBloqueoFalla() {
        loginFallido();
        assertThat(usuarioRepository.findByEmailIgnoreCase(EMAIL).orElseThrow()
                .getIntentosFallidos()).as("tras fallo 1").isEqualTo(1);

        loginFallido();
        assertThat(usuarioRepository.findByEmailIgnoreCase(EMAIL).orElseThrow()
                .getIntentosFallidos()).as("tras fallo 2").isEqualTo(2);

        loginFallido();
        Usuario trasTercero = usuarioRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();
        assertThat(trasTercero.getNivelBloqueo()).as("nivel tras fallo 3").isEqualTo((short) 1);
        assertThat(trasTercero.getBloqueadoHasta()).as("bloqueadoHasta tras fallo 3").isNotNull();

        assertThatThrownBy(() -> login(PASSWORD))
                .isInstanceOf(CuentaBloqueadaException.class);
    }

    @Test
    @DisplayName("BR-A07: login correcto sin bloqueo resetea contador y nivel")
    void loginCorrectoResetea() {
        loginFallido();

        authService.login(LoginRequestDto.builder().email(EMAIL).password(PASSWORD).build());

        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();
        assertThat(usuario.getIntentosFallidos()).isZero();
        assertThat(usuario.getNivelBloqueo()).isZero();
        assertThat(usuario.getBloqueadoHasta()).isNull();
        assertThat(usuario.getUltimoLogin()).isNotNull();
    }

    @Test
    @DisplayName("BR-A08: email inexistente devuelve el MISMO status y mensaje")
    void emailInexistenteMismoMensaje() {
        String esperado = "Correo o contraseña incorrectos";

        assertThatThrownBy(() -> login("mala"))
                .isInstanceOf(BusinessException.class)
                .hasMessage(esperado);

        assertThatThrownBy(() -> authService.login(LoginRequestDto.builder()
                .email("no-existe@test.com").password("mala").build()))
                .isInstanceOf(BusinessException.class)
                .hasMessage(esperado);
    }

    @Test
    @DisplayName("H14: un login con correo inexistente deja fila en intento_login tras el 401")
    void loginInexistentePersisteAuditoria() {
        String email = "no-existe-" + System.nanoTime() + "@test.com";
        String hash = com.mango.agricultura.service.auth.EmailHash.de(email);
        LocalDateTime desde = LocalDateTime.now().minusMinutes(5);

        long antes = intentoLoginRepository
                .countByEmailHashAndExitoFalseAndCreadoEnAfter(hash, desde);

        assertThatThrownBy(() -> authService.login(LoginRequestDto.builder()
                .email(email).password("mala").build()))
                .isInstanceOf(BusinessException.class);

        // La transacción del login hizo rollback del 401, pero la auditoría se
        // guardó en REQUIRES_NEW.
        long despues = intentoLoginRepository
                .countByEmailHashAndExitoFalseAndCreadoEnAfter(hash, desde);
        assertThat(despues).isEqualTo(antes + 1);
    }

    @Test
    @DisplayName("BR-A09: 10 intentos concurrentes mantienen el contador íntegro")
    void concurrenciaNoCorrompeContador() throws Exception {
        int hilos = 10;
        CountDownLatch inicio = new CountDownLatch(1);
        AtomicInteger bloqueos = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(hilos);

        for (int i = 0; i < hilos; i++) {
            pool.submit(() -> {
                try {
                    inicio.await();
                    authService.login(LoginRequestDto.builder()
                            .email(EMAIL).password("mala").build());
                } catch (CuentaBloqueadaException ex) {
                    bloqueos.incrementAndGet();
                } catch (Exception ignored) {
                    // 401 esperado
                }
            });
        }

        inicio.countDown();
        pool.shutdown();
        pool.awaitTermination(60, TimeUnit.SECONDS);

        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(EMAIL).orElseThrow();

        // No puede quedar en un estado imposible: o está bloqueado, o el
        // contador refleja exactamente los fallos que no llegaron al umbral.
        assertThat(bloqueos.get()).as("Al menos un bloqueo debe haberse activado").isGreaterThan(0);
        assertThat(usuario.getNivelBloqueo()).as("Nivel máximo 2").isLessThanOrEqualTo((short) 2);
        assertThat(usuario.getIntentosFallidos()).isLessThan(3);
        assertThat(usuario.getBloqueadoHasta()).isNotNull();
    }

    @Test
    @DisplayName("BR-A13: un ADMIN desbloquea y el usuario vuelve a entrar")
    void adminDesbloquea() {
        loginFallido();
        loginFallido();
        loginFallido();

        Integer usuarioId = usuarioRepository.findByEmailIgnoreCase(EMAIL).orElseThrow().getId();
        loginAttemptService.desbloquear(usuarioId, "Soporte verificó identidad", 1);

        var respuesta = authService.login(LoginRequestDto.builder()
                .email(EMAIL).password(PASSWORD).build());

        assertThat(respuesta.getAccessToken()).isNotBlank();
        assertThat(usuarioRepository.findByEmailIgnoreCase(EMAIL).orElseThrow()
                .getBloqueadoHasta()).isNull();
    }

    private void login(String password) {
        authService.login(LoginRequestDto.builder().email(EMAIL).password(password).build());
    }

    private void loginFallido() {
        try {
            login("mala");
        } catch (RuntimeException ignored) {
            // 401 esperado
        }
    }
}
