package com.mango.agricultura.service.impl;

import com.mango.agricultura.dto.CampanaMangoDto;
import com.mango.agricultura.dto.EtapaFenologicaDto;
import com.mango.agricultura.dto.EtapaRequestDto;
import com.mango.agricultura.dto.PlagaEnfermedadDto;
import com.mango.agricultura.dto.PlagaRequestDto;
import com.mango.agricultura.dto.VariedadMangoDto;
import com.mango.agricultura.dto.VariedadRequestDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.exception.ResourceNotFoundException;
import com.mango.agricultura.mapper.ProductoMapper;
import com.mango.agricultura.model.EtapaFenologica;
import com.mango.agricultura.model.PlagaEnfermedad;
import com.mango.agricultura.model.VariedadMango;
import com.mango.agricultura.repository.EtapaFenologicaRepository;
import com.mango.agricultura.repository.PlagaEnfermedadRepository;
import com.mango.agricultura.repository.VariedadMangoRepository;
import com.mango.agricultura.service.CatalogoService;
import com.mango.agricultura.service.DominioAgronomico;
import com.mango.agricultura.service.ImagenStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;

/**
 * Catálogos agronómicos. Las lecturas son públicas y las escrituras
 * quedan restringidas por la configuración de seguridad.
 */
@Service
@RequiredArgsConstructor
public class CatalogoServiceImpl implements CatalogoService {

    private final VariedadMangoRepository variedadRepository;
    private final PlagaEnfermedadRepository plagaRepository;
    private final EtapaFenologicaRepository etapaRepository;
    private final ProductoMapper productoMapper;
    private final ImagenStorageService imagenStorage;

    // ---------------- Variedades ----------------

