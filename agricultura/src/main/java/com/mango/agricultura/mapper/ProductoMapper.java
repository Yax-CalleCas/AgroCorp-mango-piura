package com.mango.agricultura.mapper;

import com.mango.agricultura.dto.EtapaFenologicaDto;
import com.mango.agricultura.dto.PlagaEnfermedadDto;
import com.mango.agricultura.dto.PresentacionDto;
import com.mango.agricultura.dto.ProductoQuimicoDto;
import com.mango.agricultura.dto.VariedadMangoDto;
import com.mango.agricultura.model.EtapaFenologica;
import com.mango.agricultura.model.PlagaEnfermedad;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.model.VariedadMango;
import com.mango.agricultura.service.PresentacionesCatalogo;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * Conversión de entidades agronómicas a DTOs.
 * Se centraliza aquí para no exponer entidades JPA en los controladores.
 */
@Component
public class ProductoMapper {

    public ProductoQuimicoDto toDto(ProductoQuimico producto) {
        if (producto == null) {
            return null;
        }
        return ProductoQuimicoDto.builder()
                .id(producto.getId())
                .nombre(producto.getNombre())
                .tipo(producto.getTipo())
                .categoria(producto.getCategoria())
                .composicion(producto.getComposicion())
                .presentacion(producto.getPresentacion())
                .tamanioPresentacion(producto.getTamanioPresentacion())
                .presentacionPrincipal(producto.getPresentacionPrincipal())
                .unidadMedida(producto.getUnidadMedida())
                .dosisRecomendada(producto.getDosisRecomendada())
                .etapaFisiologicaIdeal(producto.getEtapaFisiologicaIdeal())
                .descripcion(producto.getDescripcion())
                .precio(producto.getPrecio())
                .stock(producto.getStock())
                .unidadesPorPresentacion(producto.getUnidadesPorPresentacion())
                .activo(producto.getActivo())
                .imagenUrl(producto.getImagenUrl())
                .ingredienteActivo(producto.getIngredienteActivo())
                .registroSenasa(producto.getRegistroSenasa())
                .categoriaToxica(producto.getCategoriaToxica())
                .periodoCarenciaDias(producto.getPeriodoCarenciaDias())
                .fichaTecnicaUrl(producto.getFichaTecnicaUrl())
                .hojaSeguridadUrl(producto.getHojaSeguridadUrl())
                .tipoAplicacion(producto.getTipoAplicacion())
                .plagasIds(idsPlagas(producto))
                .plagasNombres(nombresPlagas(producto))
                .etapasIds(idsEtapas(producto))
                .etapasNombres(nombresEtapas(producto))
                .presentaciones(presentaciones(producto))
                .build();
    }

    public PlagaEnfermedadDto toDto(PlagaEnfermedad plaga) {
        if (plaga == null) {
            return null;
        }
        return PlagaEnfermedadDto.builder()
                .id(plaga.getId())
                .nombre(plaga.getNombre())
                .tipo(plaga.getTipo())
                .sintomasDescripcion(plaga.getSintomasDescripcion())
                .imagenReferencia(plaga.getImagenReferencia())
                .nivelRiesgo(plaga.getNivelRiesgo())
                .build();
    }

    public VariedadMangoDto toDto(VariedadMango variedad) {
        if (variedad == null) {
            return null;
        }
        return VariedadMangoDto.builder()
                .id(variedad.getId())
                .nombre(variedad.getNombre())
                .descripcion(variedad.getDescripcion())
                .imagenPerfil(variedad.getImagenPerfil())
                .caracteristicasClimaticas(variedad.getCaracteristicasClimaticas())
                .origen(variedad.getOrigen())
                .temporada(variedad.getTemporada())
                .dulzor(variedad.getDulzor())
                .acidez(variedad.getAcidez())
                .fibra(variedad.getFibra())
                .aroma(variedad.getAroma())
                .totalEtapas(variedad.getEtapas() != null ? variedad.getEtapas().size() : 0)
                .build();
    }

