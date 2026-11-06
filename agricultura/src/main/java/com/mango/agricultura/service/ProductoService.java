package com.mango.agricultura.service;

import com.mango.agricultura.dto.ProductoQuimicoDto;
import com.mango.agricultura.dto.ProductoRequestDto;

import java.util.List;

/**
 * Catálogo de insumos agrícolas y sus filtros.
 */
public interface ProductoService {

    List<ProductoQuimicoDto> listar(String nombre, String tipo, String categoria, Integer plagaId,
                                    Integer etapaId, String faseFisiologica, boolean soloConStock);

    ProductoQuimicoDto obtenerPorId(Integer id);

    List<ProductoQuimicoDto> listarPorPlaga(Integer plagaId);

    List<ProductoQuimicoDto> listarPorEtapa(Integer etapaId);

    /** Categorías existentes con su conteo, para poblar los filtros del frontend. */
    List<String> listarCategorias();

    ProductoQuimicoDto crear(ProductoRequestDto request);

    ProductoQuimicoDto actualizar(Integer id, ProductoRequestDto request);

    void eliminar(Integer id);
}
