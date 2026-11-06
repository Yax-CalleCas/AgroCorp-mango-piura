package com.mango.agricultura.service.payment;

import com.mango.agricultura.model.Pago;

import java.math.BigDecimal;

/**
 * Resultado de una verificación de pago.
 *
 * {@code APROBADO} es el único estado que permite completar el pago.
 * {@code PENDIENTE} deja el pago EN_VERIFICACION (fail-closed, BR-P19).
 * {@code RECHAZADO} exige motivo.
 */
public record ResultadoVerificacion(
        Estado estado,
        String codigoOperacion,
        BigDecimal montoRecibido,
        String moneda,
        String motivo,
        String mensaje,
        String referenciaExterna) {

    public enum Estado {
        APROBADO,
        PENDIENTE,
        RECHAZADO
    }

    public static ResultadoVerificacion aprobado(String codigo, BigDecimal monto,
                                                 String moneda, String referencia) {
        return new ResultadoVerificacion(Estado.APROBADO, codigo, monto, moneda,
                null, "Pago verificado", referencia);
    }

    public static ResultadoVerificacion pendiente(String mensaje) {
        return new ResultadoVerificacion(Estado.PENDIENTE, null, null, null,
                "NO_VERIFICABLE", mensaje, null);
    }

    public static ResultadoVerificacion rechazado(String motivo, String mensaje) {
        return new ResultadoVerificacion(Estado.RECHAZADO, null, null, null,
                motivo, mensaje, null);
    }

    public static ResultadoVerificacion desdePago(Pago pago, String mensaje) {
        return new ResultadoVerificacion(Estado.PENDIENTE, pago.getCodigoOperacion(),
                pago.getMontoRecibido(), pago.getMoneda(), "NO_VERIFICABLE", mensaje, null);
    }
}
