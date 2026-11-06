import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IconComponent } from './icon.component';

/**
 * Encabezado de página interior con migas, título y acciones.
 */
@Component({
  selector: 'app-page-head',
  standalone: true,
  imports: [IconComponent, RouterLink],
  template: `
    <section class="page-head">
      <div class="container-page relative z-10 py-10 sm:py-14">
        @if (miga()) {
          <a
            [routerLink]="migaRuta()"
            class="mb-5 inline-flex items-center gap-1.5 text-[12px] font-semibold text-ink-500 transition hover:text-brand-700"
          >
            <app-icon name="arrow-left" [tamano]="14" />
            {{ miga() }}
          </a>
        }

        <div class="flex flex-col justify-between gap-6 md:flex-row md:items-end">
          <div class="max-w-2xl">
            @if (etiqueta()) {
              <span class="eyebrow">
                <span class="h-1 w-1 rounded-full bg-brand-500"></span>
                {{ etiqueta() }}
              </span>
            }
            <h1
              class="mt-2.5 font-display text-[30px] font-semibold leading-[1.1] tracking-tight text-ink-900 sm:text-[40px]"
            >
              {{ titulo() }}
            </h1>
            @if (descripcion()) {
              <p class="mt-3 max-w-xl text-sm leading-relaxed text-ink-500 sm:text-[15px]">
                {{ descripcion() }}
              </p>
            }
          </div>

          <div class="flex shrink-0 flex-wrap items-center gap-2">
            <ng-content select="[acciones]" />
          </div>
        </div>
      </div>
    </section>
  `,
})
export class PageHeadComponent {
  readonly etiqueta = input('');
  readonly titulo = input('');
  readonly descripcion = input('');
  readonly miga = input('');
  readonly migaRuta = input('/');
}
