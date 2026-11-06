package com.mango.agricultura.service.payment;

/**
 * Puerto de verificación de pagos (sección 10 del contrato).
 *
 * La lógica de negocio NO depende de ningún banco concreto: el validador
 * aplica la regla única y delega aquí la comprobación específica del proveedor.
 */
public interface PaymentVerificationProvider {

    /**
     * Comprueba si el abono existe y coincide.
     *
     * Implementaciones:
     *  - ManualReconciliationProvider: no hay API bancaria; devuelve PENDIENTE
     *    y un humano concilia en el panel admin.
     *  - BankWebhookProvider (futuro): consulta/recibe el webhook firmado del
     *    banco y devuelve APROBADO solo con evidencia.
     */
    ResultadoVerificacion verificar(SolicitudVerificacion solicitud);

    /** Identificador del proveedor para auditoría y métricas. */
    String nombre();
}
