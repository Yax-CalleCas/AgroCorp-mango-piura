package com.mango.agricultura.service.messaging;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.mango.agricultura.config.RabbitPropertiesCustom;
import com.mango.agricultura.dto.DlqMensajeDto;
import com.mango.agricultura.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * Administración de DLQ (BR-M12): listar y reprocesar.
 *
 * El mensaje muerto se reinyecta al exchange principal con su routing key
 * original y su messageId; los consumidores son idempotentes, así que un
 * reproceso no duplica efectos.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DlqAdminService {

    private final RabbitTemplate rabbitTemplate;
    private final AmqpAdmin amqpAdmin;
    private final RabbitPropertiesCustom properties;
    private final ObjectMapper objectMapper;

    public List<DlqMensajeDto> listar() {
        List<DlqMensajeDto> mensajes = new ArrayList<>();

        for (RabbitPropertiesCustom.Cola cola : properties.getColas()) {
            String dlq = properties.getDlqSuffix() + cola.getNombre();
            try {
                var info = amqpAdmin.getQueueInfo(dlq);
                if (info == null || info.getMessageCount() <= 0) {
                    continue;
                }
                int limite = (int) Math.min(info.getMessageCount(), 50);
                for (int i = 0; i < limite; i++) {
                    Message message = rabbitTemplate.receive(dlq, 200);
                    if (message == null) {
                        break;
                    }
                    mensajes.add(toDto(dlq, message));
                }
            } catch (Exception ex) {
                log.warn("No se pudo leer la DLQ {}: {}", dlq, ex.getMessage());
            }
        }
        return mensajes;
    }

    public DlqMensajeDto reprocesar(String id) {
        // El id es Base64(cola|messageId) generado en listar().
        String[] partes = new String(Base64.getUrlDecoder().decode(id), StandardCharsets.UTF_8)
                .split("\\|", 2);
        if (partes.length != 2) {
            throw new BusinessException("Identificador de mensaje DLQ inválido",
                    HttpStatus.BAD_REQUEST, "DLQ_ID_INVALIDO");
        }

        String cola = partes[0];
        String messageId = partes[1];
        String dlq = properties.getDlqSuffix() + cola;

        Message encontrado = null;
        int maximo = 200;
        for (int i = 0; i < maximo; i++) {
            Message message = rabbitTemplate.receive(dlq, 100);
            if (message == null) {
                break;
            }
            if (messageId.equals(message.getMessageProperties().getMessageId())) {
                encontrado = message;
                break;
            }
            // No es el buscado: se devuelve a la DLQ para no perderlo.
            rabbitTemplate.send(dlq, message);
        }

        if (encontrado == null) {
            throw new BusinessException("El mensaje ya no está en la DLQ",
                    HttpStatus.NOT_FOUND, "MENSAJE_NO_ENCONTRADO");
        }

        String routingKey = encontrado.getMessageProperties().getReceivedRoutingKey();
        if (routingKey == null || routingKey.isBlank()) {
            routingKey = encontrado.getMessageProperties().getHeader("eventType");
        }
        if (routingKey == null || routingKey.isBlank()) {
            rabbitTemplate.send(dlq, encontrado);
            throw new BusinessException("El mensaje no tiene routing key; se devolvió a la DLQ",
                    HttpStatus.UNPROCESSABLE_ENTITY, "ROUTING_KEY_AUSENTE");
        }

        rabbitTemplate.send(properties.getExchange(), routingKey, encontrado);
        log.info("Mensaje {} reprocesado desde {} a {}", messageId, dlq, routingKey);

        return toDto(dlq, encontrado);
    }

    private DlqMensajeDto toDto(String dlq, Message message) {
        String cuerpo = new String(message.getBody(), StandardCharsets.UTF_8);
        String eventType = message.getMessageProperties().getHeader("eventType");

        if (eventType == null) {
            try {
                JsonNode json = objectMapper.readTree(cuerpo);
                eventType = json.path("type").asText(null);
            } catch (Exception ignored) {
                // El cuerpo puede no ser JSON: se deja el tipo en null.
            }
        }

        String messageId = message.getMessageProperties().getMessageId();
        String id = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(((dlq + "|" + (messageId != null ? messageId : ""))
                        .getBytes(StandardCharsets.UTF_8)));

        return DlqMensajeDto.builder()
                .id(id)
                .cola(dlq)
                .routingKey(message.getMessageProperties().getReceivedRoutingKey())
                .eventType(eventType)
                .motivo(String.valueOf(message.getMessageProperties().getHeaders()
                        .getOrDefault("x-death", "SIN_MOTIVO")))
                .recibidoEn(LocalDateTime.now())
                .payload(cuerpo.length() > 4000 ? cuerpo.substring(0, 4000) : cuerpo)
                .build();
    }
}
