import { Component, input } from '@angular/core';

/**
 * Indicador de carga accesible, con variante compacta y de bloque.
 */
@Component({
  selector: 'app-spinner',
  standalone: true,
  template: `
    <div
      class="flex items-center justify-center gap-3"
      [class]="bloque() ? 'py-16' : 'py-6'"
      role="status"
      [attr.aria-label]="etiqueta()"
    >
      <span class="relative flex h-8 w-8 items-center justify-center">
        <span class="absolute inset-0 rounded-full border-2 border-brand-100"></span>
        <span
          class="absolute inset-0 animate-spin rounded-full border-2 border-transparent border-t-brand-600 border-r-brand-500"
        ></span>
      </span>
      <span class="text-sm font-medium text-ink-500">{{ etiqueta() }}</span>
    </div>
  `,
})
export class SpinnerComponent {
  readonly etiqueta = input('Cargando...');
  readonly bloque = input(false);
}
