package com.mango.agricultura.controller;

import com.mango.agricultura.dto.AprobarPagoRequestDto;
import com.mango.agricultura.dto.ConfirmarTiendaRequestDto;
import com.mango.agricultura.dto.PagoDto;
import com.mango.agricultura.dto.RechazarPagoRequestDto;
import com.mango.agricultura.mapper.PedidoMapper;
import com.mango.agricultura.model.PagoEvento;
import com.mango.agricultura.repository.PagoEventoRepository;
import com.mango.agricultura.repository.PagoRepository;
import com.mango.agricultura.service.payment.PagoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Conciliación de pagos (ADMIN / CAJERO).
 *
 * ADMIN puede auditar y aprobar/rechazar. CAJERO solo concilia y confirma
 * cobros en tienda. Toda acción queda en pago_evento.
 */
@RestController
@RequestMapping("/api/admin/pagos")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN','CAJERO')")
public class AdminPagoController {

    private final PagoService pagoService;
    private final PagoRepository pagoRepository;
    private final PagoEventoRepository eventoRepository;
    private final PedidoMapper pedidoMapper;

    /** Cola de conciliación, filtrable por estado. */
    @GetMapping("/pendientes")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<PagoDto>> pendientes(
            @RequestParam(required = false, defaultValue = "EN_VERIFICACION") String estado) {
        String filtro = "TODOS".equalsIgnoreCase(estado) ? null : estado.trim().toUpperCase();
        List<PagoDto> pagos = pagoRepository.buscarParaAdmin(filtro).stream()
                .map(p -> pedidoMapper.toDto(p, eventos(p.getId())))
                .toList();
        return ResponseEntity.ok(pagos);
    }

    /**
     * S4/F1: cola de caja. Pagos PENDIENTE de PAGO_EN_TIENDA de pedidos
     * PENDIENTE; el CAJERO solo ve esta cola y no las transferencias.
     */
    @GetMapping("/caja/pendientes")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO')")
    public ResponseEntity<List<com.mango.agricultura.dto.PagoCajaDto>> pendientesCaja() {
        List<com.mango.agricultura.dto.PagoCajaDto> cola = pagoRepository.findPendientesCaja().stream()
                .map(p -> {
                    var pedido = p.getPedido();
                    return com.mango.agricultura.dto.PagoCajaDto.builder()
                            .pagoId(p.getId())
                            .pedidoId(pedido.getId())
                            .clienteNombre(pedido.getCliente() != null
                                    ? pedido.getCliente().getNombre() : null)
                            .clienteEmail(pedido.getCliente() != null
                                    ? pedido.getCliente().getEmail() : null)
                            .estadoPago(p.getEstadoPago())
                            .metodoPago(p.getMetodoPago())
                            .total(pedido.getTotal())
                            .montoEsperado(p.getMontoEsperado())
                            .fechaPago(p.getFechaPago())
                            .expiraEn(pedido.getExpiraEn())
                            .modoEntrega(pedido.getModoEntrega())
                            .direccionEntrega(pedido.getDireccionEntrega())
                            .tipoComprobante(pedido.getTipoComprobante())
                            .documentoReceptor(pedido.getDocumentoReceptor())
                            .razonSocial(pedido.getRazonSocial())
                            .build();
                })
                .toList();
        return ResponseEntity.ok(cola);
    }

    @GetMapping("/{pagoId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PagoDto> detalle(@PathVariable Integer pagoId) {
        var pago = pagoRepository.findByIdConPedido(pagoId)
                .orElseThrow(() -> new com.mango.agricultura.exception.ResourceNotFoundException(
                        "Pago", pagoId));
        return ResponseEntity.ok(pedidoMapper.toDto(pago, eventos(pagoId)));
    }

    /** Aprueba el abono real. El monto se compara con compareTo (BR-P03). */
    @PostMapping("/{pagoId}/aprobar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PagoDto> aprobar(@PathVariable Integer pagoId,
                                           @Valid @RequestBody AprobarPagoRequestDto request) {
        return ResponseEntity.ok(pagoService.aprobar(pagoId, request));
    }

    @PostMapping("/{pagoId}/rechazar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PagoDto> rechazar(@PathVariable Integer pagoId,
                                            @Valid @RequestBody RechazarPagoRequestDto request) {
        return ResponseEntity.ok(pagoService.rechazar(pagoId, request));
    }

    /** BR-P12: caja confirma el cobro del pedido PAGO_EN_TIENDA. */
    @PostMapping("/pedidos/{pedidoId}/tienda/confirmar")
    @PreAuthorize("hasAnyRole('ADMIN','CAJERO')")
    public ResponseEntity<PagoDto> confirmarTienda(
            @PathVariable Integer pedidoId,
            @RequestBody(required = false) ConfirmarTiendaRequestDto request) {
        return ResponseEntity.ok(pagoService.confirmarCobroTienda(pedidoId, request));
    }

    private List<PagoEvento> eventos(Integer pagoId) {
        return eventoRepository.findByPagoIdOrderByCreadoEnAsc(pagoId);
    }
}
