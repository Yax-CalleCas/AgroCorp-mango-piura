package com.mango.agricultura.service.auth;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * H14: la IP usada por el rate limit no puede ser la del primer salto de
 * X-Forwarded-For (controlado por el atacante).
 */
class ClientIpResolverTest {

    @Test
    @DisplayName("Usa el último salto de X-Forwarded-For y no el primero")
    void usaUltimoSalto() {
        assertThat(ClientIpResolver.resolver("203.0.113.7, 10.0.0.1", "192.168.1.10"))
                .isEqualTo("10.0.0.1");
    }

    @Test
    @DisplayName("Ignora valores vacíos al final de la cabecera")
    void ignoraSaltosVacios() {
        assertThat(ClientIpResolver.resolver("203.0.113.7, 10.0.0.1, , ", null))
                .isEqualTo("10.0.0.1");
    }

    @Test
    @DisplayName("Sin cabecera usa la IP real del socket")
    void sinCabeceraUsaRemoteAddr() {
        assertThat(ClientIpResolver.resolver(null, "192.168.1.10")).isEqualTo("192.168.1.10");
        assertThat(ClientIpResolver.resolver("  ", "192.168.1.10")).isEqualTo("192.168.1.10");
    }
}
