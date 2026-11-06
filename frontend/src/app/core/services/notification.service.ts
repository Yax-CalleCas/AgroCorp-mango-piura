import { Injectable, signal } from '@angular/core';

export type TipoNotificacion = 'exito' | 'error' | 'info';

export interface Notificacion {
  id: number;
  tipo: TipoNotificacion;
  mensaje: string;
}

/**
 * Notificaciones tipo toast mediante Signals.
 * El componente ToastHost las renderiza y las autodestruye.
 */
@Injectable({ providedIn: 'root' })
export class NotificationService {
  private readonly _notificaciones = signal<Notificacion[]>([]);
  private contador = 0;

  readonly notificaciones = this._notificaciones.asReadonly();

  exito(mensaje: string): void {
    this.agregar('exito', mensaje);
  }

  error(mensaje: string): void {
    this.agregar('error', mensaje);
  }

  info(mensaje: string): void {
    this.agregar('info', mensaje);
  }

  cerrar(id: number): void {
    this._notificaciones.update((lista) => lista.filter((n) => n.id !== id));
  }

  private agregar(tipo: TipoNotificacion, mensaje: string): void {
    const id = ++this.contador;
    // Mantiene como máximo 4 toasts visibles para no saturar la pantalla.
    this._notificaciones.update((lista) => [...lista.slice(-3), { id, tipo, mensaje }]);
    setTimeout(() => this.cerrar(id), 5200);
  }
}
