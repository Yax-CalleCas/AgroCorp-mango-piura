package com.mango.agricultura.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración de pagos y QR (prefijo app.pago).
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.pago")
public class PagoProperties {

    private Qr qr = new Qr();
    private Verificacion verificacion = new Verificacion();
    private Webhook webhook = new Webhook();

    @Getter
    @Setter
    public static class Qr {

        /**
         * Secreto HMAC del payload del QR. Obligatorio en producción y con
         * mínimo 32 caracteres (validado al construir el bean).
         */
        private String secret;

        /** BR-P07: vigencia del QR en minutos. */
        private long expiracionMinutos = 15;

        /** HMAC_JSON (por defecto) o MERCHANT_STATIC (banco sin QR dinámico). */
        private String builder = "HMAC_JSON";

        private String merchantName = "AgroCorp Mango SAC";
        private String merchantAccount = "000-0000000000";
        private String merchantCci = "00000000000000000000";
    }

    @Getter
    @Setter
    public static class Verificacion {
        /** MANUAL (defecto) o BANK_WEBHOOK. */
        private String proveedor = "MANUAL";
    }

    @Getter
    @Setter
    public static class Webhook {
        private String secret;
    }
}
