package com.mango.agricultura.service.impl;

import com.mango.agricultura.dto.ParametroManejoRequestDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.repository.ParametroManejoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * BR-FLO02: un parámetro sin fuente verificable no puede registrarse.
 */
@ExtendWith(MockitoExtension.class)
class ParametroManejoServiceImplTest {

    @Mock
    private ParametroManejoRepository parametroRepository;

    @Test
    @DisplayName("Rechaza un parámetro sin fuente y no toca el repositorio")
    void rechazaParametroSinFuente() {
        ParametroManejoServiceImpl service = new ParametroManejoServiceImpl(parametroRepository);

        ParametroManejoRequestDto request = ParametroManejoRequestDto.builder()
                .clave("TEMP_NOCT_MIN_DIAS")
                .fuenteRef("Manual INIA 2019")
                .build();

        assertThatThrownBy(() -> service.crear(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("fuente");

        verifyNoInteractions(parametroRepository);
    }
}
