package com.mango.agricultura.job;

import com.mango.agricultura.model.Pago;
import com.mango.agricultura.repository.PagoRepository;
import com.mango.agricultura.service.payment.PagoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * BR-P07: expira los pagos cuyo QR venció sin comprobante.
 *
 * El bloqueo PESSIMISTIC_WRITE de la consulta evita que dos instancias en
 * cluster procesen el mismo pago.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PagoExpiracionJob {

    private final PagoRepository pagoRepository;
    private final PagoService pagoService;

    @Scheduled(fixedDelayString = "${app.pago.expiracion-job-ms:60000}")
    @Transactional
    public void expirarVencidos() {
        List<Pago> vencidos = pagoRepository.findVencidosParaExpirar(LocalDateTime.now());
        int expirados = 0;

        for (Pago pago : vencidos) {
            if (pagoService.expirarSiCorresponde(pago)) {
                expirados++;
            }
        }

        if (expirados > 0) {
            log.info("Job de expiración: {} pago(s) marcados EXPIRADO", expirados);
        }
    }
}
