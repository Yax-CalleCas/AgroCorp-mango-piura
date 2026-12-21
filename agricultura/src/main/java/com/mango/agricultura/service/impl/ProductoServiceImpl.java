package com.mango.agricultura.service.impl;

import com.mango.agricultura.dto.ProductoQuimicoDto;
import com.mango.agricultura.dto.ProductoRequestDto;
import com.mango.agricultura.dto.PresentacionDto;
import com.mango.agricultura.dto.PresentacionRequestDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.exception.ResourceNotFoundException;
import com.mango.agricultura.mapper.ProductoMapper;
import com.mango.agricultura.model.EtapaFenologica;
import com.mango.agricultura.model.PlagaEnfermedad;
import com.mango.agricultura.model.ProductoPresentacion;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.repository.EtapaFenologicaRepository;
import com.mango.agricultura.repository.PlagaEnfermedadRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.service.DominioAgronomico;
import com.mango.agricultura.service.PresentacionesCatalogo;
import com.mango.agricultura.service.ProductoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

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

    /**
     * Presentaciones sugeridas según el grupo comercial del insumo
     * (sólidos, líquidos o polvos) con precio proporcional al contenido.
     */
    @Override
    @Transactional(readOnly = true)
    public List<PresentacionDto> presentacionesSugeridas(Integer id) {
        ProductoQuimico producto = buscarProducto(id);
        BigDecimal precioBase = PresentacionesCatalogo.precioPorUnidadBase(producto);

        return PresentacionesCatalogo.sugeridas(producto).stream()
                .map(sugerida -> PresentacionDto.builder()
                        .nombre(sugerida.nombre())
                        .factorBase(sugerida.factorBase())
                        .precio(PresentacionesCatalogo.precioPara(precioBase, sugerida.factorBase()))
                        .unidadBase(producto.getUnidadMedida())
                        .empaque(PresentacionesCatalogo.empaque(sugerida.nombre()))
                        .disponibles(PresentacionesCatalogo.disponibles(
                                producto.getStock(), sugerida.factorBase()))
                        .build())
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
        aplicarPresentaciones(producto, request.getPresentaciones());
    }

    /**
     * Reemplaza las presentaciones comerciales del insumo.
     * null → no modificar; [] → dejar solo la presentación heredada;
     * lista → reemplazar. La primera presentación pasa a ser la heredada
     * ({@code presentacion} + {@code unidadesPorPresentacion}) para mantener
     * compatibles los clientes antiguos y los pedidos previos.
     */
    private void aplicarPresentaciones(ProductoQuimico producto,
                                       List<PresentacionRequestDto> presentaciones) {
        if (presentaciones == null) {
            return;
        }
        if (producto.getPresentaciones() == null) {
            producto.setPresentaciones(new ArrayList<>());
        }

        // Índice de las presentaciones actuales por nombre normalizado.
        // La tabla tiene una restricción única (producto_id, nombre): si se
        // borran y se recrean las filas, Hibernate inserta antes de eliminar y
        // PostgreSQL responde 409. Reutilizar las entidades gestionadas evita
        // ese choque y solo actualiza factor, precio y orden.
        Map<String, ProductoPresentacion> existentes = new LinkedHashMap<>();
        for (ProductoPresentacion actual : producto.getPresentaciones()) {
            existentes.put(normalizarNombre(actual.getNombre()), actual);
        }

        List<ProductoPresentacion> resultado = new ArrayList<>();
        Set<String> nombresUsados = new HashSet<>();
        int orden = 1;

        for (PresentacionRequestDto item : presentaciones) {
            if (item == null || !StringUtils.hasText(item.getNombre())
                    || item.getFactorBase() == null || item.getPrecio() == null) {
                continue;
            }
            String nombre = item.getNombre().trim();
            String clave = normalizarNombre(nombre);
            if (!nombresUsados.add(clave)) {
                continue; // duplicado dentro de la misma petición
            }

            ProductoPresentacion presentacion = existentes.remove(clave);
            if (presentacion == null) {
                presentacion = ProductoPresentacion.builder()
                        .producto(producto)
                        .build();
            }
            presentacion.setNombre(nombre);
            presentacion.setFactorBase(item.getFactorBase());
            presentacion.setPrecio(item.getPrecio());
            presentacion.setOrden(item.getOrden() != null ? item.getOrden() : orden);
            presentacion.setActivo(true);
            resultado.add(presentacion);
            orden++;
        }

        // Se rellena la MISMA colección gestionada: las filas reutilizadas no
        // se borran/insertan, y las que ya no vienen quedan huérfanas y se
        // eliminan al hacer flush.
        producto.getPresentaciones().clear();
        producto.getPresentaciones().addAll(resultado);

        if (!resultado.isEmpty()) {
            ProductoPresentacion principal = resultado.get(0);
            producto.setPresentacion(principal.getNombre());
            producto.setUnidadesPorPresentacion(principal.getFactorBase());
            producto.setTamanioPresentacion(
                    PresentacionesCatalogo.tamanio(principal.getNombre()));
            producto.setPresentacionPrincipal(
                    PresentacionesCatalogo.empaque(principal.getNombre()));
        }
    }

    private static String normalizarNombre(String nombre) {
        return nombre == null ? "" : nombre.trim().toLowerCase(Locale.ROOT);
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
