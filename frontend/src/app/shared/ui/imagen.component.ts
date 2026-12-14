import { Component, effect, input, signal } from '@angular/core';

/**
 * Imagen con carga diferida, esqueleto de carga, zoom sutil y respaldo visual.
 */
@Component({
  selector: 'app-imagen',
  standalone: true,
  template: `
    <div
      class="group/img relative overflow-hidden"
      [class.bg-ink-100]="esqueleto()"
      [class]="contenedor()"
      [class.img-zoom]="zoom()"
    >
      @if (!errorCarga() && !cargada() && esqueleto()) {
        <div class="absolute inset-0 skeleton" aria-hidden="true"></div>
      }

      @if (!errorCarga()) {
        <img
          [src]="src()"
          [alt]="alt()"
          [attr.loading]="prioridad() ? 'eager' : 'lazy'"
          [attr.fetchpriority]="prioridad() ? 'high' : 'auto'"
          decoding="async"
          class="h-full w-full transition-all duration-700"
          [class]="ajuste()"
          [class.opacity-0]="!cargada()"
          [class.scale-105]="!cargada()"
          [class.opacity-100]="cargada()"
          (load)="cargada.set(true)"
          (error)="errorCarga.set(true)"
        />
      } @else {
        <div class="flex h-full w-full flex-col items-center justify-center gap-1.5 bg-ink-100 text-ink-400">
          <svg class="h-7 w-7" fill="none" stroke="currentColor" stroke-width="1.5" viewBox="0 0 24 24">
            <path
              stroke-linecap="round"
              stroke-linejoin="round"
              d="M2.25 15.75l5.159-5.159a2.25 2.25 0 013.182 0l5.159 5.159m-1.5-1.5l1.409-1.409a2.25 2.25 0 013.182 0l2.909 2.909M3 20.25h18M3.75 3.75h16.5v16.5H3.75V3.75z"
            />
          </svg>
          <span class="text-[10px] font-medium uppercase tracking-wide">Sin imagen</span>
        </div>
      }
    </div>
  `,
})
export class ImagenComponent {
  readonly src = input.required<string>();
  readonly alt = input('');
  /** Clases de altura del contenedor, ej. "h-48 w-full". */
  readonly contenedor = input('h-48 w-full');
  /** object-cover por defecto; object-contain para fichas técnicas. */
  readonly ajuste = input('object-cover');
  /** Activa el zoom suave al pasar el cursor. */
  readonly zoom = input(true);
  /** Marca la imagen como prioritaria (LCP) y evita la carga diferida. */
  readonly prioridad = input(false);
  /** Muestra un esqueleto mientras la imagen carga. */
  readonly esqueleto = input(true);

  readonly errorCarga = signal(false);
  readonly cargada = signal(false);

  constructor() {
    // Si llega una imagen nueva, vuelve a intentar cargarla.
    effect(() => {
      this.src();
      this.errorCarga.set(false);
      this.cargada.set(false);
    });
  }
}
