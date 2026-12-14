import { Component, input } from '@angular/core';

/**
 * Esqueleto de carga repetible para grids de tarjetas.
 */
@Component({
  selector: 'app-grid-skeleton',
  standalone: true,
  template: `
    <div
      class="grid gap-5 sm:grid-cols-2 lg:grid-cols-3"
      role="status"
      aria-live="polite"
      aria-label="Cargando contenido"
    >
      @for (n of items(); track n) {
        <div class="card overflow-hidden" aria-hidden="true">
          <div class="skeleton h-44 w-full"></div>
          <div class="space-y-3 p-5">
            <div class="skeleton h-3 w-1/3"></div>
            <div class="skeleton h-5 w-3/4"></div>
            <div class="skeleton h-3 w-full"></div>
            <div class="skeleton h-3 w-5/6"></div>
            <div class="skeleton h-11 w-full"></div>
          </div>
        </div>
      }
      <span class="sr-only">Cargando contenido…</span>
    </div>
  `,
})
export class GridSkeletonComponent {
  readonly items = input<number[]>([1, 2, 3, 4, 5, 6]);
}
