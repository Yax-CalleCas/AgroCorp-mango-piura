package com.mango.agricultura.controller;

import com.mango.agricultura.dto.CrearUsuarioRequestDto;
import com.mango.agricultura.dto.DashboardDto;
import com.mango.agricultura.dto.UsuarioAdminDto;
import com.mango.agricultura.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
 * Panel de administración: usuarios, roles y métricas.
 * Toda la clase exige ROLE_ADMIN.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/usuarios")
    public ResponseEntity<List<UsuarioAdminDto>> usuarios(
            @RequestParam(required = false) String rol,
            @RequestParam(required = false) Boolean activo) {
        return ResponseEntity.ok(adminService.listarUsuarios(rol, activo));
    }

    @PostMapping("/usuarios")
    public ResponseEntity<UsuarioAdminDto> crearUsuario(
            @Valid @RequestBody CrearUsuarioRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.crearUsuario(request));
    }

    @PatchMapping("/usuarios/{id}/rol")
    public ResponseEntity<UsuarioAdminDto> cambiarRol(@PathVariable Integer id,
                                                      @RequestParam String rol) {
        return ResponseEntity.ok(adminService.cambiarRol(id, rol));
    }

    @PatchMapping("/usuarios/{id}/estado")
    public ResponseEntity<UsuarioAdminDto> cambiarEstado(@PathVariable Integer id,
                                                         @RequestParam boolean activo) {
        return ResponseEntity.ok(adminService.cambiarEstado(id, activo));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardDto> dashboard() {
        return ResponseEntity.ok(adminService.dashboard());
    }
}
