package com.mango.agricultura.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.Set;

/**
 * Valida al arrancar que los secretos obligatorios existen y son seguros.
 *
 * <p>En CUALQUIER perfil la aplicación rehúsa arrancar si JWT_SECRET,
 * PAYMENT_QR_SECRET o PAYMENT_WEBHOOK_SECRET faltan o tienen menos de 32
 * caracteres. No hay valores por defecto en application.yaml: en desarrollo se
 * usan los del perfil {@code dev} (application-dev.yaml). Con el perfil
 * {@code prod} también se rechazan los valores de desarrollo conocidos.
 *
 * <p>Los datos del comercio (PAYMENT_MERCHANT_*) no se inventan: si no son
 * reales y válidos, el pago por transferencia QR queda deshabilitado y solo se
 * ofrece PAGO_EN_TIENDA.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ConfiguracionObligatoria {

    private static final int LONGITUD_MINIMA_SECRETO = 32;

    /** Secretos de desarrollo publicados en application-dev.yaml: prohibidos en prod. */
    private static final Set<String> SECRETOS_DEV_CONOCIDOS = Set.of(
            "dev-solo-desarrollo-jwt-secret-agrocorp-2026",
            "dev-solo-desarrollo-qr-secret-agrocorp-2026",
            "dev-solo-desarrollo-webhook-secret-agrocorp-2026",
            "cambia-esta-clave-secreta-de-desarrollo-de-32-caracteres",
            "secreto-de-desarrollo-para-qr-de-pagos-2026-agrocorp",
            "secreto-webhook-desarrollo-2026-agrocorp");

    private final JwtProperties jwtProperties;
    private final PagoProperties pagoProperties;
    private final Environment environment;

    @PostConstruct
    void validar() {
        boolean produccion = Arrays.asList(environment.getActiveProfiles()).contains("prod");

        validar("JWT_SECRET", jwtProperties.getSecret(), produccion);
        validar("PAYMENT_QR_SECRET", pagoProperties.getQr().getSecret(), produccion);
        validar("PAYMENT_WEBHOOK_SECRET", pagoProperties.getWebhook().getSecret(), produccion);

        if (produccion && pagoProperties.getQr().getBuilder() != null
                && pagoProperties.getQr().getBuilder().equalsIgnoreCase("MERCHANT_STATIC")
                && !pagoProperties.isTransferenciaQrDisponible()) {
            log.warn("PAYMENT_QR_BUILDER=MERCHANT_STATIC sin datos de comercio válidos: "
                    + "el pago por transferencia QR quedará DESHABILITADO");
        }

        if (!pagoProperties.isTransferenciaQrDisponible()) {
            log.warn("Transferencia QR DESHABILITADA: configura PAYMENT_MERCHANT_CCI (20 dígitos), "
                    + "PAYMENT_MERCHANT_ACCOUNT y PAYMENT_MERCHANT_NAME con datos reales. "
                    + "Solo estará disponible PAGO_EN_TIENDA.");
        }
    }

    private void validar(String nombre, String valor, boolean produccion) {
        boolean ausente = !StringUtils.hasText(valor);
        boolean corto = !ausente && valor.trim().length() < LONGITUD_MINIMA_SECRETO;

        if (ausente || corto) {
            throw new IllegalStateException(
                    nombre + " es obligatorio y debe tener al menos "
                            + LONGITUD_MINIMA_SECRETO + " caracteres. "
                            + "Defínelo por variable de entorno (en desarrollo usa el perfil dev).");
        }
        if (produccion && SECRETOS_DEV_CONOCIDOS.contains(valor.trim())) {
            throw new IllegalStateException(
                    nombre + " usa un secreto de desarrollo conocido; cámbialo antes de usar el perfil prod.");
        }
    }
}
