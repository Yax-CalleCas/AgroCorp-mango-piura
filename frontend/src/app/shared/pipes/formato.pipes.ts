import { Pipe, PipeTransform } from '@angular/core';

/**
 * Formatea importes en soles peruanos: 45.9 → S/ 45.90
 */
@Pipe({ name: 'soles' })
export class SolesPipe implements PipeTransform {
  private readonly formatter = new Intl.NumberFormat('es-PE', {
    style: 'currency',
    currency: 'PEN',
    minimumFractionDigits: 2,
  });

  transform(value: number | null | undefined): string {
    if (value === null || value === undefined || Number.isNaN(value)) {
      return 'S/ 0.00';
    }
    return this.formatter.format(value);
  }
}

/**
 * Fecha legible: 2026-11-05T16:42 → "05 nov 2026, 16:42"
 */
@Pipe({ name: 'fecha' })
export class FechaPipe implements PipeTransform {
  transform(value: string | Date | null | undefined): string {
    if (!value) {
      return '—';
    }
    const fecha = new Date(value);
    if (Number.isNaN(fecha.getTime())) {
      return '—';
    }
    return new Intl.DateTimeFormat('es-PE', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    }).format(fecha);
  }
}

/**
 * Solo fecha: 2026-11-05 → "05 nov 2026"
 */
@Pipe({ name: 'fechaCorta' })
export class FechaCortaPipe implements PipeTransform {
  transform(value: string | Date | null | undefined): string {
    if (!value) {
      return '—';
    }
    const fecha = new Date(value);
    if (Number.isNaN(fecha.getTime())) {
      return '—';
    }
    return new Intl.DateTimeFormat('es-PE', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
    }).format(fecha);
  }
}

/**
 * Texto legible de estados del pedido.
 */
@Pipe({ name: 'estadoPedido' })
export class EstadoPedidoPipe implements PipeTransform {
  private readonly etiquetas: Record<string, string> = {
    PENDIENTE: 'Pendiente',
    PAGADO: 'Pagado',
    EN_PROCESO: 'En proceso',
    ENVIADO: 'Enviado',
    ENTREGADO: 'Entregado',
    CANCELADO: 'Cancelado',
  };

  transform(value: string | null | undefined): string {
    return value ? (this.etiquetas[value] ?? value) : '—';
  }
}

/**
 * Texto legible de estados del pago.
 * Incluye los nuevos estados del contrato (BR-P).
 */
@Pipe({ name: 'estadoPago' })
export class EstadoPagoPipe implements PipeTransform {
  private readonly etiquetas: Record<string, string> = {
    PENDIENTE: 'Pendiente de pago',
    EN_VERIFICACION: 'En verificación',
    COMPLETADO: 'Pago confirmado',
    RECHAZADO: 'Pago rechazado',
    EXPIRADO: 'Pago expirado',
    REEMBOLSADO: 'Reembolsado',
  };

  transform(value: string | null | undefined): string {
    return value ? (this.etiquetas[value] ?? value) : 'Sin pago';
  }
}

/**
 * Texto legible de la modalidad de pago.
 */
@Pipe({ name: 'modalidadPago' })
export class ModalidadPagoPipe implements PipeTransform {
  transform(value: string | null | undefined): string {
    if (value === 'TRANSFERENCIA_QR') {
      return 'Transferencia QR';
    }
    if (value === 'PAGO_EN_TIENDA') {
      return 'Pago en tienda';
    }
    return value ?? 'Sin definir';
  }
}

/**
 * Texto legible de motivos de rechazo del backend.
 */
@Pipe({ name: 'motivoRechazo' })
export class MotivoRechazoPipe implements PipeTransform {
  private readonly etiquetas: Record<string, string> = {
    MONTO_NO_COINCIDE: 'El monto no coincide',
    QR_EXPIRADO: 'El QR expiró',
    CODIGO_DUPLICADO: 'Código de operación duplicado',
    ORDEN_INVALIDA: 'El pedido no admite pagos',
    NO_VERIFICABLE: 'No se pudo verificar',
    PROVEEDOR_ERROR: 'Error del proveedor de pagos',
    MONEDA_INVALIDA: 'Moneda no admitida',
    REFERENCIA_INVALIDA: 'Referencia de QR inválida',
    ESTADO_PAGO_INVALIDO: 'El pago no admite aprobación en su estado actual',
    PEDIDO_CANCELADO: 'El pedido fue cancelado',
  };

  transform(value: string | null | undefined): string {
    if (!value) {
      return '';
    }
    return this.etiquetas[value] ?? value;
  }
}

/**
 * Segundos a formato mm:ss para las cuentas regresivas.
 */
@Pipe({ name: 'cuentaRegresiva' })
export class CuentaRegresivaPipe implements PipeTransform {
  transform(segundos: number | null | undefined): string {
    const total = Math.max(0, Math.floor(segundos ?? 0));
    const minutos = Math.floor(total / 60);
    const resto = total % 60;
    return `${minutos.toString().padStart(2, '0')}:${resto.toString().padStart(2, '0')}`;
  }
}
