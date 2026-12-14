package com.mango.agricultura.service;

import com.mango.agricultura.dto.ParametroManejoDto;
import com.mango.agricultura.dto.ParametroManejoRequestDto;

import java.util.List;

/**
 * Parámetros de manejo versionados y aprobados (BR-FLO02).
 */
public interface ParametroManejoService {

    List<ParametroManejoDto> listar();

    ParametroManejoDto crear(ParametroManejoRequestDto request);
}
