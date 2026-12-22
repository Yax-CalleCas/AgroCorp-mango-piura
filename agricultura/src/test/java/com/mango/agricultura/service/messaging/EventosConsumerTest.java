package com.mango.agricultura.service.messaging;

import com.mango.agricultura.job.IdempotenciaService;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * H13: ack manual en éxito y nack a DLQ cuando el mensaje falla.
 */
class EventosConsumerTest {

    private IdempotenciaService idempotencia;
    private EventosConsumer consumer;

    @BeforeEach
    void setUp() {
        idempotencia = mock(IdempotenciaService.class);
        consumer = new EventosConsumer(idempotencia, JsonMapper.builder().build());
    }

    @Test
    @DisplayName("Procesa OK → basicAck y nunca basicNack")
    void ackEnExito() throws Exception {
        when(idempotencia.yaProcesado("m-1", "AUDITORIA")).thenReturn(false);
        when(idempotencia.marcarProcesado("m-1", "AUDITORIA")).thenReturn(true);

        Channel channel = mock(Channel.class);
        consumer.auditoria(mensaje("{\"messageId\":\"m-1\"}"), channel);

        verify(channel).basicAck(7L, false);
        verify(channel, never()).basicNack(7L, false, false);
    }

    @Test
    @DisplayName("Mensaje ya procesado también se ackea")
    void ackSiYaProcesado() throws Exception {
        when(idempotencia.yaProcesado("m-1", "AUDITORIA")).thenReturn(true);

        Channel channel = mock(Channel.class);
        consumer.auditoria(mensaje("{\"messageId\":\"m-1\"}"), channel);

        verify(channel).basicAck(7L, false);
        verify(idempotencia, never()).marcarProcesado(anyString(), anyString());
    }

    @Test
    @DisplayName("Fallo al procesar → basicNack sin requeue (va a la DLQ)")
    void nackEnError() throws Exception {
        Channel channel = mock(Channel.class);
        consumer.auditoria(mensaje("{esto-no-es-json"), channel);

        verify(channel).basicNack(7L, false, false);
        verify(channel, never()).basicAck(anyLong(), eq(false));
    }

    private Message mensaje(String cuerpo) {
        MessageProperties propiedades = new MessageProperties();
        propiedades.setDeliveryTag(7L);
        propiedades.setConsumerQueue("q.auditoria");
        return new Message(cuerpo.getBytes(StandardCharsets.UTF_8), propiedades);
    }
}
