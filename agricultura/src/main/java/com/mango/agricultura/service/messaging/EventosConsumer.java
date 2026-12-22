package com.mango.agricultura.service.messaging;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.mango.agricultura.job.IdempotenciaService;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Consumidores de las colas durables (BR-M03/M06/M07).
 *
 * - Ack manual (H13): cada mensaje se confirma con basicAck tras procesarlo y
 *   se rechaza con basicNack sin reencolar cuando falla, de modo que la DLX de
 *   la cola lo envía a su DLQ (sin bucles de requeue infinito).
 * - Prefetch 10 (configurado en application.yaml).
 * - Idempotencia por messageId en mensaje_procesado.
 * - Los consumidores de este proyecto solo registran/observan: no vuelven a
 *   aprobar pagos, de modo que un mensaje duplicado no puede alterar saldos.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.rabbit.enabled", havingValue = "true", matchIfMissing = true)
public class EventosConsumer {

    private static final long[] BACKOFF_SEGUNDOS = {5, 30, 300};

    private final IdempotenciaService idempotencia;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = "q.pagos.notificaciones")
    @Transactional
    public void pagosNotificaciones(Message message, Channel channel) throws IOException {
        procesar("q.pagos.notificaciones", "PAGOS_NOTIFICACIONES", message, channel);
    }

    @RabbitListener(queues = "q.pagos.conciliacion")
    @Transactional
    public void pagosConciliacion(Message message, Channel channel) throws IOException {
        procesar("q.pagos.conciliacion", "PAGOS_CONCILIACION", message, channel);
    }

    @RabbitListener(queues = "q.inventario.alertas")
    @Transactional
    public void inventarioAlertas(Message message, Channel channel) throws IOException {
        procesar("q.inventario.alertas", "INVENTARIO_ALERTAS", message, channel);
    }

    @RabbitListener(queues = "q.auditoria")
    @Transactional
    public void auditoria(Message message, Channel channel) throws IOException {
        procesar("q.auditoria", "AUDITORIA", message, channel);
    }

    @RabbitListener(queues = "q.auth.eventos")
    @Transactional
    public void authEventos(Message message, Channel channel) throws IOException {
        procesar("q.auth.eventos", "AUTH_EVENTOS", message, channel);
    }

    @RabbitListener(queues = "q.notificaciones.email")
    @Transactional
    public void notificacionesEmail(Message message, Channel channel) throws IOException {
        procesar("q.notificaciones.email", "NOTIFICACIONES_EMAIL", message, channel);
    }

    /**
     * Procesa el mensaje de forma idempotente y confirma o rechaza el delivery.
     * Un fallo va a la DLQ (basicNack sin requeue), nunca a un bucle infinito.
     */
    private void procesar(String cola, String consumidor, Message message, Channel channel)
            throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();

        try {
            manejar(cola, consumidor, message);
        } catch (Exception ex) {
            log.error("[{}] Error procesando el mensaje; se envía a la DLQ: {}",
                    consumidor, ex.getMessage(), ex);
            channel.basicNack(deliveryTag, false, false);
            return;
        }

        channel.basicAck(deliveryTag, false);
    }

    private void manejar(String cola, String consumidor, Message message) throws IOException {
        String cuerpo = new String(message.getBody(), StandardCharsets.UTF_8);
        JsonNode json = leer(cuerpo);
        String mensajeId = json.path("messageId").asText(null);

        if (mensajeId == null || mensajeId.isBlank()) {
            log.warn("[{}] Mensaje sin messageId: se descarta para evitar bucles", consumidor);
            return;
        }

        if (idempotencia.yaProcesado(mensajeId, consumidor)) {
            log.debug("[{}] Mensaje {} ya procesado; ack sin reprocesar", consumidor, mensajeId);
            return;
        }

        // Efecto de negocio del consumidor. En este sistema las notificaciones
        // y la auditoría son observacionales: no modifican pagos ni saldos.
        log.info("[{}] Evento {} tipo={} agregado={}", consumidor, mensajeId,
                json.path("type").asText("?"), json.path("aggregateId").asText("?"));

        boolean primeraVez = idempotencia.marcarProcesado(mensajeId, consumidor);
        if (!primeraVez) {
            log.debug("[{}] Carrera de idempotencia resuelta para {}", consumidor, mensajeId);
        }
    }

    /**
     * Calcula la cola de reintento según los rechazos previos registrados por
     * RabbitMQ en la cabecera x-death.
     */
    public static String colaReintento(String colaOriginal, long intentosPrevios) {
        int indice = (int) Math.min(intentosPrevios, BACKOFF_SEGUNDOS.length - 1);
        return "q.retry." + colaOriginal + "." + BACKOFF_SEGUNDOS[indice];
    }

    public static Map<String, Object> metadatosReintento(Message message) {
        Object death = message.getMessageProperties().getHeaders().get("x-death");
        long intentos = 0;
        if (death instanceof java.util.List<?> lista) {
            intentos = lista.size();
        }
        return Map.of("intentosPrevios", intentos,
                "colaReintento", colaReintento(
                        message.getMessageProperties().getConsumerQueue(), intentos));
    }

    private JsonNode leer(String cuerpo) throws IOException {
        return objectMapper.readTree(cuerpo);
    }
}
