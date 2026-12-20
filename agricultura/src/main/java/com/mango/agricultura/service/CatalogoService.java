package com.mango.agricultura.service;

import com.mango.agricultura.dto.CampanaMangoDto;
import com.mango.agricultura.dto.EtapaFenologicaDto;
import com.mango.agricultura.dto.EtapaRequestDto;
import com.mango.agricultura.dto.PlagaEnfermedadDto;
import com.mango.agricultura.dto.PlagaRequestDto;
import com.mango.agricultura.dto.VariedadMangoDto;
import com.mango.agricultura.dto.VariedadRequestDto;

import java.util.List;

/**
 * Catálogos agronómicos: variedades, plagas y etapas fenológicas.
 */
public interface CatalogoService {

    List<VariedadMangoDto> listarVariedades();

    VariedadMangoDto obtenerVariedad(Integer id);

    VariedadMangoDto crearVariedad(VariedadRequestDto request);

    VariedadMangoDto actualizarVariedad(Integer id, VariedadRequestDto request);

    void eliminarVariedad(Integer id);

    List<PlagaEnfermedadDto> listarPlagas(String tipo);

    PlagaEnfermedadDto obtenerPlaga(Integer id);

    PlagaEnfermedadDto crearPlaga(PlagaRequestDto request);

    PlagaEnfermedadDto actualizarPlaga(Integer id, PlagaRequestDto request);

    void eliminarPlaga(Integer id);

    List<EtapaFenologicaDto> listarEtapas(Integer variedadId, String faseFisiologica);

    /**
     * Etapas de la campaña de mango (ciclo principal de la variedad Kent),
     * enriquecidas con imagen, recomendaciones, errores comunes e insumos.
     */
    CampanaMangoDto listarCampanaMango();

    EtapaFenologicaDto obtenerEtapa(Integer id);

    EtapaFenologicaDto crearEtapa(EtapaRequestDto request);

    EtapaFenologicaDto actualizarEtapa(Integer id, EtapaRequestDto request);

    void eliminarEtapa(Integer id);
}
