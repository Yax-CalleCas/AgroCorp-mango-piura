import { Component, input } from '@angular/core';
import { IconComponent } from './icon.component';

/**
 * Estado vacío reutilizable para listas sin resultados.
 */
@Component({
  selector: 'app-empty-state',
  standalone: true,
  imports: [IconComponent],
  template: `
    <div
      class="flex flex-col items-center justify-center rounded-2xl border border-dashed border-ink-200 bg-white/70 px-6 py-16 text-center"
    >
      <span
        class="mb-4 flex h-14 w-14 items-center justify-center rounded-2xl bg-brand-50 text-brand-600 ring-1 ring-inset ring-brand-600/10"
        aria-hidden="true"
      >
        <app-icon [name]="icono()" [tamano]="26" />
      </span>
      <h3 class="font-display text-base font-semibold text-ink-900">{{ titulo() }}</h3>
      <p class="mt-1.5 max-w-md text-sm leading-relaxed text-ink-500">{{ mensaje() }}</p>
      <div class="mt-5 flex flex-wrap justify-center gap-2">
        <ng-content />
      </div>
    </div>
  `,
})
export class EmptyStateComponent {
  readonly titulo = input('Sin resultados');
  readonly mensaje = input('No se encontraron elementos para mostrar.');
  readonly icono = input('sprout');
}
