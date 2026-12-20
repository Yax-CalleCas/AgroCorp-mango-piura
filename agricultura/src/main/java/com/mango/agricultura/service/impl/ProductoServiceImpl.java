package com.mango.agricultura.service.impl;

import com.mango.agricultura.dto.ProductoQuimicoDto;
import com.mango.agricultura.dto.ProductoRequestDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.exception.ResourceNotFoundException;
import com.mango.agricultura.mapper.ProductoMapper;
import com.mango.agricultura.model.EtapaFenologica;
import com.mango.agricultura.model.PlagaEnfermedad;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.repository.EtapaFenologicaRepository;
import com.mango.agricultura.repository.PlagaEnfermedadRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.service.DominioAgronomico;
import com.mango.agricultura.service.ProductoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Catálogo de insumos con filtros por categoría, plaga, etapa y fase fisiológica.
 *
 * Corrección P0(a): las colecciones @ManyToMany de una entidad gestionada se
 * mutan con clear() + addAll() sobre la instancia existente y SIEMPRE ArrayList.
 * Reemplazar la lista por List.of() (inmutable) rompía el flush de Hibernate
 * con un 500 en cada PUT.
 *
 * Corrección P0(b): semántica de listas
 *   null  → no modificar
 *   []    → vaciar
 *   [ids] → reemplazar
 */
@Service
@RequiredArgsConstructor
public class ProductoServiceImpl implements ProductoService {

