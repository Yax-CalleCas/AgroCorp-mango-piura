import { Injectable, signal } from '@angular/core';

export interface ConfirmOpciones {
  titulo: string;
  mensaje: string;
  etiquetaConfirmar?: string;
  etiquetaCancelar?: string;
  peligro?: boolean;
}

interface ConfirmPendiente extends ConfirmOpciones {
  resolver: (valor: boolean) => void;
}

/**
 * Diálogo de confirmación con estética premium, en reemplazo de `confirm()`.
 * Uso: `if (await this.confirm.confirmar({...})) { ... }`
 */
@Injectable({ providedIn: 'root' })
export class ConfirmService {
  private readonly _pendiente = signal<ConfirmPendiente | null>(null);
  readonly pendiente = this._pendiente.asReadonly();

  confirmar(opciones: ConfirmOpciones): Promise<boolean> {
    return new Promise<boolean>((resolver) => {
      this._pendiente.set({ ...opciones, resolver });
    });
  }

  responder(valor: boolean): void {
    this._pendiente()?.resolver(valor);
    this._pendiente.set(null);
  }
}
