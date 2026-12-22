package com.mango.agricultura.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/**
 * Configuración de pagos y QR (prefijo app.pago).
 *
 * No contiene secretos ni datos de comercio por defecto: los valores reales se
 * inyectan por variables de entorno (o por application-dev.yaml en desarrollo).
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.pago")
public class PagoProperties {

    private Qr qr = new Qr();
    private Verificacion verificacion = new Verificacion();
    private Webhook webhook = new Webhook();

    /**
     * El pago por transferencia QR solo está disponible si el comercio tiene
     * datos reales y válidos: CCI de 20 dígitos, cuenta de 8 a 20 dígitos y
     * nombre no vacío, ninguno de ellos relleno de ceros. Si faltan, la API
     * deshabilita TRANSFERENCIA_QR y solo permite PAGO_EN_TIENDA.
     */
    public boolean isTransferenciaQrDisponible() {
        Qr q = this.qr;
        if (q == null) {
            return false;
        }
        String cci = soloDigitos(q.getMerchantCci());
        String cuenta = soloDigitos(q.getMerchantAccount());

        if (cci == null || cci.length() != 20 || esTodoCeros(cci)) {
            return false;
        }
        if (cuenta == null || cuenta.length() < 8 || cuenta.length() > 20 || esTodoCeros(cuenta)) {
            return false;
        }
        return StringUtils.hasText(q.getMerchantName());
    }

    private static String soloDigitos(String valor) {
        if (!StringUtils.hasText(valor)) {
            return null;
        }
        String limpio = valor.replace("-", "").replace(" ", "").trim();
        return limpio.chars().allMatch(Character::isDigit) ? limpio : null;
    }

    private static boolean esTodoCeros(String valor) {
        return valor.chars().allMatch(c -> c == '0');
    }

    @Getter
    @Setter
    public static class Qr {

        /**
         * Secreto HMAC del payload del QR. Obligatorio en todos los entornos
         * (mínimo 32 caracteres) y sin valor por defecto.
         */
        private String secret;

        /** BR-P07: vigencia del QR en minutos. */
        private long expiracionMinutos = 15;

        /** HMAC_JSON (por defecto) o MERCHANT_STATIC (banco sin QR dinámico). */
        private String builder = "HMAC_JSON";

        private String merchantName;
        private String merchantAccount;
        private String merchantCci;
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
