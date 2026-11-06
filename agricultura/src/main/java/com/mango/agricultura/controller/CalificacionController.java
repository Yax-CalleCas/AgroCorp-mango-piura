package com.mango.agricultura.controller;

import com.mango.agricultura.dto.CalificacionDto;
import com.mango.agricultura.service.CalificacionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Calificaciones de pedidos entregados.
 * El listado es público (reseñas del sitio) y el alta requiere sesión.
 */
@RestController
@RequestMapping("/api/calificaciones")
@RequiredArgsConstructor
public class CalificacionController {

    private final CalificacionService calificacionService;

    @PostMapping("/pedido/{pedidoId}")
    public ResponseEntity<CalificacionDto> registrar(@PathVariable Integer pedidoId,
                                                     @Valid @RequestBody CalificacionDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(calificacionService.registrar(pedidoId, request));
    }

    @GetMapping
    public ResponseEntity<List<CalificacionDto>> listar(@RequestParam(required = false) Integer puntuacion) {
        return ResponseEntity.ok(calificacionService.listar(puntuacion));
    }

    @GetMapping("/promedio")
    public ResponseEntity<Double> promedio() {
        return ResponseEntity.ok(calificacionService.promedioGeneral());
    }

    @GetMapping("/mias")
    public ResponseEntity<List<CalificacionDto>> mias() {
        return ResponseEntity.ok(calificacionService.listarMias());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        calificacionService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