    public EtapaFenologicaDto toDto(EtapaFenologica etapa) {
        if (etapa == null) {
            return null;
        }
        return EtapaFenologicaDto.builder()
                .id(etapa.getId())
                .variedadId(etapa.getVariedad() != null ? etapa.getVariedad().getId() : null)
                .nombreVariedad(etapa.getVariedad() != null ? etapa.getVariedad().getNombre() : null)
                .nombreEtapa(etapa.getNombreEtapa())
                .codigo(etapa.getCodigo())
                .faseFisiologica(etapa.getFaseFisiologica())
                .descripcion(etapa.getDescripcion())
                .recomendacionesRiego(etapa.getRecomendacionesRiego())
                .orden(etapa.getOrden())
                .diasDuracion(etapa.getDiasDuracion())
                .imagenUrl(etapa.getImagenUrl())
                .recomendacionesGenerales(etapa.getRecomendacionesGenerales())
                .erroresComunes(etapa.getErroresComunes())
                .insumosRecomendados(insumosRecomendados(etapa))
                .build();
    }

    /**
     * IDs de los insumos activos vinculados a la etapa. La relación vive en
     * {@code producto_etapa} (lado propietario: ProductoQuimico.etapas), por lo
     * que se lee del lado inverso para no duplicar datos.
     */
    private List<Integer> insumosRecomendados(EtapaFenologica etapa) {
        if (etapa.getProductos() == null) {
            return Collections.emptyList();
        }
        return etapa.getProductos().stream()
                .filter(producto -> producto != null
                        && producto.getId() != null
                        && !Boolean.FALSE.equals(producto.getActivo()))
                .map(ProductoQuimico::getId)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * Presentaciones comerciales con precio y disponibilidad calculada a partir
     * del stock en unidad base. Si el producto aún no tiene presentaciones se
     * expone una sola heredada para no romper el catálogo.
     */
    private List<PresentacionDto> presentaciones(ProductoQuimico producto) {
        if (producto.getPresentaciones() != null && !producto.getPresentaciones().isEmpty()) {
            return producto.getPresentaciones().stream()
                    .filter(p -> !Boolean.FALSE.equals(p.getActivo()))
                    .map(p -> PresentacionDto.builder()
                            .id(p.getId())
                            .nombre(p.getNombre())
                            .factorBase(p.getFactorBase())
                            .precio(p.getPrecio())
                            .unidadBase(producto.getUnidadMedida())
                            .empaque(PresentacionesCatalogo.empaque(p.getNombre()))
                            .disponibles(PresentacionesCatalogo.disponibles(
                                    producto.getStock(), p.getFactorBase()))
                            .build())
                    .toList();
        }
        if (producto.getPresentacion() == null && producto.getUnidadesPorPresentacion() == null) {
            return Collections.emptyList();
        }
        return List.of(PresentacionDto.builder()
                .id(null)
                .nombre(producto.getPresentacion() != null
                        ? producto.getPresentacion() : "Presentación")
                .factorBase(producto.getUnidadesPorPresentacion() != null
                        ? producto.getUnidadesPorPresentacion() : java.math.BigDecimal.ONE)
                .precio(producto.getPrecio())
                .unidadBase(producto.getUnidadMedida())
                .empaque(PresentacionesCatalogo.empaque(producto.getPresentacion()))
                .disponibles(PresentacionesCatalogo.disponibles(producto.getStock(),
                        producto.getUnidadesPorPresentacion() != null
                                ? producto.getUnidadesPorPresentacion()
                                : java.math.BigDecimal.ONE))
                .build());
    }

    private List<Integer> idsPlagas(ProductoQuimico producto) {        if (producto.getPlagas() == null) {
            return Collections.emptyList();
        }
        return producto.getPlagas().stream().map(PlagaEnfermedad::getId).toList();
    }

    private List<String> nombresPlagas(ProductoQuimico producto) {
        if (producto.getPlagas() == null) {
            return Collections.emptyList();
        }
        return producto.getPlagas().stream().map(PlagaEnfermedad::getNombre).toList();
    }

    private List<Integer> idsEtapas(ProductoQuimico producto) {
        if (producto.getEtapas() == null) {
            return Collections.emptyList();
        }
        return producto.getEtapas().stream().map(EtapaFenologica::getId).toList();
    }

    private List<String> nombresEtapas(ProductoQuimico producto) {
        if (producto.getEtapas() == null) {
            return Collections.emptyList();
        }
        return producto.getEtapas().stream().map(EtapaFenologica::getNombreEtapa).toList();
    }
}
