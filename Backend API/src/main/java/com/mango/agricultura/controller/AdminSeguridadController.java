package com.mango.agricultura.controller;

import com.mango.agricultura.dto.BloqueoCuentaDto;
import com.mango.agricultura.dto.DesbloqueoRequestDto;
import com.mango.agricultura.dto.DlqMensajeDto;
import com.mango.agricultura.exception.ResourceNotFoundException;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.repository.PagoEventoRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.security.SecurityUtils;
import com.mango.agricultura.service.auth.LoginAttemptService;
import com.mango.agricultura.service.messaging.DlqAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Administración de bloqueos de cuenta y de la cola de mensajes muertos.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminSeguridadController {

    private final UsuarioRepository usuarioRepository;
    private final LoginAttemptService loginAttemptService;
    private final DlqAdminService dlqAdminService;
    private final PagoEventoRepository eventoRepository;

    @GetMapping("/usuarios/{id}/bloqueo")
    public ResponseEntity<BloqueoCuentaDto> estadoBloqueo(@PathVariable Integer id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", id));

        boolean bloqueado = usuario.getBloqueadoHasta() != null
                && usuario.getBloqueadoHasta().isAfter(LocalDateTime.now());

        Long restantes = bloqueado
                ? Math.max(1, Duration.between(LocalDateTime.now(),
                        usuario.getBloqueadoHasta()).toSeconds())
                : null;

        return ResponseEntity.ok(BloqueoCuentaDto.builder()
                .usuarioId(usuario.getId())
                .email(usuario.getEmail())
                .nombre(usuario.getNombre())
                .intentosFallidos(usuario.getIntentosFallidos())
                .nivelBloqueo(usuario.getNivelBloqueo())
                .bloqueado(bloqueado)
                .bloqueadoHasta(usuario.getBloqueadoHasta())
                .reintentarEnSegundos(restantes)
                .ultimoLogin(usuario.getUltimoLogin())
                .build());
    }

    @GetMapping("/usuarios/bloqueados")
    public ResponseEntity<List<BloqueoCuentaDto>> bloqueados() {
        LocalDateTime ahora = LocalDateTime.now();
        List<BloqueoCuentaDto> lista = usuarioRepository.findBloqueados().stream()
                .map(u -> {
                    boolean activo = u.getBloqueadoHasta() != null
                            && u.getBloqueadoHasta().isAfter(ahora);
                    return BloqueoCuentaDto.builder()
                            .usuarioId(u.getId())
                            .email(u.getEmail())
                            .nombre(u.getNombre())
                            .intentosFallidos(u.getIntentosFallidos())
                            .nivelBloqueo(u.getNivelBloqueo())
                            .bloqueado(activo)
                            .bloqueadoHasta(u.getBloqueadoHasta())
                            .reintentarEnSegundos(activo
                                    ? Math.max(1, Duration.between(ahora,
                                            u.getBloqueadoHasta()).toSeconds())
                                    : null)
                            .ultimoLogin(u.getUltimoLogin())
                            .build();
                })
                .toList();
        return ResponseEntity.ok(lista);
    }

    @PostMapping("/usuarios/{id}/desbloquear")
    public ResponseEntity<BloqueoCuentaDto> desbloquear(@PathVariable Integer id,
                                                        @Valid @RequestBody DesbloqueoRequestDto request) {
        Usuario usuario = loginAttemptService.desbloquear(id, request.getMotivo(),
                SecurityUtils.getUsuarioId());

        return ResponseEntity.ok(BloqueoCuentaDto.builder()
                .usuarioId(usuario.getId())
                .email(usuario.getEmail())
                .nombre(usuario.getNombre())
                .intentosFallidos(0)
                .nivelBloqueo(0)
                .bloqueado(false)
                .bloqueadoHasta(null)
                .motivo(request.getMotivo())
                .bloqueadoPor(String.valueOf(SecurityUtils.getUsuarioId()))
                .build());
    }

    @GetMapping("/pago-eventos/{pagoId}")
    public ResponseEntity<?> eventos(@PathVariable Integer pagoId) {
        return ResponseEntity.ok(eventoRepository.findByPagoIdOrderByCreadoEnAsc(pagoId));
    }

    // ------------------------------------------------------------------
    // DLQ (BR-M12)
    // ------------------------------------------------------------------

    @GetMapping("/mensajes/dlq")
    public ResponseEntity<List<DlqMensajeDto>> listarDlq() {
        return ResponseEntity.ok(dlqAdminService.listar());
    }

    @PostMapping("/mensajes/dlq/{id}/reprocesar")
    public ResponseEntity<DlqMensajeDto> reprocesar(@PathVariable String id) {
        return ResponseEntity.ok(dlqAdminService.reprocesar(id));
    }
}
