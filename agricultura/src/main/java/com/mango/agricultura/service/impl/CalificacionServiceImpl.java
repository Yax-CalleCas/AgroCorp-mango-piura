package com.mango.agricultura.service.impl;

import com.mango.agricultura.dto.CalificacionDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.exception.ResourceNotFoundException;
import com.mango.agricultura.model.Calificacion;
import com.mango.agricultura.model.Pedido;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.CalificacionRepository;
import com.mango.agricultura.repository.PedidoRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.security.SecurityUtils;
import com.mango.agricultura.service.CalificacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Reglas de calificación:
 *  - Solo el dueño del pedido puede calificarlo.
 *  - El pedido debe estar ENTREGADO.
 *  - Un pedido se califica una sola vez.
 */
@Service
@RequiredArgsConstructor
public class CalificacionServiceImpl implements CalificacionService {

    private final CalificacionRepository calificacionRepository;
    private final PedidoRepository pedidoRepository;
    private final UsuarioRepository usuarioRepository;

    @Override
    @Transactional
    public CalificacionDto registrar(Integer pedidoId, CalificacionDto request) {
        Integer clienteId = requireUsuarioId();

        Pedido pedido = pedidoRepository.findByIdConDetalles(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido", pedidoId));

        if (!pedido.getCliente().getId().equals(clienteId)) {
            throw new BusinessException("No puede calificar un pedido que no le pertenece",
                    HttpStatus.FORBIDDEN);
        }
        if (!"ENTREGADO".equalsIgnoreCase(pedido.getEstadoPedido())) {
            throw new BusinessException("Solo se pueden calificar pedidos entregados",
                    HttpStatus.CONFLICT);
        }
        if (calificacionRepository.existsByPedidoId(pedidoId)) {
            throw new BusinessException("Este pedido ya fue calificado", HttpStatus.CONFLICT);
        }

        Usuario cliente = usuarioRepository.findById(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", clienteId));

        Calificacion calificacion = Calificacion.builder()
                .cliente(cliente)
                .pedido(pedido)
                .puntuacion(request.getPuntuacion())
                .comentario(request.getComentario())
                .build();

        return toDto(calificacionRepository.save(calificacion));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CalificacionDto> listar(Integer puntuacion) {
        return calificacionRepository.findTodasConCliente(puntuacion).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CalificacionDto> listarMias() {
        Integer clienteId = requireUsuarioId();
        return calificacionRepository.findByClienteId(clienteId).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Double promedioGeneral() {
        Double promedio = calificacionRepository.promedioGeneral();
        return promedio != null ? Math.round(promedio * 10.0) / 10.0 : 0.0;
    }

    @Override
    @Transactional
    public void eliminar(Integer id) {
        Calificacion calificacion = calificacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Calificación", id));

        // El autor puede borrar la suya; el admin puede moderar cualquiera.
        if (!SecurityUtils.isAdmin()
                && !calificacion.getCliente().getId().equals(SecurityUtils.getUsuarioId())) {
            throw new BusinessException("No puede eliminar esta calificación", HttpStatus.FORBIDDEN);
        }
        calificacionRepository.delete(calificacion);
    }

    private Integer requireUsuarioId() {
        Integer id = SecurityUtils.getUsuarioId();
        if (id == null) {
            throw new BusinessException("No hay un usuario autenticado", HttpStatus.UNAUTHORIZED);
        }
        return id;
    }

    private CalificacionDto toDto(Calificacion calificacion) {
        return CalificacionDto.builder()
                .id(calificacion.getId())
                .clienteId(calificacion.getCliente().getId())
                .nombreCliente(calificacion.getCliente().getNombre())
                .pedidoId(calificacion.getPedido() != null ? calificacion.getPedido().getId() : null)
                .puntuacion(calificacion.getPuntuacion())
                .comentario(calificacion.getComentario())
                .fechaCalificacion(calificacion.getFechaCalificacion())
                .build();
    }
}
