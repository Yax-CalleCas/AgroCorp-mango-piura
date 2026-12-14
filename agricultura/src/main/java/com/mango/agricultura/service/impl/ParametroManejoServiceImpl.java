package com.mango.agricultura.service.impl;

import com.mango.agricultura.dto.ParametroManejoDto;
import com.mango.agricultura.dto.ParametroManejoRequestDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.model.ParametroManejo;
import com.mango.agricultura.repository.ParametroManejoRepository;
import com.mango.agricultura.security.SecurityUtils;
import com.mango.agricultura.service.ParametroManejoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ParametroManejoServiceImpl implements ParametroManejoService {

    private final ParametroManejoRepository parametroRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ParametroManejoDto> listar() {
        return parametroRepository.findByActivoTrueOrderByClaveAsc().stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional
    public ParametroManejoDto crear(ParametroManejoRequestDto request) {
        String clave = requerido(request.getClave(), "La clave es obligatoria");
        String fuente = requerido(request.getFuente(), "La fuente es obligatoria");
        String fuenteRef = requerido(request.getFuenteRef(),
                "La referencia de la fuente es obligatoria");

        Integer aprobadoPorId = SecurityUtils.getUsuarioId();
        if (aprobadoPorId == null) {
            throw new BusinessException("No hay un usuario autenticado", HttpStatus.UNAUTHORIZED);
        }

        ParametroManejo parametro = ParametroManejo.builder()
                .variedadId(request.getVariedadId())
                .clave(clave)
                .valorNumerico(request.getValorNumerico())
                .unidad(request.getUnidad())
                .fuente(fuente)
                .fuenteRef(fuenteRef)
                .aprobadoPorId(aprobadoPorId)
                .build();

        return toDto(parametroRepository.save(parametro));
    }

    private String requerido(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new BusinessException(mensaje);
        }
        return valor.trim();
    }

    private ParametroManejoDto toDto(ParametroManejo parametro) {
        return ParametroManejoDto.builder()
                .id(parametro.getId())
                .variedadId(parametro.getVariedadId())
                .clave(parametro.getClave())
                .valorNumerico(parametro.getValorNumerico())
                .unidad(parametro.getUnidad())
                .fuente(parametro.getFuente())
                .fuenteRef(parametro.getFuenteRef())
                .aprobadoPorId(parametro.getAprobadoPorId())
                .version(parametro.getVersion())
                .activo(parametro.getActivo())
                .creadoEn(parametro.getCreadoEn())
                .actualizadoEn(parametro.getActualizadoEn())
                .build();
    }
}
