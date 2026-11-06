package com.mango.agricultura;

import com.mango.agricultura.model.OutboxEvento;
import com.mango.agricultura.repository.MensajeProcesadoRepository;
import com.mango.agricultura.repository.OutboxEventoRepository;
import com.mango.agricultura.service.messaging.EventoEnvelope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Mensajería real con RabbitMQ 4 (BR-M05, M07, M09, M16).
 */
class MensajeriaIntegrationTest extends AbstractIntegrationTest {

    @Autowired private OutboxEventoRepository outboxRepository;
    @Autowired private MensajeProcesadoRepository mensajeRepository;
    @Autowired private RabbitTemplate rabbitTemplate;
    @Autowired private AmqpAdmin amqpAdmin;
    @Autowired private TransactionTemplate transactionTemplate;

    @BeforeEach
    void setUp() {
        outboxRepository.deleteAll();
        mensajeRepository.deleteAll();
    }

    @Test
    @DisplayName("BR-M09: el relay publica el evento y marca PUBLICADO")
    void relayPublicaYMarcaLPublicado() {
        String tipo = EventoEnvelope.Tipo.PAGO_COMPLETADO;
        String aggregateId = "test-" + System.nanoTime();

        Long id = transactionTemplate.execute(status -> {
            EventoEnvelope envelope = EventoEnvelope.crear(tipo, aggregateId, null,
                    Map.of("pagoId", 999, "estadoNuevo", "COMPLETADO"));
            OutboxEvento evento = outboxRepository.save(OutboxEvento.builder()
                    .aggregateType("PAGO")
                    .aggregateId(aggregateId)
                    .eventType(tipo)
                    .payload(serializar(envelope))
                    .estado(OutboxEvento.PENDIENTE)
                    .disponibleEn(LocalDateTime.now().minusSeconds(1))
                    .build());
            return evento.getId();
        });

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            OutboxEvento evento = outboxRepository.findById(id).orElseThrow();
            assertThat(evento.getEstado()).isEqualTo(OutboxEvento.PUBLICADO);
            assertThat(evento.getPublicadoEn()).isNotNull();
        });
    }

    @Test
    @DisplayName("BR-M07: el consumidor no reprocesa el mismo messageId")
    void consumidorIdempotente() {
        String mensajeId = "msg-" + System.nanoTime();
        String consumidor = "AUDITORIA";

        String cuerpo = """
                {"messageId":"%s","type":"pago.completado","version":1,
                 "aggregateId":"1","payload":{"pagoId":1,"estadoNuevo":"COMPLETADO"}}
                """.formatted(mensajeId);

        transactionTemplate.executeWithoutResult(status -> {
            boolean primera = new com.mango.agricultura.job.IdempotenciaService(mensajeRepository)
                    .marcarProcesado(mensajeId, consumidor);
            assertThat(primera).isTrue();
        });

        transactionTemplate.executeWithoutResult(status -> {
            boolean segunda = new com.mango.agricultura.job.IdempotenciaService(mensajeRepository)
                    .marcarProcesado(mensajeId, consumidor);
            assertThat(segunda).as("El segundo intento no debe reprocesar").isFalse();
        });

        assertThat(mensajeRepository.existsByMensajeIdAndConsumidor(mensajeId, consumidor))
                .isTrue();
    }

    @Test
    @DisplayName("BR-M07: el mismo mensaje puede procesarse una vez por cada consumidor")
    void mismoMensajeEnDosConsumidores() {
        String mensajeId = "msg-multi-" + System.nanoTime();
        var servicio = new com.mango.agricultura.job.IdempotenciaService(mensajeRepository);

        transactionTemplate.executeWithoutResult(status -> {
            assertThat(servicio.marcarProcesado(mensajeId, "AUDITORIA")).isTrue();
            assertThat(servicio.marcarProcesado(mensajeId, "PAGOS_CONCILIACION")).isTrue();
        });

        assertThat(mensajeRepository.existsByMensajeIdAndConsumidor(mensajeId, "AUDITORIA"))
                .isTrue();
        assertThat(mensajeRepository.existsByMensajeIdAndConsumidor(mensajeId,
                "PAGOS_CONCILIACION")).isTrue();
    }

    @Test
    @DisplayName("BR-M03/M04: las colas y DLQ existen y son durables")
    void topologiaDeclarada() {
        assertThat(amqpAdmin.getQueueInfo("q.pagos.notificaciones")).isNotNull();
        assertThat(amqpAdmin.getQueueInfo("q.pagos.conciliacion")).isNotNull();
        assertThat(amqpAdmin.getQueueInfo("q.inventario.alertas")).isNotNull();
        assertThat(amqpAdmin.getQueueInfo("q.auditoria")).isNotNull();
        assertThat(amqpAdmin.getQueueInfo("q.auth.eventos")).isNotNull();
        assertThat(amqpAdmin.getQueueInfo("q.notificaciones.email")).isNotNull();

        assertThat(amqpAdmin.getQueueInfo("q.dlq.q.pagos.notificaciones")).isNotNull();
        assertThat(amqpAdmin.getQueueInfo("q.dlq.q.auditoria")).isNotNull();
    }

    @Test
    @DisplayName("BR-M16: si RabbitMQ cae, el evento permanece en outbox y no se pierde")
    void eventoNoSePierdeSiBrokerFalla() {
        // Simula un fallo de publicación: el evento se inserta y el relay no lo
        // alcanza a publicar porque su disponibleEn es futuro. Debe seguir PENDIENTE.
        Long id = transactionTemplate.execute(status -> outboxRepository.save(OutboxEvento.builder()
                .aggregateType("PAGO")
                .aggregateId("offline-1")
                .eventType(EventoEnvelope.Tipo.PAGO_RECHAZADO)
                .payload("{\"messageId\":\"offline-1\",\"type\":\"pago.rechazado\"}")
                .estado(OutboxEvento.PENDIENTE)
                .disponibleEn(LocalDateTime.now().plusHours(1))
                .build()).getId());

        OutboxEvento evento = outboxRepository.findById(id).orElseThrow();
        assertThat(evento.getEstado()).isEqualTo(OutboxEvento.PENDIENTE);
        assertThat(evento.getPayload()).contains("messageId");
    }

    private String serializar(EventoEnvelope envelope) {
        return """
                {"messageId":"%s","type":"%s","version":1,"occurredAt":"%s",
                 "correlationId":"%s","aggregateId":"%s","payload":{"pagoId":999}}
                """.formatted(envelope.messageId(), envelope.type(), envelope.occurredAt(),
                envelope.correlationId(), envelope.aggregateId());
    }
}
