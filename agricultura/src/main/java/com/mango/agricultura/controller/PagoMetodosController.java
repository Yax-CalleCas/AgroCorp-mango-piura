package com.mango.agricultura.controller;

import com.mango.agricultura.service.payment.PagoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * S1/C4: catálogo público de métodos de pago realmente disponibles.
 *
 * Si el comercio no configuró datos reales válidos (CCI, cuenta, nombre), la
 * transferencia QR no se ofrece y el frontend solo muestra PAGO_EN_TIENDA.
 */
@RestController
@RequestMapping("/api/pagos")
@RequiredArgsConstructor
public class PagoMetodosController {

    private final PagoService pagoService;

    @GetMapping("/metodos")
    public ResponseEntity<Map<String, Object>> metodos() {
        boolean qrDisponible = pagoService.transferenciaQrDisponible();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("transferenciaQrDisponible", qrDisponible);

        Map<String, Object> caja = new LinkedHashMap<>();
        caja.put("codigo", "PAGO_EN_TIENDA");
        caja.put("disponible", true);
        caja.put("descripcion", "Paga en caja al recoger tu pedido en tienda.");

        Map<String, Object> qr = new LinkedHashMap<>();
        qr.put("codigo", "TRANSFERENCIA_QR");
        qr.put("disponible", qrDisponible);
        qr.put("descripcion", qrDisponible
                ? "Transferencia con QR y verificación manual del abono."
                : "No disponible temporalmente.");

        response.put("metodos", List.of(caja, qr));
        return ResponseEntity.ok(response);
    }
}
