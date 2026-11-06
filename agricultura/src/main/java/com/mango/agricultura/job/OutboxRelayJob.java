package com.mango.agricultura.job;

import com.mango.agricultura.model.OutboxEvento;
import com.mango.agricultura.repository.OutboxEventoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Relay del outbox (BR-M09).
 *
 * Cada 2 segundos toma hasta 50 eventos PENDIENTES con
 * {@code FOR UPDATE SKIP LOCKED}, los publica con publisher confirm y los
 * marca PUBLICADO. Si RabbitMQ no está disponible, el evento permanece en
 * outbox con backoff exponencial y la transacción de negocio ya respondió.
 *
 * Tras 10 intentos pasa a FALLIDO y queda visible para administración.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.rabbit.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelayJob {

    private static final int LOTE = 50;
    private static final int MAX_INTENTOS = 10;

    private final OutboxEventoRepository outboxRepository;
    private final RabbitTemplate rabbitTemplate;

    @Value("${app.rabbit.exchange:agrocorp.eventos}")
    private String exchange;

    @Scheduled(fixedDelayString = "${app.rabbit.outbox-relay-ms:2000}")
    @Transactional
    public void publicarPendientes() {
        List<OutboxEvento> pendientes;
        try {
            pendientes = outboxRepository.findPendientesParaPublicar(LocalDateTime.now(), LOTE);
        } catch (Exception ex) {
            log.error("No se pudo leer el outbox: {}", ex.getMessage());
            return;
        }

        for (OutboxEvento evento : pendientes) {
            try {
                publicar(evento);
                evento.setEstado(OutboxEvento.PUBLICADO);
                evento.setPublicadoEn(LocalDateTime.now());
                evento.setUltimoError(null);
            } catch (Exception ex) {
                registrarFallo(evento, ex);
            }
            outboxRepository.save(evento);
        }
    }

    private void publicar(OutboxEvento evento) throws Exception {
        Message message = MessageBuilder
                .withBody(evento.getPayload().getBytes(StandardCharsets.UTF_8))
                .setContentType("application/json")
                .setContentEncoding("UTF-8")
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .setMessageId(evento.getId().toString())
                .setHeader("eventType", evento.getEventType())
                .setHeader("aggregateType", evento.getAggregateType())
                .setHeader("aggregateId", evento.getAggregateId())
                .build();

        CorrelationData correlation = new CorrelationData(evento.getId().toString());
        rabbitTemplate.send(exchange, evento.getEventType(), message, correlation);

        CorrelationData.Confirm confirm = correlation.getFuture().get(10, TimeUnit.SECONDS);
        if (confirm == null || !confirm.isAck()) {
            throw new IllegalStateException("RabbitMQ no confirmó la publicación: "
                    + (confirm != null ? confirm.getReason() : "sin respuesta"));
        }
    }

    private void registrarFallo(OutboxEvento evento, Exception ex) {
        int intentos = evento.getIntentos() + 1;
        evento.setIntentos(intentos);
        evento.setUltimoError(truncar(ex.getMessage(), 500));

        if (intentos >= MAX_INTENTOS) {
            evento.setEstado(OutboxEvento.FALLIDO);
            log.error("Outbox {} ({}) FALLIDO tras {} intentos: {}", evento.getId(),
                    evento.getEventType(), intentos, ex.getMessage());
            return;
        }

        // Backoff: 2^intentos segundos, máximo 5 minutos.
        long esperaSegundos = Math.min(300, (long) Math.pow(2, intentos));
        evento.setDisponibleEn(LocalDateTime.now().plusSeconds(esperaSegundos));
        log.warn("Outbox {} ({}) falló (intento {}); reintento en {} s: {}", evento.getId(),
                evento.getEventType(), intentos, esperaSegundos, ex.getMessage());
    }

    private String truncar(String texto, int maximo) {
        if (texto == null) {
            return null;
        }
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
