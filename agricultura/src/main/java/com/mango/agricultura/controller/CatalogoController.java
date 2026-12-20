package com.mango.agricultura.controller;

import com.mango.agricultura.dto.CampanaMangoDto;
import com.mango.agricultura.dto.EtapaFenologicaDto;
import com.mango.agricultura.dto.EtapaRequestDto;
import com.mango.agricultura.dto.PlagaEnfermedadDto;
import com.mango.agricultura.dto.PlagaRequestDto;
import com.mango.agricultura.dto.VariedadMangoDto;
import com.mango.agricultura.dto.VariedadRequestDto;
import com.mango.agricultura.service.CatalogoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Catálogos agronómicos.
 * Lecturas públicas; escrituras restringidas a ADMIN y AGRONOMO.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogoController {

    private final CatalogoService catalogoService;

    // ---------------- Variedades ----------------

    @GetMapping("/variedades")
    public ResponseEntity<List<VariedadMangoDto>> variedades() {
        return ResponseEntity.ok(catalogoService.listarVariedades());
    }

    @GetMapping("/variedades/{id}")
    public ResponseEntity<VariedadMangoDto> variedad(@PathVariable Integer id) {
        return ResponseEntity.ok(catalogoService.obtenerVariedad(id));
    }

    @PostMapping("/variedades")
    public ResponseEntity<VariedadMangoDto> crearVariedad(@Valid @RequestBody VariedadRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearVariedad(request));
    }

    @PutMapping("/variedades/{id}")
    public ResponseEntity<VariedadMangoDto> actualizarVariedad(@PathVariable Integer id,
                                                               @Valid @RequestBody VariedadRequestDto request) {
        return ResponseEntity.ok(catalogoService.actualizarVariedad(id, request));
    }

    @DeleteMapping("/variedades/{id}")
    public ResponseEntity<Void> eliminarVariedad(@PathVariable Integer id) {
        catalogoService.eliminarVariedad(id);
        return ResponseEntity.noContent().build();
    }

    // ---------------- Plagas y enfermedades ----------------

    @GetMapping("/plagas")
    public ResponseEntity<List<PlagaEnfermedadDto>> plagas(@RequestParam(required = false) String tipo) {
        return ResponseEntity.ok(catalogoService.listarPlagas(tipo));
    }

    @GetMapping("/plagas/{id}")
    public ResponseEntity<PlagaEnfermedadDto> plaga(@PathVariable Integer id) {
        return ResponseEntity.ok(catalogoService.obtenerPlaga(id));
    }

    @PostMapping("/plagas")
    public ResponseEntity<PlagaEnfermedadDto> crearPlaga(@Valid @RequestBody PlagaRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearPlaga(request));
    }

    @PutMapping("/plagas/{id}")
    public ResponseEntity<PlagaEnfermedadDto> actualizarPlaga(@PathVariable Integer id,
                                                              @Valid @RequestBody PlagaRequestDto request) {
        return ResponseEntity.ok(catalogoService.actualizarPlaga(id, request));
    }

    @DeleteMapping("/plagas/{id}")
    public ResponseEntity<Void> eliminarPlaga(@PathVariable Integer id) {
        catalogoService.eliminarPlaga(id);
        return ResponseEntity.noContent().build();
    }

    // ---------------- Etapas fenológicas ----------------

    /**
     * Lista de etapas fenológicas.
     *
     * Sin {@code tipo} devuelve el arreglo plano de siempre (compatibilidad).
     * Con {@code tipo=campana-mango} devuelve el mismo contrato enriquecido que
     * {@code GET /api/etapas/campana-mango}: {@code {"etapas": [...]}}.
     */
    @GetMapping("/etapas")
    public ResponseEntity<?> etapas(
            @RequestParam(required = false) Integer variedadId,
            @RequestParam(required = false) String faseFisiologica,
            @RequestParam(required = false) String tipo) {
        if (tipo != null && "campana-mango".equalsIgnoreCase(tipo.trim())) {
            return ResponseEntity.ok(catalogoService.listarCampanaMango());
        }
        return ResponseEntity.ok(catalogoService.listarEtapas(variedadId, faseFisiologica));
    }

    /**
     * Etapas de la campaña de mango (ciclo Kent) con imagen, recomendaciones
     * generales, errores comunes e IDs de insumos recomendados.
     */
    @GetMapping("/etapas/campana-mango")
    public ResponseEntity<CampanaMangoDto> campanaMango() {
        return ResponseEntity.ok(catalogoService.listarCampanaMango());
    }

    @GetMapping("/etapas/{id}")
    public ResponseEntity<EtapaFenologicaDto> etapa(@PathVariable Integer id) {
        return ResponseEntity.ok(catalogoService.obtenerEtapa(id));
    }

    @PostMapping("/etapas")
    public ResponseEntity<EtapaFenologicaDto> crearEtapa(@Valid @RequestBody EtapaRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogoService.crearEtapa(request));
    }

    @PutMapping("/etapas/{id}")
    public ResponseEntity<EtapaFenologicaDto> actualizarEtapa(@PathVariable Integer id,
                                                              @Valid @RequestBody EtapaRequestDto request) {
        return ResponseEntity.ok(catalogoService.actualizarEtapa(id, request));
    }

    @DeleteMapping("/etapas/{id}")
    public ResponseEntity<Void> eliminarEtapa(@PathVariable Integer id) {
        catalogoService.eliminarEtapa(id);
        return ResponseEntity.noContent().build();
    }
}
