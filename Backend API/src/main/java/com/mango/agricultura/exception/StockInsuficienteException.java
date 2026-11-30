package com.mango.agricultura.exception;

import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

/**
 * Stock insuficiente al registrar un pedido. Devuelve 409 Conflict.
 * Expresa tanto las presentaciones solicitadas como el consumo en unidad base.
 */
public class StockInsuficienteException extends BusinessException {

    public StockInsuficienteException(String producto, int solicitado, int disponible) {
        super("Stock insuficiente para '" + producto + "': solicitado " + solicitado
                + ", disponible " + disponible, HttpStatus.CONFLICT, "STOCK_INSUFICIENTE");
    }

    public StockInsuficienteException(String producto, int presentacionesSolicitadas,
                                      String disponibleBase, String requeridoBase, String unidad) {
        super("Stock insuficiente para '" + producto + "': se solicitan "
                + presentacionesSolicitadas + " presentación(es), que requieren "
                + requeridoBase + " " + unidad + " y solo hay "
                + disponibleBase + " " + unidad, HttpStatus.CONFLICT, "STOCK_INSUFICIENTE");
    }

    public StockInsuficienteException(String mensaje) {
        super(mensaje, HttpStatus.CONFLICT, "STOCK_INSUFICIENTE");
    }

    public static StockInsuficienteException porBase(String producto, BigDecimal requerido,
                                                     BigDecimal disponible, String unidad) {
        return new StockInsuficienteException("Stock insuficiente para '" + producto
                + "': requerido " + requerido.stripTrailingZeros().toPlainString() + " " + unidad
                + ", disponible " + disponible.stripTrailingZeros().toPlainString() + " " + unidad);
    }
}
