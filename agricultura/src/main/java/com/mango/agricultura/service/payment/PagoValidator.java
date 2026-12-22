package com.mango.agricultura.service.payment;

import com.mango.agricultura.exception.PagoRechazadoException;
import com.mango.agricultura.model.EstadoPago;
import com.mango.agricultura.model.ModalidadPago;
import com.mango.agricultura.model.MotivoRechazo;
import com.mango.agricultura.model.Pago;
import com.mango.agricultura.model.Pedido;
import com.mango.agricultura.repository.PagoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Regla ÚNICA de validación de pagos (sección 10), aplicada tanto en la
 * declaración del cliente como en la aprobación manual y en el webhook.
 *
 * Orden de comprobaciones:
 *  1. Pedido existe y pertenece al usuario      (se valida antes, en el servicio)
 *  2. Estado del pedido == PENDIENTE
 *  3. Estado del pago apto para aprobar: EN_VERIFICACION, o PENDIENTE de caja
 *  4. montoRecibido.compareTo(total) == 0
 *  5. Moneda == PEN
 *  6. referenciaQr == la del QR vigente
 *  7. qrExpiraEn > now()                        (solo al declarar)
 *  8. codigoOperacion no existe en otro pago
 *  9. El proveedor reporta APROBADO/SETTLED
 */
@Component
@RequiredArgsConstructor
public class PagoValidator {

    private static final String MONEDA_PEN = "PEN";

    private final PagoRepository pagoRepository;

    /**
     * Valida la declaración del cliente de haber transferido.
     *
     * Este método NO aprueba el pago: solo comprueba que los datos declarados
     * son coherentes con el pedido. La aprobación final la decide el proveedor
     * (o el humano en conciliación manual).
     */
    public void validarDeclaracion(Pedido pedido, Pago pago, String referenciaQr,
                                   BigDecimal montoDeclarado, String moneda,
                                   String codigoOperacion) {

        validarPedidoPagable(pedido, pago);

        validarMoneda(moneda, pedido);

        if (montoDeclarado == null) {
            throw rechazo(MotivoRechazo.MONTO_NO_COINCIDE,
                    "Debes indicar el monto que transferiste.",
                    pedido, null);
        }

        // BR-P03: comparación exacta con compareTo, sin tolerancia.
        if (montoDeclarado.compareTo(pedido.getTotal()) != 0) {
            throw rechazo(MotivoRechazo.MONTO_NO_COINCIDE,
                    "El monto transferido no coincide con el total del pedido.",
                    pedido, montoDeclarado);
        }

        if (referenciaQr == null || !referenciaQr.equals(pago.getReferenciaQr())) {
            throw rechazo(MotivoRechazo.REFERENCIA_INVALIDA,
                    "La referencia del QR no corresponde al pago vigente.",
                    pedido, montoDeclarado);
        }

        // BR-P07: QR vencido.
        if (pago.getQrExpiraEn() == null || !pago.getQrExpiraEn().isAfter(LocalDateTime.now())) {
            throw rechazo(MotivoRechazo.QR_EXPIRADO,
                    "El QR del pago expiró. Regenera uno nuevo para continuar.",
                    pedido, montoDeclarado);
        }

        validarCodigoUnico(codigoOperacion, pago.getId(), pedido, montoDeclarado);
    }

    /**
     * Validación completa antes de marcar COMPLETADO (aprobación admin o
     * webhook aprobado). Incluye la comparación del monto realmente recibido.
     *
     * <p>N5: solo se aprueba un pago EN_VERIFICACION (el cliente ya declaró la
     * transferencia y espera revisión humana) o un pago PENDIENTE de caja
     * (PAGO_EN_TIENDA) cuyo pedido sigue vigente. Un pago PENDIENTE de QR no
     * tiene comprobante declarado; EXPIRADO, RECHAZADO, REEMBOLSADO o
     * COMPLETADO nunca se aprueban.
     */
    public void validarAprobacion(Pedido pedido, Pago pago, BigDecimal montoRecibido,
                                  String codigoOperacion) {

        if (!"PENDIENTE".equalsIgnoreCase(pedido.getEstadoPedido())) {
            throw rechazo(MotivoRechazo.ORDEN_INVALIDA,
                    "Solo se puede aprobar el pago de un pedido en estado PENDIENTE.",
                    pedido, montoRecibido, pago.getId());
        }

        validarEstadoAprobable(pedido, pago, montoRecibido);

        if (montoRecibido == null || montoRecibido.compareTo(pedido.getTotal()) != 0) {
            throw rechazo(MotivoRechazo.MONTO_NO_COINCIDE,
                    "El monto recibido no coincide con el total del pedido.",
                    pedido, montoRecibido, pago.getId());
        }

        // BR-P04: moneda única PEN (la aprobación no admite moneda nula).
        if (!MONEDA_PEN.equalsIgnoreCase(pago.getMoneda())) {
            throw rechazo(MotivoRechazo.MONEDA_INVALIDA,
                    "Solo se aceptan pagos en soles (PEN).",
                    pedido, montoRecibido, pago.getId());
        }

        validarCodigoUnico(codigoOperacion, pago.getId(), pedido, montoRecibido);
    }

