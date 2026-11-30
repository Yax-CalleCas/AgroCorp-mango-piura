package com.mango.agricultura.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Arrays;

/**
 * Valida al arrancar que los secretos obligatorios existen en producción.
 *
 * En el perfil {@code prod} la aplicación NO arranca si JWT_SECRET,
 * PAYMENT_QR_SECRET o PAYMENT_WEBHOOK_SECRET faltan o son demasiado cortos.
 * En desarrollo se permiten los valores por defecto declarados en
 * application.yaml, pero se avisa por log.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ConfiguracionObligatoria {

    private static final int LONGITUD_MINIMA_SECRETO = 32;

    private final JwtProperties jwtProperties;
    private final PagoProperties pagoProperties;
    private final Environment environment;

    @PostConstruct
    void validar() {
        boolean produccion = Arrays.asList(environment.getActiveProfiles()).contains("prod");

        validar("JWT_SECRET", jwtProperties.getSecret(), produccion);
        validar("PAYMENT_QR_SECRET", pagoProperties.getQr().getSecret(), produccion);
        validar("PAYMENT_WEBHOOK_SECRET", pagoProperties.getWebhook().getSecret(), produccion);

        if (produccion && !StringUtils.hasText(pagoProperties.getQr().getMerchantCci())) {
            throw new IllegalStateException(
                    "PAYMENT_MERCHANT_CCI es obligatorio en producción para el QR estático");
        }
    }

    private void validar(String nombre, String valor, boolean produccion) {
        boolean ausente = !StringUtils.hasText(valor);
        boolean corto = !ausente && valor.trim().length() < LONGITUD_MINIMA_SECRETO;

        if ((ausente || corto) && produccion) {
            throw new IllegalStateException(
                    nombre + " es obligatorio en producción y debe tener al menos "
                            + LONGITUD_MINIMA_SECRETO + " caracteres");
        }
        if (ausente || corto) {
            log.warn("{} usa un valor inseguro de desarrollo; configúralo antes de desplegar", nombre);
        }
    }
}
