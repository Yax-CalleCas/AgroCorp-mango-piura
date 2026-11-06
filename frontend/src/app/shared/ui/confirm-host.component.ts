import { Component, inject } from '@angular/core';
import { ConfirmService } from './confirm.service';
import { IconComponent } from './icon.component';

/**
 * Host global del diálogo de confirmación. Se monta una sola vez en cada layout.
 */
@Component({
  selector: 'app-confirm-host',
  standalone: true,
  imports: [IconComponent],
  host: {
    '(document:keydown.escape)': 'responder(false)',
  },
  template: `
    @if (confirm.pendiente(); as p) {
      <div
        class="fixed inset-0 z-[90] flex items-center justify-center p-4"
        role="alertdialog"
        aria-modal="true"
        [attr.aria-label]="p.titulo"
      >
        <div
          class="absolute inset-0 bg-ink-950/60 backdrop-blur-[3px] animate-fade-in"
          (click)="responder(false)"
        ></div>

        <div
          class="relative w-full max-w-md animate-scale-in rounded-2xl border border-white/70 bg-white p-6 shadow-2xl"
        >
          <div
            class="flex h-12 w-12 items-center justify-center rounded-2xl"
            [class]="p.peligro ? 'bg-danger-50 text-danger-700' : 'bg-brand-50 text-brand-700'"
          >
            <app-icon [name]="p.peligro ? 'alert' : 'info'" [tamano]="23" />
          </div>

          <h2 class="mt-4 font-display text-lg font-semibold text-ink-900">{{ p.titulo }}</h2>
          <p class="mt-1.5 text-sm leading-relaxed text-ink-500">{{ p.mensaje }}</p>

          <div class="mt-6 flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
            <button type="button" class="btn-secondary" (click)="responder(false)">
              {{ p.etiquetaCancelar ?? 'Cancelar' }}
            </button>
            <button
              type="button"
              [class]="p.peligro ? 'btn-danger' : 'btn-primary'"
              (click)="responder(true)"
            >
              {{ p.etiquetaConfirmar ?? 'Confirmar' }}
            </button>
          </div>
        </div>
      </div>
    }
  `,
})
export class ConfirmHostComponent {
  readonly confirm = inject(ConfirmService);

  responder(valor: boolean): void {
    this.confirm.responder(valor);
  }
}