    private final ProductoQuimicoRepository productoRepository;
    private final PlagaEnfermedadRepository plagaRepository;
    private final EtapaFenologicaRepository etapaRepository;
    private final ProductoMapper productoMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ProductoQuimicoDto> listar(String nombre, String tipo, String categoria, Integer plagaId,
                                           Integer etapaId, String faseFisiologica, boolean soloConStock) {

        String patronNombre = StringUtils.hasText(nombre)
                ? "%" + nombre.trim().toLowerCase() + "%" : null;
        String categoriaFiltro = DominioAgronomico.normalizarCategoria(categoria);
        String tipoFiltro = StringUtils.hasText(tipo) ? tipo.trim().toUpperCase() : null;
        String fase = DominioAgronomico.normalizarFase(faseFisiologica);

        return productoRepository
                .buscarConFiltros(patronNombre, categoriaFiltro, tipoFiltro, plagaId, etapaId, fase, soloConStock)
                .stream()
                .map(productoMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductoQuimicoDto obtenerPorId(Integer id) {
        return productoMapper.toDto(buscarProducto(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoQuimicoDto> listarPorPlaga(Integer plagaId) {
        validarPlaga(plagaId);
        return productoRepository.findByPlagaId(plagaId).stream().map(productoMapper::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoQuimicoDto> listarPorEtapa(Integer etapaId) {
        validarEtapa(etapaId);
        return productoRepository.findByEtapaId(etapaId).stream().map(productoMapper::toDto).toList();
    }

    /**
     * Devuelve las categorías realmente presentes en la base de datos,
     * para que el frontend no invente opciones de filtro.
     */
    @Override
    @Transactional(readOnly = true)
    public List<String> listarCategorias() {
        return productoRepository.findActivos().stream()
                .map(ProductoQuimico::getCategoria)
                .filter(StringUtils::hasText)
                .distinct()
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    @Override
    @Transactional
    public ProductoQuimicoDto crear(ProductoRequestDto request) {
        ProductoQuimico producto = ProductoQuimico.builder()
                .nombre(request.getNombre().trim())
                .plagas(new ArrayList<>())
                .etapas(new ArrayList<>())
                .build();

        aplicarDatos(producto, request, true);
        return productoMapper.toDto(productoRepository.save(producto));
    }

    @Override
    @Transactional
    public ProductoQuimicoDto actualizar(Integer id, ProductoRequestDto request) {
        ProductoQuimico producto = buscarProducto(id);
        aplicarDatos(producto, request, false);
        return productoMapper.toDto(productoRepository.save(producto));
    }

    /**
     * Borrado lógico: el producto queda inactivo para el catálogo pero los
     * pedidos históricos siguen apuntando a él sin romperse (R4).
     */
    @Override
    @Transactional
    public void eliminar(Integer id) {
        ProductoQuimico producto = buscarProducto(id);
        producto.setActivo(false);
        productoRepository.save(producto);
    }

    /** Copia y valida los campos editables del insumo. */
    private void aplicarDatos(ProductoQuimico producto, ProductoRequestDto request, boolean esNuevo) {
        producto.setNombre(request.getNombre().trim());
        producto.setTipo(StringUtils.hasText(request.getTipo())
                ? request.getTipo().trim().toUpperCase() : null);
        producto.setCategoria(DominioAgronomico.normalizarCategoria(request.getCategoria()));
        producto.setComposicion(request.getComposicion());

        // Presentación: tamaño y empaque principal son opcionales.
        // null = conservar (o inferir si cambió la presentación); "" = limpiar.
        String presentacion = textoOLimpiar(request.getPresentacion());
        boolean cambioPresentacion = !Objects.equals(producto.getPresentacion(), presentacion);
        producto.setPresentacion(presentacion);

        if (request.getTamanioPresentacion() != null) {
            producto.setTamanioPresentacion(textoOLimpiar(request.getTamanioPresentacion()));
        }
        if (request.getPresentacionPrincipal() != null) {
            producto.setPresentacionPrincipal(textoOLimpiar(request.getPresentacionPrincipal()));
        }
        if (producto.getTamanioPresentacion() == null
                || (cambioPresentacion && request.getTamanioPresentacion() == null)) {
            producto.setTamanioPresentacion(
                    DominioAgronomico.inferirTamanioPresentacion(producto.getPresentacion()));
        }
        if (producto.getPresentacionPrincipal() == null
                || (cambioPresentacion && request.getPresentacionPrincipal() == null)) {
            producto.setPresentacionPrincipal(
                    DominioAgronomico.inferirPresentacionPrincipal(producto.getPresentacion()));
        }

        String unidad = DominioAgronomico.normalizarUnidad(request.getUnidadMedida());
        DominioAgronomico.validarCompatibilidadUnidad(producto.getCategoria(), unidad);
        producto.setUnidadMedida(unidad);

        producto.setDosisRecomendada(request.getDosisRecomendada());
        producto.setEtapaFisiologicaIdeal(DominioAgronomico.normalizarFase(request.getEtapaFisiologicaIdeal()));
        producto.setDescripcion(request.getDescripcion());
        producto.setPrecio(request.getPrecio());

        BigDecimal stock = request.getStock() != null ? request.getStock() : BigDecimal.ZERO;
        if (stock.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("El stock no puede ser negativo",
                    HttpStatus.BAD_REQUEST, "STOCK_INVALIDO");
        }
        producto.setStock(stock);

        BigDecimal factor = request.getUnidadesPorPresentacion();
        if (factor != null && factor.compareTo(new BigDecimal("0.001")) < 0) {
            throw new BusinessException("Las unidades por presentación deben ser al menos 0.001",
                    HttpStatus.BAD_REQUEST, "FACTOR_INVALIDO");
        }
        producto.setUnidadesPorPresentacion(factor);

        producto.setImagenUrl(request.getImagenUrl());

        if (esNuevo) {
            producto.setActivo(true);
        }

        // Semántica null / [] / [ids] con mutación de la colección gestionada.
        aplicarPlagas(producto, request.getPlagasIds());
        aplicarEtapas(producto, request.getEtapasIds());
    }

    /**
     * null → no modificar; [] → vaciar; [ids] → reemplazar.
     * Se muta la MISMA colección para que Hibernate vea la diferencia.
     */
    private void aplicarPlagas(ProductoQuimico producto, List<Integer> ids) {
        if (ids == null) {
            return;
        }
        if (producto.getPlagas() == null) {
            producto.setPlagas(new ArrayList<>());
        }
        List<PlagaEnfermedad> resueltas = resolverPlagas(ids);
        producto.getPlagas().clear();
        producto.getPlagas().addAll(resueltas);
    }

    private void aplicarEtapas(ProductoQuimico producto, List<Integer> ids) {
        if (ids == null) {
            return;
        }
        if (producto.getEtapas() == null) {
            producto.setEtapas(new ArrayList<>());
        }
        List<EtapaFenologica> resueltas = resolverEtapas(ids);
        producto.getEtapas().clear();
        producto.getEtapas().addAll(resueltas);
    }

    private ProductoQuimico buscarProducto(Integer id) {
        return productoRepository.findById(id)
                .filter(ProductoQuimico::getActivo)
                .orElseThrow(() -> new ResourceNotFoundException("Producto químico", id));
    }

    private void validarPlaga(Integer plagaId) {
        if (!plagaRepository.existsById(plagaId)) {
            throw new ResourceNotFoundException("Plaga o enfermedad", plagaId);
        }
    }

    private void validarEtapa(Integer etapaId) {
        if (!etapaRepository.existsById(etapaId)) {
            throw new ResourceNotFoundException("Etapa fenológica", etapaId);
        }
    }

    /** Devuelve ArrayList (nunca List.of) para que sea mutable. */
    private List<PlagaEnfermedad> resolverPlagas(List<Integer> ids) {
        List<PlagaEnfermedad> resultado = new ArrayList<>();
        for (Integer id : ids.stream().distinct().toList()) {
            resultado.add(plagaRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Plaga o enfermedad", id)));
        }
        return resultado;
    }

    private static String textoOLimpiar(String valor) {
        return StringUtils.hasText(valor) ? valor.trim() : null;
    }

    private List<EtapaFenologica> resolverEtapas(List<Integer> ids) {
        List<EtapaFenologica> resultado = new ArrayList<>();
        for (Integer id : ids.stream().distinct().toList()) {
            resultado.add(etapaRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Etapa fenológica", id)));
        }
        return resultado;
    }
}
