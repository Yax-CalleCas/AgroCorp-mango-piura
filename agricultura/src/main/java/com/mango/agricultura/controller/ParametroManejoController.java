package com.mango.agricultura.controller;

import com.mango.agricultura.dto.ParametroManejoDto;
import com.mango.agricultura.dto.ParametroManejoRequestDto;
import com.mango.agricultura.service.ParametroManejoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Parámetros de manejo agronómicos (BR-FLO02).
 * Lectura para usuarios autenticados; alta solo ADMIN/AGRONOMO.
 */
@RestController
@RequestMapping("/api/campo/parametros-manejo")
@RequiredArgsConstructor
public class ParametroManejoController {

    private final ParametroManejoService parametroManejoService;

    @GetMapping
    public ResponseEntity<List<ParametroManejoDto>> listar() {
        return ResponseEntity.ok(parametroManejoService.listar());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','AGRONOMO')")
    public ResponseEntity<ParametroManejoDto> crear(
            @Valid @RequestBody ParametroManejoRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(parametroManejoService.crear(request));
    }
}
