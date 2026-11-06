package com.mango.agricultura.job;

import com.mango.agricultura.model.MensajeProcesado;
import com.mango.agricultura.repository.MensajeProcesadoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * BR-M07: idempotencia del consumidor.
 *
 * Registra (mensajeId, consumidor) en la misma transacción que el efecto.
 * La PK compuesta y el manejo de DataIntegrityViolationException cubren la
 * carrera entre dos entregas simultáneas del mismo mensaje.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class IdempotenciaService {

    private final MensajeProcesadoRepository repository;

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean marcarProcesado(String mensajeId, String consumidor) {
        if (mensajeId == null || mensajeId.isBlank()) {
            throw new IllegalArgumentException("El mensaje no tiene messageId");
        }

        MensajeProcesado.Clave clave = new MensajeProcesado.Clave(mensajeId, consumidor);
        if (repository.existsById(clave)) {
            log.debug("Mensaje {} ya procesado por {}", mensajeId, consumidor);
            return false;
        }

        try {
            repository.saveAndFlush(MensajeProcesado.builder()
                    .mensajeId(mensajeId)
                    .consumidor(consumidor)
                    .procesadoEn(LocalDateTime.now())
                    .build());
            return true;
        } catch (DataIntegrityViolationException ex) {
            // Otra entrega concurrente ganó la carrera: el efecto ya ocurrió.
            log.debug("Carrera de idempotencia resuelta para {} / {}", mensajeId, consumidor);
            return false;
        }
    }

    @Transactional(readOnly = true)
    public boolean yaProcesado(String mensajeId, String consumidor) {
        return mensajeId != null
                && repository.existsByMensajeIdAndConsumidor(mensajeId, consumidor);
    }
}
