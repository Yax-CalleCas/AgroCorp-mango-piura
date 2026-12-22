package com.mango.agricultura.service.auth;

import com.mango.agricultura.config.AuthProperties;
import com.mango.agricultura.model.IntentoRegistro;
import com.mango.agricultura.repository.IntentoLoginRepository;
import com.mango.agricultura.repository.IntentoRegistroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * H16: la cuota de registro se cuenta por separado de la de login.
 */
class IpRateLimitServiceTest {

    private IntentoLoginRepository intentoLoginRepository;
    private IntentoRegistroRepository intentoRegistroRepository;
    private AuthProperties propiedades;
    private IpRateLimitService servicio;

    @BeforeEach
    void setUp() {
        intentoLoginRepository = mock(IntentoLoginRepository.class);
        intentoRegistroRepository = mock(IntentoRegistroRepository.class);
        propiedades = new AuthProperties();
        propiedades.setRegistroMaxPorIp(5);
        servicio = new IpRateLimitService(intentoLoginRepository, intentoRegistroRepository,
                propiedades);
    }

    @Test
    @DisplayName("Muchos logins desde una IP no consumen la cuota de registro")
    void loginsNoConsumenCuotaDeRegistro() {
        when(intentoLoginRepository.countByIpAndCreadoEnAfter(any(), any())).thenReturn(10L);
        when(intentoRegistroRepository.countByIpAndCreadoEnAfter(any(), any())).thenReturn(1L);

        assertThat(servicio.registroPermitido("10.0.0.1")).isTrue();
    }

    @Test
    @DisplayName("Alcanzar registroMaxPorIp bloquea solo los registros")
    void limiteDeRegistroSeAplicaSoloARegistros() {
        when(intentoRegistroRepository.countByIpAndCreadoEnAfter(any(), any())).thenReturn(5L);

        assertThat(servicio.registroPermitido("10.0.0.1")).isFalse();
    }

    @Test
    @DisplayName("El intento de registro se guarda en su propia tabla")
    void registraEnTablaPropia() {
        cuandoGuardaRegistro();

        servicio.registrarRegistro("10.0.0.1", false, "EMAIL_EXISTENTE");

        ArgumentCaptor<IntentoRegistro> captor = ArgumentCaptor.forClass(IntentoRegistro.class);
        verify(intentoRegistroRepository).save(captor.capture());
        assertThat(captor.getValue().getIp()).isEqualTo("10.0.0.1");
        assertThat(captor.getValue().isExito()).isFalse();
        assertThat(captor.getValue().getMotivo()).isEqualTo("EMAIL_EXISTENTE");
    }

    private void cuandoGuardaRegistro() {
        when(intentoRegistroRepository.save(any(IntentoRegistro.class)))
                .thenAnswer(inv -> inv.getArgument(0));
    }
}
