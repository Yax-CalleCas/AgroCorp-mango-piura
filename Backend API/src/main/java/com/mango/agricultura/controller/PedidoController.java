package com.mango.agricultura.controller;

import com.mango.agricultura.dto.PagoDto;
import com.mango.agricultura.dto.PagoRequestDto;
import com.mango.agricultura.dto.PedidoDto;
import com.mango.agricultura.dto.PedidoRequestDto;
import com.mango.agricultura.service.PedidoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Pedidos y pagos. Requiere autenticación; cada cliente solo ve sus propios pedidos.
 */
@RestController
@RequestMapping("/api/pedidos")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoService pedidoService;

    /** Registra un pedido: valida stock, calcula IGV y total. */
    @PostMapping
    public ResponseEntity<PedidoDto> registrar(@Valid @RequestBody PedidoRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pedidoService.registrar(request));
    }

    /** Lista los pedidos del usuario autenticado (el admin ve todos). */
    @GetMapping
    public ResponseEntity<List<PedidoDto>> listar() {
        return ResponseEntity.ok(pedidoService.listar());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PedidoDto> obtener(@PathVariable Integer id) {
        return ResponseEntity.ok(pedidoService.obtenerPorId(id));
    }

    /** Cambia el estado del pedido respetando las transiciones permitidas. */
    @PatchMapping("/{id}/estado")
    public ResponseEntity<PedidoDto> cambiarEstado(@PathVariable Integer id,
                                                   @RequestParam String estado) {
        return ResponseEntity.ok(pedidoService.cambiarEstado(id, estado));
    }

    /** Registra la intención de pago del pedido. */
    @PostMapping("/{id}/pago")
    public ResponseEntity<PagoDto> registrarPago(@PathVariable Integer id,
                                                 @Valid @RequestBody PagoRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pedidoService.registrarPago(id, request));
    }

    /** Confirma el pago y marca el pedido como PAGADO. */
    @PatchMapping("/{id}/pago/confirmar")
    public ResponseEntity<PagoDto> confirmarPago(@PathVariable Integer id,
                                                 @RequestParam(required = false) String codigoOperacion) {
        return ResponseEntity.ok(pedidoService.confirmarPago(id, codigoOperacion));
    }
}
