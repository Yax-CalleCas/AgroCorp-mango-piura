package com.mango.agricultura.service.auth;

import com.mango.agricultura.config.AuthProperties;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.exception.CuentaBloqueadaException;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.service.messaging.EventoEnvelope;
import com.mango.agricultura.service.messaging.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bloqueo progresivo de cuenta (BR-A01..BR-A09).
 *
 * Interpretación vinculante:
 *  - Fallos 1 y 2: 401 con intentosRestantes (2 y 1).
 *  - Fallo 3: bloqueo nivel 1 de 60 s (429).
 *  - Tras expirar nivel 1, el siguiente fallo: bloqueo nivel 2 de 600 s.
 *  - Nivel 2 se mantiene en 600 s por cada fallo posterior (tope).
 *  - Login correcto sin bloqueo activo: reset total.
 *
 * Todo el conteo ocurre con la fila del usuario bloqueada (PESSIMISTIC_WRITE),
 * por lo que 10 peticiones concurrentes no corrompen el contador ni generan
 * dos bloqueos.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LoginAttemptService {

    public static final String MOTIVO_BLOQUEO_TEMPORAL = "BLOQUEO_TEMPORAL";

    private final UsuarioRepository usuarioRepository;
    private final AuthProperties propiedades;
    private final OutboxService outboxService;

    /**
     * Verifica si la cuenta está bloqueada AHORA. Se llama antes de comprobar
     * la contraseña (BR-A02: ni con contraseña correcta se entra).
     *
     * Sin @Transactional: solo lee el estado ya cargado de la entidad. Un
     * límite transaccional aquí marcaría la transacción del login como
     * rollback-only al lanzar el 429, perdiendo el bloqueo persistido.
     */
    public void validarNoBloqueado(Usuario usuario) {
        if (usuario.getBloqueadoHasta() == null) {
            return;
        }
        LocalDateTime ahora = LocalDateTime.now();
        if (usuario.getBloqueadoHasta().isAfter(ahora)) {
            long segundos = Math.max(1,
                    Duration.between(ahora, usuario.getBloqueadoHasta()).toSeconds());
            throw new CuentaBloqueadaException(segundos, usuario.getBloqueadoHasta(),
                    usuario.getNivelBloqueo(), MOTIVO_BLOQUEO_TEMPORAL);
        }
    }

    /**
     * Registra un fallo y aplica la escalada.
     *
     * IMPORTANTE: este método NO lleva @Transactional. Se invoca dentro de la
     * transacción de AuthServiceImpl, que ya tiene bloqueada la fila del
     * usuario. Si tuviera @Transactional(MANDATORY) y lanzara la excepción de
     * bloqueo, Spring marcaría la transacción global como rollback-only y se
     * perdería el contador (BR-A01/A04).
     *
     * @return intentos restantes antes del siguiente bloqueo. Si se activa un
     *         bloqueo, lanza CuentaBloqueadaException.
     */
    public int registrarFallo(Usuario usuario, String ip, String userAgent) {
        LocalDateTime ahora = LocalDateTime.now();

        // Si el bloqueo anterior ya expiró, se conserva el nivel para escalar.
        usuario.setIntentosFallidos(usuario.getIntentosFallidos() + 1);

        int maxIntentos = Math.max(1, propiedades.getMaxIntentos());

        if (usuario.getIntentosFallidos() < maxIntentos) {
            usuarioRepository.save(usuario);
            int restantes = maxIntentos - usuario.getIntentosFallidos();
            publicarLoginFallido(usuario, restantes, ip);
            return restantes;
        }

        // Umbral alcanzado: se activa bloqueo.
        int nivel = calcularNivel(usuario);
        long segundos = nivel == 1
                ? propiedades.getBloqueoNivel1Segundos()
                : propiedades.getBloqueoNivel2Segundos();

        usuario.setNivelBloqueo((short) nivel);
        usuario.setBloqueadoHasta(ahora.plusSeconds(segundos));
        // El contador se reinicia para que, al expirar, un solo fallo vuelva a
        // disparar el bloqueo del siguiente nivel.
        usuario.setIntentosFallidos(0);
        usuarioRepository.save(usuario);

        publicarCuentaBloqueada(usuario, nivel, segundos, ip, userAgent);

        throw new CuentaBloqueadaException(segundos, usuario.getBloqueadoHasta(), nivel,
                MOTIVO_BLOQUEO_TEMPORAL);
    }

    /**
     * Escalada:
     *  - Sin nivel previo (0) → 1 (60 s)
     *  - Nivel 1 → 2 (600 s)
     *  - Nivel 2 → 2 (600 s, tope)
     */
    private int calcularNivel(Usuario usuario) {
        int actual = usuario.getNivelBloqueo();
        int maximo = Math.min(2, Math.max(1, propiedades.getMaxNivel()));
        if (actual <= 0) {
            return 1;
        }
        return Math.min(maximo, actual + 1);
    }

    /** BR-A07: login exitoso sin bloqueo activo resetea contador y nivel. */
    public void registrarExito(Usuario usuario) {
        usuario.setIntentosFallidos(0);
        usuario.setNivelBloqueo((short) 0);
        usuario.setBloqueadoHasta(null);
        usuario.setUltimoLogin(LocalDateTime.now());
        usuarioRepository.save(usuario);
    }

    /** BR-A13: desbloqueo manual por ADMIN. */
    @Transactional
    public Usuario desbloquear(Integer usuarioId, String motivo, Integer actorId) {
        Usuario usuario = usuarioRepository.findByIdForUpdate(usuarioId)
                .orElseThrow(() -> new BusinessException("Usuario no encontrado",
                        HttpStatus.NOT_FOUND, "USUARIO_NO_ENCONTRADO"));

        usuario.setIntentosFallidos(0);
        usuario.setNivelBloqueo((short) 0);
        usuario.setBloqueadoHasta(null);
        usuarioRepository.save(usuario);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("usuarioId", usuario.getId());
        payload.put("emailHash", EmailHash.de(usuario.getEmail()));
        payload.put("motivo", motivo);
        payload.put("actorId", actorId);

        outboxService.encolar("USUARIO", String.valueOf(usuario.getId()),
                EventoEnvelope.Tipo.AUTH_CUENTA_DESBLOQUEADA,
                "admin-" + actorId, payload);

        log.info("Cuenta {} desbloqueada por admin {} (motivo: {})",
                usuario.getId(), actorId, motivo);
        return usuario;
    }

    private void publicarLoginFallido(Usuario usuario, int restantes, String ip) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("usuarioId", usuario.getId());
        payload.put("emailHash", EmailHash.de(usuario.getEmail()));
        payload.put("intentosRestantes", restantes);
        payload.put("ip", ip);

        outboxService.encolar("USUARIO", String.valueOf(usuario.getId()),
                EventoEnvelope.Tipo.AUTH_LOGIN_FALLIDO, null, payload);
    }

    private void publicarCuentaBloqueada(Usuario usuario, int nivel, long segundos,
                                         String ip, String userAgent) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("usuarioId", usuario.getId());
        payload.put("emailHash", EmailHash.de(usuario.getEmail()));
        payload.put("nivel", nivel);
        payload.put("bloqueadoHasta", usuario.getBloqueadoHasta());
        payload.put("duracionSegundos", segundos);

        outboxService.encolar("USUARIO", String.valueOf(usuario.getId()),
                EventoEnvelope.Tipo.AUTH_CUENTA_BLOQUEADA, null, payload);

        log.warn("Cuenta {} bloqueada nivel {} durante {} s (ip={})",
                usuario.getId(), nivel, segundos, ip);
    }
}
