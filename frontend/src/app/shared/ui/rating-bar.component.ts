import { Component, computed, input } from '@angular/core';

/**
 * Barra de valor 1-5 usada en el perfil sensorial de las variedades.
 */
@Component({
  selector: 'app-rating-bar',
  standalone: true,
  template: `
    <div class="flex items-center gap-3">
      <span class="w-[58px] shrink-0 text-[12px] font-medium text-ink-500">{{ etiqueta() }}</span>
      <div
        class="flex flex-1 gap-1"
        role="img"
        [attr.aria-label]="etiqueta() + ': ' + (valor() ?? 0) + ' de 5'"
      >
        @for (n of niveles; track n) {
          <span
            class="h-1.5 flex-1 rounded-full transition-colors duration-500"
            [class]="n <= (valor() ?? 0) ? colorActivo() : 'bg-ink-200/70'"
          ></span>
        }
      </div>
      <span class="w-5 text-right text-[12px] font-semibold tabular-nums text-ink-700">
        {{ valor() ?? '—' }}
      </span>
    </div>
  `,
})
export class RatingBarComponent {
  readonly etiqueta = input.required<string>();
  readonly valor = input<number | null>(null);
  readonly color = input<'emerald' | 'amber'>('emerald');

  readonly niveles = [1, 2, 3, 4, 5];

  readonly colorActivo = computed(() =>
    this.color() === 'amber' ? 'bg-gold-400' : 'bg-brand-500',
  );
}
