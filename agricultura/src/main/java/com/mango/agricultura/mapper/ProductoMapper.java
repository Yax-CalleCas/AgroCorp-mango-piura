package com.mango.agricultura.mapper;

import com.mango.agricultura.dto.EtapaFenologicaDto;
import com.mango.agricultura.dto.PlagaEnfermedadDto;
import com.mango.agricultura.dto.ProductoQuimicoDto;
import com.mango.agricultura.dto.VariedadMangoDto;
import com.mango.agricultura.model.EtapaFenologica;
import com.mango.agricultura.model.PlagaEnfermedad;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.model.VariedadMango;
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
                .unidadMedida(producto.getUnidadMedida())
                .dosisRecomendada(producto.getDosisRecomendada())
                .etapaFisiologicaIdeal(producto.getEtapaFisiologicaIdeal())
                .descripcion(producto.getDescripcion())
                .precio(producto.getPrecio())
                .stock(producto.getStock())
                .unidadesPorPresentacion(producto.getUnidadesPorPresentacion())
                .activo(producto.getActivo())
                .imagenUrl(producto.getImagenUrl())
                .plagasIds(idsPlagas(producto))
                .plagasNombres(nombresPlagas(producto))
                .etapasIds(idsEtapas(producto))
                .etapasNombres(nombresEtapas(producto))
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
                .build();
    }

    private List<Integer> idsPlagas(ProductoQuimico producto) {
        if (producto.getPlagas() == null) {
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
