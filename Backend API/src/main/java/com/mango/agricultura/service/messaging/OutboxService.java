package com.mango.agricultura.service.messaging;

import tools.jackson.databind.ObjectMapper;
import com.mango.agricultura.model.OutboxEvento;
import com.mango.agricultura.repository.OutboxEventoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * BR-M09: TRANSACTIONAL OUTBOX.
 *
 * El evento se escribe en la MISMA transacción que el cambio de estado del
 * pago. NUNCA se publica a RabbitMQ dentro de la transacción de negocio; de
 * eso se encarga OutboxRelayJob.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxService {

    private final OutboxEventoRepository outboxRepository;
    private final ObjectMapper objectMapper;

    /**
     * Encola un evento dentro de la transacción actual.
     * Si la transacción de negocio hace rollback, el evento desaparece con ella.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void encolar(String aggregateType, String aggregateId, String eventType,
                        String correlationId, Map<String, Object> payload) {
        EventoEnvelope envelope = EventoEnvelope.crear(eventType, aggregateId, correlationId, payload);

        OutboxEvento evento = OutboxEvento.builder()
                .aggregateType(aggregateType)
                .aggregateId(aggregateId)
                .eventType(eventType)
                .payload(serializar(envelope))
                .estado(OutboxEvento.PENDIENTE)
                .disponibleEn(LocalDateTime.now())
                .build();

        outboxRepository.save(evento);
        log.debug("Outbox encolado: {} aggregate={}:{}", eventType, aggregateType, aggregateId);
    }

    private String serializar(EventoEnvelope envelope) {
        try {
            return objectMapper.writeValueAsString(envelope);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo serializar el evento de outbox", ex);
        }
    }
}
