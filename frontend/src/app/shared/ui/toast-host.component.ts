import { Component, inject } from '@angular/core';
import { NotificationService } from '../../core/services/notification.service';
import { IconComponent } from './icon.component';

/**
 * Contenedor global de toasts premium. Se monta una sola vez en cada layout.
 */
@Component({
  selector: 'app-toast-host',
  standalone: true,
  imports: [IconComponent],
  template: `
    <div
      class="pointer-events-none fixed inset-x-0 bottom-4 z-[100] flex flex-col items-center gap-2.5 px-4 sm:inset-x-auto sm:bottom-auto sm:left-auto sm:right-6 sm:top-[84px] sm:items-end sm:px-0"
      role="status"
      aria-live="polite"
    >
      @for (n of notify.notificaciones(); track n.id) {
        <div
          class="pointer-events-auto relative w-full max-w-sm overflow-hidden rounded-xl border bg-white/95 shadow-[0_18px_40px_-18px_rgba(15,23,42,0.35)] backdrop-blur animate-slide-in"
          [class]="
            n.tipo === 'exito'
              ? 'border-brand-200'
              : n.tipo === 'error'
                ? 'border-danger-200'
                : 'border-ink-200'
          "
        >
          <div class="flex items-start gap-3 px-4 py-3.5">
            <span
              class="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-full"
              [class]="
                n.tipo === 'exito'
                  ? 'bg-brand-50 text-brand-700'
                  : n.tipo === 'error'
                    ? 'bg-danger-50 text-danger-700'
                    : 'bg-ink-100 text-ink-600'
              "
            >
              <app-icon
                [name]="n.tipo === 'exito' ? 'circle-check' : n.tipo === 'error' ? 'alert' : 'info'"
                [tamano]="16"
              />
            </span>

            <div class="min-w-0 flex-1">
              <p class="text-[13px] font-semibold text-ink-900">
                {{ n.tipo === 'exito' ? 'Listo' : n.tipo === 'error' ? 'Algo salió mal' : 'Información' }}
              </p>
              <p class="mt-0.5 text-[13px] leading-relaxed text-ink-600">{{ n.mensaje }}</p>
            </div>

            <button
              type="button"
              class="-mr-1 -mt-1 rounded-lg p-1.5 text-ink-400 transition hover:bg-ink-100 hover:text-ink-700"
              (click)="notify.cerrar(n.id)"
              aria-label="Cerrar notificación"
            >
              <app-icon name="x" [tamano]="14" />
            </button>
          </div>

          <!-- Barra de progreso -->
          <span
            class="absolute inset-x-0 bottom-0 h-0.5 origin-left"
            [class]="
              n.tipo === 'exito'
                ? 'bg-brand-500'
                : n.tipo === 'error'
                  ? 'bg-danger-500'
                  : 'bg-ink-400'
            "
            style="animation: toast-progress 5.2s linear forwards"
          ></span>
        </div>
      }
    </div>
  `,
})
export class ToastHostComponent {
  readonly notify = inject(NotificationService);
}