    private void validarEstadoAprobable(Pedido pedido, Pago pago, BigDecimal montoRecibido) {
        String estado = pago.getEstadoPago() == null ? "" : pago.getEstadoPago().toUpperCase();

        if (EstadoPago.EN_VERIFICACION.equals(estado)) {
            return;
        }

        if (EstadoPago.PENDIENTE.equals(estado)) {
            if (!ModalidadPago.PAGO_EN_TIENDA.equalsIgnoreCase(pago.getMetodoPago())) {
                throw rechazo(MotivoRechazo.ESTADO_PAGO_INVALIDO,
                        "El pago aún no tiene comprobante declarado: no se puede aprobar.",
                        pedido, montoRecibido, pago.getId());
            }
            // N3: la vigencia del pago en caja es la del pedido.
            LocalDateTime ahora = LocalDateTime.now();
            if (pedido.getExpiraEn() != null && !pedido.getExpiraEn().isAfter(ahora)) {
                throw rechazo(MotivoRechazo.ESTADO_PAGO_INVALIDO,
                        "El pedido expiró: el cobro en tienda ya no está vigente.",
                        pedido, montoRecibido, pago.getId());
            }
            return;
        }

        throw rechazo(MotivoRechazo.ESTADO_PAGO_INVALIDO,
                "El pago está en estado " + estado + " y no se puede aprobar.",
                pedido, montoRecibido, pago.getId());
    }

    /** BR-P09/P10: pedido PAGADO, CANCELADO o ENTREGADO no admite pagos. */
    private void validarPedidoPagable(Pedido pedido, Pago pago) {
        String estado = pedido.getEstadoPedido() == null ? "" : pedido.getEstadoPedido().toUpperCase();

        if ("PENDIENTE".equals(estado)) {
            return;
        }

        String mensaje = switch (estado) {
            case "PAGADO" -> "El pedido ya está PAGADO y no admite nuevos pagos.";
            case "CANCELADO" -> "El pedido está CANCELADO y no admite pagos.";
            case "ENTREGADO" -> "El pedido ya fue ENTREGADO y no admite pagos.";
            default -> "El pedido no está en estado PENDIENTE y no admite pagos.";
        };

        throw rechazo(MotivoRechazo.ORDEN_INVALIDA, mensaje, pedido, null, pago.getId());
    }

    /** BR-P04: moneda única PEN. */
    private void validarMoneda(String moneda, Pedido pedido) {
        if (moneda != null && !MONEDA_PEN.equalsIgnoreCase(moneda)) {
            throw rechazo(MotivoRechazo.MONEDA_INVALIDA,
                    "Solo se aceptan pagos en soles (PEN).", pedido, null);
        }
    }

    /** BR-P15: codigoOperacion único global, clave de idempotencia. */
    private void validarCodigoUnico(String codigoOperacion, Integer pagoActualId,
                                    Pedido pedido, BigDecimal monto) {
        if (codigoOperacion == null || codigoOperacion.isBlank()) {
            return;
        }
        pagoRepository.findByCodigoOperacionIgnoreCase(codigoOperacion.trim())
                .filter(otro -> !otro.getId().equals(pagoActualId))
                .ifPresent(otro -> {
                    // Si el mismo código ya está en este pago, es un reintento
                    // idempotente y se permite.
                    throw rechazo(MotivoRechazo.CODIGO_DUPLICADO,
                            "El código de operación ya fue registrado en otro pago.",
                            pedido, monto, pagoActualId);
                });
    }

    private PagoRechazadoException rechazo(String motivo, String mensaje,
                                           Pedido pedido, BigDecimal montoRecibido) {
        return rechazo(motivo, mensaje, pedido, montoRecibido, null);
    }

    private PagoRechazadoException rechazo(String motivo, String mensaje,
                                           Pedido pedido, BigDecimal montoRecibido,
                                           Integer pagoId) {
        return new PagoRechazadoException(motivo, mensaje,
                pedido.getTotal(), montoRecibido, "PEN", pedido.getId());
    }
}
