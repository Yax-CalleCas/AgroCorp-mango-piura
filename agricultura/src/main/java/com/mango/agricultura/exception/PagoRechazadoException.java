package com.mango.agricultura.exception;

import com.mango.agricultura.model.MotivoRechazo;
import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

/**
 * Rechazo de pago con montos visibles (BR-P13). Se traduce a HTTP 409 con el
 * cuerpo PagoRechazoDto para que el cliente sepa exactamente qué transferir.
 */
@Getter
public class PagoRechazadoException extends BusinessException {

    private final String motivo;
    private final BigDecimal montoEsperado;
    private final BigDecimal montoRecibido;
    private final String moneda;
    private final Integer pedidoId;
    private final String accionSugerida;

    public PagoRechazadoException(String motivo, String mensaje,
                                  BigDecimal montoEsperado, BigDecimal montoRecibido,
                                  String moneda, Integer pedidoId) {
        super(mensaje, HttpStatus.CONFLICT, motivo);
        this.motivo = motivo;
        this.montoEsperado = montoEsperado;
        this.montoRecibido = montoRecibido;
        this.moneda = moneda;
        this.pedidoId = pedidoId;
        this.accionSugerida = construirAccion(motivo, montoEsperado, moneda);
    }

    private static String construirAccion(String motivo, BigDecimal esperado, String moneda) {
        if (MotivoRechazo.MONTO_NO_COINCIDE.equals(motivo) && esperado != null) {
            String simbolo = "PEN".equalsIgnoreCase(moneda) ? "S/ " : "";
            return "Transfiere exactamente " + simbolo + esperado.toPlainString()
                    + " o contacta a soporte.";
        }
        if (MotivoRechazo.QR_EXPIRADO.equals(motivo)) {
            return "Regenera el QR y vuelve a declarar el pago.";
        }
        if (MotivoRechazo.CODIGO_DUPLICADO.equals(motivo)) {
            return "Verifica el número de operación: ya fue registrado en otro pago.";
        }
        return "Revisa los datos del pago e inténtalo de nuevo.";
    }
}
