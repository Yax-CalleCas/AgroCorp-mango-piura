package com.mango.agricultura.service.qr;

import com.mango.agricultura.model.Pago;
import com.mango.agricultura.model.Pedido;

/**
 * Construye el contenido del QR (sección 10).
 *
 * Dos implementaciones:
 *  - HmacJsonQrPayloadBuilder: JSON + firma HMAC-SHA256.
 *  - MerchantStaticQrPayloadBuilder: QR estático del comercio (banco sin QR
 *    dinámico); el monto se muestra aparte en la UI.
 */
public interface QrPayloadBuilder {

    String construir(Pedido pedido, Pago pago);

    /** Nombre para auditoría. */
    String nombre();

    /** Indica si el payload incluye un token de un solo uso verificable. */
    default boolean esDinamico() {
        return true;
    }
}
