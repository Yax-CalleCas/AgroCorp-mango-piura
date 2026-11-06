package com.mango.agricultura.service.payment;

import com.mango.agricultura.model.Pago;
import com.mango.agricultura.model.PagoEvento;
import com.mango.agricultura.repository.PagoEventoRepository;
import com.mango.agricultura.service.messaging.EventoEnvelope;
import com.mango.agricultura.service.messaging.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registra el evento inmutable de cambio de estado y encola su publicación.
 *
 * BR-P18 + BR-M09: ambas escrituras ocurren en la MISMA transacción que el
 * cambio de estado del pago.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PagoEventoService {

    private final PagoEventoRepository eventoRepository;
    private final OutboxService outboxService;

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(Pago pago, String estadoAnterior, String estadoNuevo,
                          BigDecimal monto, String motivo, ContextoPeticion contexto) {

        PagoEvento evento = PagoEvento.builder()
                .pagoId(pago.getId())
                .estadoAnterior(estadoAnterior)
                .estadoNuevo(estadoNuevo)
                .monto(monto)
                .motivo(motivo)
                .actorId(contexto.actorId())
                .actorRol(contexto.actorRol())
                .ip(contexto.ip())
                .userAgent(truncar(contexto.userAgent(), 500))
                .build();

        eventoRepository.save(evento);

        outboxService.encolar("PAGO", String.valueOf(pago.getId()),
                routingKey(estadoNuevo, motivo),
                contexto.actorId() != null ? "actor-" + contexto.actorId() : null,
                payload(pago, estadoAnterior, estadoNuevo, motivo));

        log.info("Pago {}: {} -> {} (motivo={}) actor={}",
                pago.getId(), estadoAnterior, estadoNuevo, motivo, contexto.actorId());
    }

    /**
     * Mapea el estado del pago a la routing key pública (BR-M02).
     * Los estados intermedios usan la key de comprobante declarado.
     */
    private String routingKey(String estadoNuevo, String motivo) {
        return switch (estadoNuevo) {
            case "COMPLETADO" -> EventoEnvelope.Tipo.PAGO_COMPLETADO;
            case "RECHAZADO" -> EventoEnvelope.Tipo.PAGO_RECHAZADO;
            case "EXPIRADO" -> EventoEnvelope.Tipo.PAGO_EXPIRADO;
            case "REEMBOLSADO" -> EventoEnvelope.Tipo.PAGO_REEMBOLSADO;
            default -> EventoEnvelope.Tipo.PAGO_COMPROBANTE_DECLARADO;
        };
    }

    /** BR-M10: solo IDs, montos, estados y motivos. */
    private Map<String, Object> payload(Pago pago, String anterior, String nuevo, String motivo) {
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("pagoId", pago.getId());
        datos.put("pedidoId", pago.getPedido() != null ? pago.getPedido().getId() : null);
        datos.put("estadoAnterior", anterior);
        datos.put("estadoNuevo", nuevo);
        datos.put("montoEsperado", pago.getMontoEsperado());
        datos.put("montoRecibido", pago.getMontoRecibido());
        datos.put("moneda", pago.getMoneda());
        datos.put("modalidadPago", pago.getMetodoPago());
        datos.put("motivo", motivo);
        return datos;
    }

    private String truncar(String texto, int maximo) {
        if (texto == null) {
            return null;
        }
        return texto.length() <= maximo ? texto : texto.substring(0, maximo);
    }
}
