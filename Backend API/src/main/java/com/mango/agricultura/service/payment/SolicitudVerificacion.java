package com.mango.agricultura.service.payment;

import java.math.BigDecimal;

/**
 * Datos que recibe un proveedor de verificación.
 * No contiene datos personales: solo identificadores, monto y referencia.
 */
public record SolicitudVerificacion(
        Integer pagoId,
        Integer pedidoId,
        String referenciaQr,
        String codigoOperacion,
        BigDecimal montoEsperado,
        BigDecimal montoDeclarado,
        String moneda,
        String proveedor) {
}
