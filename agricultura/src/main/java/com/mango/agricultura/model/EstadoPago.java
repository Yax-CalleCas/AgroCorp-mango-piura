package com.mango.agricultura.model;

/**
 * Estados del pago y transiciones válidas.
 *
 * <pre>
 * (nuevo) -> PENDIENTE -> EN_VERIFICACION -> COMPLETADO
 *                         \-> RECHAZADO
 * PENDIENTE / EN_VERIFICACION -> EXPIRADO (TTL)
 * COMPLETADO -> REEMBOLSADO (solo cancelación de pedido)
 * RECHAZADO / EXPIRADO -> nuevo intento -> PENDIENTE
 * </pre>
 */
public final class EstadoPago {

    public static final String PENDIENTE = "PENDIENTE";
    public static final String EN_VERIFICACION = "EN_VERIFICACION";
    public static final String COMPLETADO = "COMPLETADO";
    public static final String RECHAZADO = "RECHAZADO";
    public static final String EXPIRADO = "EXPIRADO";
    public static final String REEMBOLSADO = "REEMBOLSADO";

    public static final java.util.Set<String> ACTIVOS =
            java.util.Set.of(PENDIENTE, EN_VERIFICACION, COMPLETADO);

    private EstadoPago() {
    }

    public static boolean esActivo(String estado) {
        return estado != null && ACTIVOS.contains(estado);
    }
}
