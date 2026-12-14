package com.mango.agricultura.mapper;

import com.mango.agricultura.dto.HistorialChatDto;
import com.mango.agricultura.model.HistorialChat;
import org.springframework.stereotype.Component;

/**
 * Conversión de HistorialChat a DTO.
 */
@Component
public class ChatMapper {

    public HistorialChatDto toDto(HistorialChat historial) {
        if (historial == null) {
            return null;
        }
        return HistorialChatDto.builder()
                .id(historial.getId())
                .clienteId(historial.getCliente() != null ? historial.getCliente().getId() : null)
                .mensajeUsuario(historial.getMensajeUsuario())
                .respuestaIa(historial.getRespuestaIa())
                .fuente(historial.getFuente())
                .temaDetectado(historial.getTemaDetectado())
                .confianza(historial.getConfianza())
                .cita(historial.getCita())
                .tokenConsumo(historial.getTokenConsumo())
                .fechaConsulta(historial.getFechaConsulta())
                .build();
    }
}
