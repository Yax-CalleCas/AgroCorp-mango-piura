import { Component, effect, input, output } from '@angular/core';
import { IconComponent } from './icon.component';

/**
 * Modal accesible y reutilizable: cierre con Escape o fondo, bloqueo del
 * scroll del documento y animación de entrada.
 */
@Component({
  selector: 'app-modal',
  standalone: true,
  imports: [IconComponent],
  host: {
    '(document:keydown.escape)': 'alEscape()',
  },
  template: `
    @if (abierto()) {
      <div
        class="fixed inset-0 z-[70] flex items-start justify-center overflow-y-auto p-4 sm:items-center sm:p-6"
        role="dialog"
        aria-modal="true"
        [attr.aria-label]="titulo()"
        (click)="alClickFondo($event)"
      >
        <div class="fixed inset-0 bg-ink-950/60 backdrop-blur-[3px] animate-fade-in"></div>

        <div
          class="relative my-auto flex max-h-[calc(100dvh-2rem)] w-full animate-scale-in flex-col overflow-hidden rounded-2xl border border-white/60 bg-white shadow-2xl sm:max-h-[calc(100dvh-3rem)]"
          [class]="anchoClase()"
          (click)="$event.stopPropagation()"
        >
          <!-- Encabezado -->
          <header class="flex shrink-0 items-start gap-4 border-b border-ink-100 px-5 py-4 sm:px-6">
            <div class="min-w-0 flex-1">
              <h2 class="font-display text-lg font-semibold leading-snug text-ink-900">
                {{ titulo() }}
              </h2>
              @if (subtitulo()) {
                <p class="mt-1 text-sm leading-relaxed text-ink-500">{{ subtitulo() }}</p>
              }
            </div>
            <button
              type="button"
              class="btn-icon -mr-1 shrink-0 text-ink-400 transition hover:bg-ink-100 hover:text-ink-700"
              (click)="cerrar.emit()"
              aria-label="Cerrar"
            >
              <app-icon name="x" [tamano]="18" />
            </button>
          </header>

          <div class="min-h-0 flex-1 overflow-y-auto px-5 py-5 sm:px-6">
            <ng-content />
          </div>
        </div>
      </div>
    }
  `,
})
export class ModalComponent {
  readonly abierto = input(false);
  readonly titulo = input('Detalle');
  readonly subtitulo = input('');
  readonly ancho = input<'sm' | 'md' | 'lg' | 'xl'>('md');
  readonly cerrarConFondo = input(true);
  readonly cerrar = output<void>();

  readonly anchoClase = () => {
    const mapa = {
      sm: 'max-w-md',
      md: 'max-w-xl',
      lg: 'max-w-3xl',
      xl: 'max-w-5xl',
    };
    return mapa[this.ancho()];
  };

  constructor() {
    effect((onCleanup) => {
      const original = document.body.style.overflow;
      if (this.abierto()) {
        document.body.style.overflow = 'hidden';
      }
      onCleanup(() => {
        document.body.style.overflow = original;
      });
    });
  }

  alEscape(): void {
    if (this.abierto()) {
      this.cerrar.emit();
    }
  }

  alClickFondo(evento: MouseEvent): void {
    if (this.cerrarConFondo()) {
      evento.stopPropagation();
      this.cerrar.emit();
    }
  }
}
