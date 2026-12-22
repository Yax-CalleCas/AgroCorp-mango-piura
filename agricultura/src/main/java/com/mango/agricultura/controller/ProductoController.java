package com.mango.agricultura.controller;

import com.mango.agricultura.dto.ProductoQuimicoDto;
import com.mango.agricultura.dto.ProductoRequestDto;
import com.mango.agricultura.dto.PresentacionDto;
import com.mango.agricultura.service.ProductoService;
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
 * Catálogo de insumos agrícolas y fichas técnicas.
 * Lecturas públicas; escrituras para ADMIN y AGRONOMO.
 */
@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService productoService;

    /**
     * Lista insumos con filtros combinables.
     *
     * @param categoria        NITROGENADO, POTASICO, FOLIAR...
     * @param faseFisiologica  ESTRES_NECESARIO | ENERGIA_BALANCE
     * @param soloConStock     true para ocultar agotados
     */
    @GetMapping
    public ResponseEntity<List<ProductoQuimicoDto>> listar(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) Integer plagaId,
            @RequestParam(required = false) Integer etapaId,
            @RequestParam(required = false) String faseFisiologica,
            @RequestParam(required = false) String tipoAplicacion,
            @RequestParam(defaultValue = "false") boolean soloConStock) {

        return ResponseEntity.ok(productoService.listar(
                nombre, tipo, categoria, plagaId, etapaId, faseFisiologica, tipoAplicacion, soloConStock));
    }

    /** Categorías presentes en la BD; evita opciones inventadas en el frontend. */
    @GetMapping("/categorias")
    public ResponseEntity<List<String>> categorias() {
        return ResponseEntity.ok(productoService.listarCategorias());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductoQuimicoDto> obtener(@PathVariable Integer id) {
        return ResponseEntity.ok(productoService.obtenerPorId(id));
    }

    /**
     * Presentaciones sugeridas (saco/quintal/bolsa, frasco/botella/bidón,
     * sobre/bolsa) con precio proporcional al contenido.
     */
    @GetMapping("/{id}/presentaciones-sugeridas")
    public ResponseEntity<List<PresentacionDto>> presentacionesSugeridas(@PathVariable Integer id) {
        return ResponseEntity.ok(productoService.presentacionesSugeridas(id));
    }

    @GetMapping("/plaga/{plagaId}")
    public ResponseEntity<List<ProductoQuimicoDto>> porPlaga(@PathVariable Integer plagaId) {
        return ResponseEntity.ok(productoService.listarPorPlaga(plagaId));
    }

    @GetMapping("/etapa/{etapaId}")
    public ResponseEntity<List<ProductoQuimicoDto>> porEtapa(@PathVariable Integer etapaId) {
        return ResponseEntity.ok(productoService.listarPorEtapa(etapaId));
    }

    @PostMapping
    public ResponseEntity<ProductoQuimicoDto> crear(@Valid @RequestBody ProductoRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productoService.crear(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductoQuimicoDto> actualizar(@PathVariable Integer id,
                                                         @Valid @RequestBody ProductoRequestDto request) {
        return ResponseEntity.ok(productoService.actualizar(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Integer id) {
        productoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
