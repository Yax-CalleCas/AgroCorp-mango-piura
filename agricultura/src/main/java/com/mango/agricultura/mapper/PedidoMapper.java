package com.mango.agricultura.mapper;

import com.mango.agricultura.dto.DetallePedidoDto;
import com.mango.agricultura.dto.PagoDto;
import com.mango.agricultura.dto.PagoEventoDto;
import com.mango.agricultura.dto.PedidoDto;
import com.mango.agricultura.model.DetallePedido;
import com.mango.agricultura.model.Pago;
import com.mango.agricultura.model.PagoEvento;
import com.mango.agricultura.model.Pedido;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Conversión de Pedido, DetallePedido y Pago a DTOs.
 * Evita devolver entidades con relaciones lazy al frontend.
 */
@Component
public class PedidoMapper {

    private static final int ESCALA_STOCK = 3;

    public PedidoDto toDto(Pedido pedido) {
        if (pedido == null) {
            return null;
        }
        return PedidoDto.builder()
                .id(pedido.getId())
                .clienteId(pedido.getCliente() != null ? pedido.getCliente().getId() : null)
                .nombreCliente(pedido.getCliente() != null ? pedido.getCliente().getNombre() : null)
                .fechaCreacion(pedido.getFechaCreacion())
                .estadoPedido(pedido.getEstadoPedido())
                .subtotal(pedido.getSubtotal())
                .igv(pedido.getIgv())
                .total(pedido.getTotal())
                .detalles(mapDetalles(pedido.getDetalles()))
                .modalidadPago(pedido.getModalidadPago())
                .expiraEn(pedido.getExpiraEn())
                .modoEntrega(pedido.getModoEntrega())
                .direccionEntrega(pedido.getDireccionEntrega())
                .costoEnvio(pedido.getCostoEnvio())
                .tipoComprobante(pedido.getTipoComprobante())
                .documentoReceptor(pedido.getDocumentoReceptor())
                .razonSocial(pedido.getRazonSocial())
                .canceladoEn(pedido.getCanceladoEn())
                .pago(pagoActivo(pedido))
                .build();
    }

    public DetallePedidoDto toDto(DetallePedido detalle) {
        if (detalle == null) {
            return null;
        }
        BigDecimal factor = detalle.getUnidadesPorPresentacion() != null
                ? detalle.getUnidadesPorPresentacion()
                : BigDecimal.ONE;

        BigDecimal cantidadBase = factor.multiply(BigDecimal.valueOf(detalle.getCantidad()))
                .setScale(ESCALA_STOCK, RoundingMode.HALF_UP);

        return DetallePedidoDto.builder()
                .id(detalle.getId())
                .productoId(detalle.getProducto() != null ? detalle.getProducto().getId() : null)
                .nombreProducto(nombreDetalle(detalle))
                .cantidad(detalle.getCantidad())
                .precioUnitario(detalle.getPrecioUnitario())
                .subtotal(detalle.getSubtotal())
                .unidadMedidaSnapshot(detalle.getUnidadMedidaSnapshot())
                .presentacionSnapshot(detalle.getPresentacionSnapshot())
                .unidadesPorPresentacion(detalle.getUnidadesPorPresentacion())
                .cantidadUnidadBase(cantidadBase)
                .build();
    }

    /** El snapshot manda: el historial no cambia si el producto se edita. */
    private String nombreDetalle(DetallePedido detalle) {
        if (detalle.getNombreProductoSnapshot() != null) {
            return detalle.getNombreProductoSnapshot();
        }
        return detalle.getProducto() != null ? detalle.getProducto().getNombre() : null;
    }

    public PagoDto toDto(Pago pago) {
        return toDto(pago, null);
    }

    public PagoDto toDto(Pago pago, List<PagoEvento> eventos) {
        if (pago == null) {
            return null;
        }
        return PagoDto.builder()
                .id(pago.getId())
                .pedidoId(pago.getPedido() != null ? pago.getPedido().getId() : null)
                .metodoPago(pago.getMetodoPago())
                .proveedor(pago.getProveedor())
                .monto(pago.getMonto())
                .montoEsperado(pago.getMontoEsperado())
                .montoRecibido(pago.getMontoRecibido())
                .moneda(pago.getMoneda())
                .estadoPago(pago.getEstadoPago())
                .codigoOperacion(pago.getCodigoOperacion())
                .referenciaQr(pago.getReferenciaQr())
                .qrExpiraEn(pago.getQrExpiraEn())
                .verificadoPor(pago.getVerificadoPor())
                .verificadoEn(pago.getVerificadoEn())
                .motivoRechazo(pago.getMotivoRechazo())
                .observacion(pago.getObservacion())
                .fechaPago(pago.getFechaPago())
                .eventos(eventos == null ? null : eventos.stream().map(this::toDto).toList())
                .build();
    }

    public PagoEventoDto toDto(PagoEvento evento) {
        if (evento == null) {
            return null;
        }
        return PagoEventoDto.builder()
                .id(evento.getId())
                .pagoId(evento.getPagoId())
                .estadoAnterior(evento.getEstadoAnterior())
                .estadoNuevo(evento.getEstadoNuevo())
                .monto(evento.getMonto())
                .motivo(evento.getMotivo())
                .actorId(evento.getActorId())
                .actorRol(evento.getActorRol())
                .creadoEn(evento.getCreadoEn())
                .build();
    }

    /** Pago vigente del pedido: COMPLETADO o, si no, el último intento. */
    private PagoDto pagoActivo(Pedido pedido) {
        if (pedido.getPagos() == null || pedido.getPagos().isEmpty()) {
            return null;
        }
        return pedido.getPagos().stream()
                .max(Comparator.comparing(Pago::getId))
                .map(this::toDto)
                .orElse(null);
    }

    private List<DetallePedidoDto> mapDetalles(List<DetallePedido> detalles) {
        if (detalles == null) {
            return Collections.emptyList();
        }
        return detalles.stream().map(this::toDto).toList();
    }
}
