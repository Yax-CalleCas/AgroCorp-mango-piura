package com.mango.agricultura.config;

import com.mango.agricultura.model.EtapaFenologica;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.model.VariedadMango;
import com.mango.agricultura.repository.EtapaFenologicaRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.repository.VariedadMangoRepository;
import com.mango.agricultura.service.DominioAgronomico;
import com.mango.agricultura.service.GuiaEtapasCampana;
import com.mango.agricultura.service.impl.CatalogoServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Backfill idempotente del catálogo para bases de datos ya sembradas.
 *
 * Al añadir campos nuevos a etapas (imagen, recomendaciones, errores) y a
 * productos (tamaño y empaque principal), las filas existentes quedan con
 * columnas nulas porque el seed no se vuelve a ejecutar. Este runner completa
 * solo lo que está vacío y vincula los insumos sugeridos con las etapas de la
 * campaña (Kent), sin sobrescribir datos editados por el administrador.
 */
@Component
@RequiredArgsConstructor
@Order(3)
@Slf4j
public class CatalogoEnricher implements CommandLineRunner {

    private final VariedadMangoRepository variedadRepository;
    private final EtapaFenologicaRepository etapaRepository;
    private final ProductoQuimicoRepository productoRepository;

    @Override
    @Transactional
    public void run(String... args) {
        int etapasCompletadas = completarEtapas();
        int vinculosCreados = vincularInsumosCampana();
        int productosCompletados = completarPresentaciones();

        if (etapasCompletadas > 0 || vinculosCreados > 0 || productosCompletados > 0) {
            log.info("Catálogo enriquecido: {} etapas, {} vínculos etapa-insumo, {} productos actualizados",
                    etapasCompletadas, vinculosCreados, productosCompletados);
        }
    }

    /** Completa imagen, recomendaciones y errores comunes solo si están vacíos. */
    private int completarEtapas() {
        int actualizadas = 0;
        List<EtapaFenologica> etapas = etapaRepository.findAll();
        for (EtapaFenologica etapa : etapas) {
            Optional<GuiaEtapasCampana.Contenido> guia =
                    GuiaEtapasCampana.porEtapa(etapa.getCodigo(), etapa.getNombreEtapa());
            if (guia.isEmpty()) {
                continue;
            }
            GuiaEtapasCampana.Contenido contenido = guia.get();
            boolean cambio = false;
            if (!StringUtils.hasText(etapa.getImagenUrl())) {
                etapa.setImagenUrl(contenido.imagenUrl());
                cambio = true;
            }
            if (!StringUtils.hasText(etapa.getRecomendacionesGenerales())) {
                etapa.setRecomendacionesGenerales(contenido.recomendacionesGenerales());
                cambio = true;
            }
            if (!StringUtils.hasText(etapa.getErroresComunes())) {
                etapa.setErroresComunes(contenido.erroresComunes());
                cambio = true;
            }
            if (cambio) {
                etapaRepository.save(etapa);
                actualizadas++;
            }
        }
        return actualizadas;
    }

    /**
     * Asegura que los insumos sugeridos estén asociados a las etapas de la
     * variedad de campaña. Solo añade vínculos ausentes.
     */
    private int vincularInsumosCampana() {
        Optional<VariedadMango> campana =
                variedadRepository.findByNombreIgnoreCase(CatalogoServiceImpl.VARIEDAD_CAMPANA);
        if (campana.isEmpty()) {
            return 0;
        }

        int creados = 0;
        List<EtapaFenologica> etapas = etapaRepository.buscarConFiltros(campana.get().getId(), null);
        for (EtapaFenologica etapa : etapas) {
            Optional<GuiaEtapasCampana.Contenido> guia =
                    GuiaEtapasCampana.porEtapa(etapa.getCodigo(), etapa.getNombreEtapa());
            if (guia.isEmpty()) {
                continue;
            }
            for (String nombreInsumo : guia.get().insumosSugeridos()) {
                Optional<ProductoQuimico> encontrado = productoRepository.findFirstByNombreIgnoreCase(nombreInsumo);
                if (encontrado.isEmpty() || Boolean.FALSE.equals(encontrado.get().getActivo())) {
                    continue;
                }
                ProductoQuimico producto = encontrado.get();
                if (producto.getEtapas() == null) {
                    producto.setEtapas(new ArrayList<>());
                }
                boolean yaVinculado = producto.getEtapas().stream()
                        .anyMatch(vinculada -> vinculada.getId() != null && vinculada.getId().equals(etapa.getId()));
                if (!yaVinculado) {
                    producto.getEtapas().add(etapa);
                    productoRepository.save(producto);
                    creados++;
                }
            }
        }
        return creados;
    }

    /** Infiere tamaño y empaque principal desde la presentación comercial. */
    private int completarPresentaciones() {
        int actualizados = 0;
        for (ProductoQuimico producto : productoRepository.findAll()) {
            boolean cambio = false;
            if (!StringUtils.hasText(producto.getTamanioPresentacion())) {
                String inferido = DominioAgronomico.inferirTamanioPresentacion(producto.getPresentacion());
                if (inferido != null) {
                    producto.setTamanioPresentacion(inferido);
                    cambio = true;
                }
            }
            if (!StringUtils.hasText(producto.getPresentacionPrincipal())) {
                String inferido = DominioAgronomico.inferirPresentacionPrincipal(producto.getPresentacion());
                if (inferido != null) {
                    producto.setPresentacionPrincipal(inferido);
                    cambio = true;
                }
            }
            if (cambio) {
                productoRepository.save(producto);
                actualizados++;
            }
        }
        return actualizados;
    }
}
