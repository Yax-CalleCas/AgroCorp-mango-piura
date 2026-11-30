package com.mango.agricultura.controller;

import com.mango.agricultura.dto.PagoConfirmarRequestDto;
import com.mango.agricultura.dto.PagoDto;
import com.mango.agricultura.dto.PagoIntencionRequestDto;
import com.mango.agricultura.dto.PagoIntencionResponseDto;
import com.mango.agricultura.service.payment.PagoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Pagos con QR (sección 11).
 *
 * Todos los endpoints exigen JWT y validan la propiedad del pedido.
 */
@RestController
@RequestMapping("/api/pedidos/{pedidoId}/pago")
@RequiredArgsConstructor
public class PagoController {

    private final PagoService pagoService;

    /** Crea o reutiliza la intención de pago. El monto lo calcula el servidor. */
    @PostMapping("/intencion")
    public ResponseEntity<PagoIntencionResponseDto> crearIntencion(
            @PathVariable Integer pedidoId,
            @Valid @RequestBody PagoIntencionRequestDto request) {
        return ResponseEntity.ok(pagoService.crearIntencion(pedidoId, request));
    }

    /** PNG del QR vigente. Cache-Control: no-store. */
    @GetMapping(value = "/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qr(@PathVariable Integer pedidoId) {
        byte[] png = pagoService.obtenerQrPng(pedidoId);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.noStore())
                .header("Pragma", "no-cache")
                .body(png);
    }

    /** Estado del pago con sus eventos visibles. */
    @GetMapping
    public ResponseEntity<PagoDto> estado(@PathVariable Integer pedidoId) {
        return ResponseEntity.ok(pagoService.obtenerEstado(pedidoId));
    }

    /**
     * El cliente declara que ya transfirió. Nunca aprueba por sí solo:
     * deja el pago EN_VERIFICACION (fail-closed) o lo rechaza con 409.
     */
    @PostMapping("/confirmar")
    public ResponseEntity<PagoDto> confirmar(@PathVariable Integer pedidoId,
                                             @Valid @RequestBody PagoConfirmarRequestDto request) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(pagoService.confirmarDeclaracion(pedidoId, request));
    }
}
