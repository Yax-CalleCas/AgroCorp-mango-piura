package com.mango.agricultura.service.auth;

import com.mango.agricultura.config.AuthProperties;
import com.mango.agricultura.model.IntentoLogin;
import com.mango.agricultura.repository.IntentoLoginRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * BR-A10/A16: rate limit por IP.
 *
 * Se aplica como throttling temporal, NO como bloqueo de cuenta: así un
 * atacante desde una IP no puede dejar fuera a un usuario legítimo.
 */
@Service
@RequiredArgsConstructor
public class IpRateLimitService {

    private final IntentoLoginRepository intentoRepository;
    private final AuthProperties propiedades;

    /** Segundos de espera si la IP superó el umbral de fallos; 0 si puede pasar. */
    @Transactional(readOnly = true)
    public long segundosBloqueo(String ip) {
        if (ip == null) {
            return 0;
        }
        LocalDateTime desde = LocalDateTime.now().minusMinutes(propiedades.getIpVentanaMinutos());
        long fallos = intentoRepository.countByIpAndExitoFalseAndCreadoEnAfter(ip, desde);

        if (fallos < propiedades.getIpMaxFallos()) {
            return 0;
        }

        // El throttling dura ipBloqueoMinutos desde el último fallo contabilizado.
        var ultimos = intentoRepository
                .findByIpAndExitoFalseAndCreadoEnAfterOrderByCreadoEnAsc(ip, desde);
        if (ultimos.isEmpty()) {
            return 0;
        }
        LocalDateTime ultimo = ultimos.get(ultimos.size() - 1).getCreadoEn();
        LocalDateTime hasta = ultimo.plusMinutes(propiedades.getIpBloqueoMinutos());

        if (hasta.isBefore(LocalDateTime.now())) {
            return 0;
        }
        return Math.max(1, java.time.Duration.between(LocalDateTime.now(), hasta).toSeconds());
    }

    /** BR-A16: registros por IP y hora. */
    @Transactional(readOnly = true)
    public boolean registroPermitido(String ip) {
        if (ip == null) {
            return true;
        }
        LocalDateTime desde = LocalDateTime.now().minusMinutes(propiedades.getIpVentanaMinutos());
        return intentoRepository.countByIpAndCreadoEnAfter(ip, desde)
                < propiedades.getRegistroMaxPorIp();
    }

    /**
     * Registra el intento. Se ejecuta dentro de la transacción del login; el
     * login usa noRollbackFor para que el 401 no borre la auditoría (BR-A12).
     */
    public void registrar(String emailHash, String ip, String userAgent,
                          boolean exito, String motivo) {
        intentoRepository.save(IntentoLogin.builder()
                .emailHash(emailHash)
                .ip(ip)
                .userAgent(truncar(userAgent, 500))
                .exito(exito)
                .motivo(motivo)
                .build());
    }

    private String truncar(String texto, int maximo) {
        if (texto == null) {
            return null;
        }
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
