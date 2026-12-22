package com.mango.agricultura.model;

/**
 * Motivos de rechazo normalizados (BR-P13). Se guardan en
 * {@code pago.motivo_rechazo} y viajan en la respuesta 409.
 */
public final class MotivoRechazo {

    public static final String MONTO_NO_COINCIDE = "MONTO_NO_COINCIDE";
    public static final String QR_EXPIRADO = "QR_EXPIRADO";
    public static final String CODIGO_DUPLICADO = "CODIGO_DUPLICADO";
    public static final String ORDEN_INVALIDA = "ORDEN_INVALIDA";
    public static final String NO_VERIFICABLE = "NO_VERIFICABLE";
    public static final String PROVEEDOR_ERROR = "PROVEEDOR_ERROR";
    public static final String MONEDA_INVALIDA = "MONEDA_INVALIDA";
    public static final String REFERENCIA_INVALIDA = "REFERENCIA_INVALIDA";

    /** N5: el pago no está en un estado que admita aprobación. */
    public static final String ESTADO_PAGO_INVALIDO = "ESTADO_PAGO_INVALIDO";

    /** N6: el pedido se canceló con un pago pendiente o en verificación. */
    public static final String PEDIDO_CANCELADO = "PEDIDO_CANCELADO";

    private MotivoRechazo() {
    }
}
