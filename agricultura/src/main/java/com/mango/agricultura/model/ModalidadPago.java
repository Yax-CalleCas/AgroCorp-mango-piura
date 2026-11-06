package com.mango.agricultura.model;

/**
 * Modalidades de pago admitidas. Lista cerrada (BR-P01).
 * Yape/Plin/Tarjeta no son métodos autónomos: se modelan como
 * TRANSFERENCIA_QR con un {@code proveedor} distinto.
 */
public final class ModalidadPago {

    public static final String TRANSFERENCIA_QR = "TRANSFERENCIA_QR";
    public static final String PAGO_EN_TIENDA = "PAGO_EN_TIENDA";

    private ModalidadPago() {
    }

    public static boolean esValida(String valor) {
        return TRANSFERENCIA_QR.equals(valor) || PAGO_EN_TIENDA.equals(valor);
    }
}