    @Override
    @Transactional(readOnly = true)
    public List<VariedadMangoDto> listarVariedades() {
        return variedadRepository.findAll().stream().map(productoMapper::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public VariedadMangoDto obtenerVariedad(Integer id) {
        return productoMapper.toDto(buscarVariedad(id));
    }

    @Override
    @Transactional
    public VariedadMangoDto crearVariedad(VariedadRequestDto request) {
        String nombre = request.getNombre().trim();
        if (variedadRepository.existsByNombreIgnoreCase(nombre)) {
            throw new BusinessException("Ya existe una variedad con el nombre " + nombre,
                    HttpStatus.CONFLICT);
        }
        VariedadMango variedad = VariedadMango.builder().nombre(nombre).build();
        aplicarDatos(variedad, request);
        return productoMapper.toDto(variedadRepository.save(variedad));
    }

    @Override
    @Transactional
    public VariedadMangoDto actualizarVariedad(Integer id, VariedadRequestDto request) {
        VariedadMango variedad = buscarVariedad(id);
        String nombre = request.getNombre().trim();

        if (!variedad.getNombre().equalsIgnoreCase(nombre)
                && variedadRepository.existsByNombreIgnoreCase(nombre)) {
            throw new BusinessException("Ya existe una variedad con el nombre " + nombre,
                    HttpStatus.CONFLICT);
        }

        variedad.setNombre(nombre);
        aplicarDatos(variedad, request);
        return productoMapper.toDto(variedadRepository.save(variedad));
    }

    @Override
    @Transactional
    public void eliminarVariedad(Integer id) {
        VariedadMango variedad = buscarVariedad(id);

        // Regla: no se puede borrar una variedad con etapas registradas.
        if (etapaRepository.countByVariedadId(id) > 0) {
            throw new BusinessException(
                    "No se puede eliminar la variedad porque tiene etapas fenológicas asociadas",
                    HttpStatus.CONFLICT);
        }
        variedadRepository.delete(variedad);
    }

    // ---------------- Plagas y enfermedades ----------------

    @Override
    @Transactional(readOnly = true)
    public List<PlagaEnfermedadDto> listarPlagas(String tipo) {
        var resultado = StringUtils.hasText(tipo)
                ? plagaRepository.findByTipoIgnoreCase(tipo.trim())
                : plagaRepository.findAll();
        return resultado.stream().map(productoMapper::toDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PlagaEnfermedadDto obtenerPlaga(Integer id) {
        return productoMapper.toDto(buscarPlaga(id));
    }

    @Override
    @Transactional
    public PlagaEnfermedadDto crearPlaga(PlagaRequestDto request) {
        String nombre = request.getNombre().trim();
        if (plagaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new BusinessException("Ya existe una plaga o enfermedad con el nombre " + nombre,
                    HttpStatus.CONFLICT);
        }
        PlagaEnfermedad plaga = PlagaEnfermedad.builder().nombre(nombre).build();
        aplicarDatos(plaga, request);
        return productoMapper.toDto(plagaRepository.save(plaga));
    }

    @Override
    @Transactional
    public PlagaEnfermedadDto actualizarPlaga(Integer id, PlagaRequestDto request) {
        PlagaEnfermedad plaga = buscarPlaga(id);
        String nombre = request.getNombre().trim();

        if (!plaga.getNombre().equalsIgnoreCase(nombre)
                && plagaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new BusinessException("Ya existe una plaga o enfermedad con el nombre " + nombre,
                    HttpStatus.CONFLICT);
        }

        plaga.setNombre(nombre);
        aplicarDatos(plaga, request);
        return productoMapper.toDto(plagaRepository.save(plaga));
    }

    @Override
    @Transactional
    public void eliminarPlaga(Integer id) {
        plagaRepository.delete(buscarPlaga(id));
    }

    // ---------------- Etapas fenológicas ----------------

    /** Variedad cuya campaña se expone en el home y en /etapas/campana-mango. */
    public static final String VARIEDAD_CAMPANA = "Kent";

    @Override
    @Transactional(readOnly = true)
    public List<EtapaFenologicaDto> listarEtapas(Integer variedadId, String faseFisiologica) {
        String fase = DominioAgronomico.normalizarFase(faseFisiologica);
        return etapaRepository.buscarConFiltros(variedadId, fase).stream()
                .map(productoMapper::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CampanaMangoDto listarCampanaMango() {
        // La campaña de mango es el ciclo de Kent; si aún no existe esa
        // variedad, se devuelve el catálogo completo de etapas para no ocultar
        // datos reales ya registrados.
        List<EtapaFenologica> etapas = variedadRepository.findByNombreIgnoreCase(VARIEDAD_CAMPANA)
                .map(variedad -> etapaRepository.buscarConFiltros(variedad.getId(), null))
                .orElseGet(() -> etapaRepository.buscarConFiltros(null, null));

        return CampanaMangoDto.builder()
                .etapas(etapas.stream().map(productoMapper::toDto).toList())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public EtapaFenologicaDto obtenerEtapa(Integer id) {
        return productoMapper.toDto(buscarEtapa(id));
    }

    @Override
    @Transactional
    public EtapaFenologicaDto crearEtapa(EtapaRequestDto request) {
        VariedadMango variedad = buscarVariedad(request.getVariedadId());

        if (etapaRepository.existsByVariedadIdAndNombreEtapaIgnoreCase(
                variedad.getId(), request.getNombreEtapa().trim())) {
            throw new BusinessException("La variedad ya tiene una etapa llamada "
                    + request.getNombreEtapa(), HttpStatus.CONFLICT);
        }

        EtapaFenologica etapa = EtapaFenologica.builder().variedad(variedad).build();
        aplicarDatos(etapa, request);
        return productoMapper.toDto(etapaRepository.save(etapa));
    }

    @Override
    @Transactional
    public EtapaFenologicaDto actualizarEtapa(Integer id, EtapaRequestDto request) {
        EtapaFenologica etapa = buscarEtapa(id);
        String imagenAnterior = etapa.getImagenUrl();

        etapa.setVariedad(buscarVariedad(request.getVariedadId()));
        aplicarDatos(etapa, request);

        EtapaFenologica guardada = etapaRepository.save(etapa);
        // Si la imagen cambió y la anterior era una subida del panel, se borra
        // para no acumular archivos huérfanos en el servidor.
        if (!Objects.equals(imagenAnterior, guardada.getImagenUrl())) {
            imagenStorage.eliminar(imagenAnterior);
        }
        return productoMapper.toDto(guardada);
    }

    @Override
    @Transactional
    public void eliminarEtapa(Integer id) {
        EtapaFenologica etapa = buscarEtapa(id);
        etapaRepository.delete(etapa);
        imagenStorage.eliminar(etapa.getImagenUrl());
    }

    // ---------------- Apoyo ----------------

    private VariedadMango buscarVariedad(Integer id) {
        return variedadRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Variedad de mango", id));
    }

    private PlagaEnfermedad buscarPlaga(Integer id) {
        return plagaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plaga o enfermedad", id));
    }

    private EtapaFenologica buscarEtapa(Integer id) {
        return etapaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Etapa fenológica", id));
    }

    private void aplicarDatos(VariedadMango variedad, VariedadRequestDto request) {
        variedad.setDescripcion(request.getDescripcion());
        variedad.setImagenPerfil(request.getImagenPerfil());
        variedad.setCaracteristicasClimaticas(request.getCaracteristicasClimaticas());
        variedad.setOrigen(request.getOrigen());
        variedad.setTemporada(request.getTemporada());
        variedad.setDulzor(request.getDulzor());
        variedad.setAcidez(request.getAcidez());
        variedad.setFibra(request.getFibra());
        variedad.setAroma(request.getAroma());
    }

    private void aplicarDatos(PlagaEnfermedad plaga, PlagaRequestDto request) {
        plaga.setTipo(request.getTipo().trim());
        plaga.setSintomasDescripcion(request.getSintomasDescripcion());
        plaga.setImagenReferencia(request.getImagenReferencia());
        plaga.setNivelRiesgo(DominioAgronomico.normalizarNivelRiesgo(request.getNivelRiesgo()));
    }

    private void aplicarDatos(EtapaFenologica etapa, EtapaRequestDto request) {
        etapa.setNombreEtapa(request.getNombreEtapa().trim());
        etapa.setFaseFisiologica(DominioAgronomico.normalizarFase(request.getFaseFisiologica()));
        etapa.setDescripcion(request.getDescripcion());
        etapa.setRecomendacionesRiego(request.getRecomendacionesRiego());
        etapa.setOrden(request.getOrden());
        etapa.setDiasDuracion(request.getDiasDuracion());

        // Campos opcionales nuevos: null = no modificar (protege a clientes
        // antiguos que aún no envían estos campos en el PUT); "" = limpiar.
        if (request.getImagenUrl() != null) {
            etapa.setImagenUrl(textoOLimpiar(request.getImagenUrl()));
        }
        if (request.getRecomendacionesGenerales() != null) {
            etapa.setRecomendacionesGenerales(textoOLimpiar(request.getRecomendacionesGenerales()));
        }
        if (request.getErroresComunes() != null) {
            etapa.setErroresComunes(textoOLimpiar(request.getErroresComunes()));
        }
    }

    private static String textoOLimpiar(String valor) {
        return StringUtils.hasText(valor) ? valor.trim() : null;
    }
}
