package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Pago expuesto al frontend.
 *
 * Se conservan todos los campos del contrato anterior (monto, fechaPago) para
 * no romper clientes antiguos; los nuevos se añaden al final.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PagoDto {
    private Integer id;
    private Integer pedidoId;

    /** Compatibilidad: hoy contiene TRANSFERENCIA_QR o PAGO_EN_TIENDA. */
    private String metodoPago;
    private String proveedor;

    /** Compatibilidad con el contrato anterior: monto declarado por el cliente. */
    private BigDecimal monto;

    private BigDecimal montoEsperado;
    private BigDecimal montoRecibido;
    private String moneda;

    /** PENDIENTE | EN_VERIFICACION | COMPLETADO | RECHAZADO | EXPIRADO | REEMBOLSADO. */
    private String estadoPago;

    private String codigoOperacion;
    private String referenciaQr;
    private LocalDateTime qrExpiraEn;
    private Integer verificadoPor;
    private LocalDateTime verificadoEn;
    private String motivoRechazo;
    private String observacion;

    private LocalDateTime fechaPago;

    /** Historial de eventos visibles para el dueño o el admin. */
    private List<PagoEventoDto> eventos;
}
