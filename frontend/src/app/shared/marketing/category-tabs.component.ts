import { Component, computed, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ProductoQuimico } from '../../core/models/api.models';
import {
  APLICACIONES_CATALOGO,
  CATEGORIAS_CATALOGO,
  etiquetaCategoria,
} from '../../core/config/catalogo.config';
import { IconComponent } from '../ui/icon.component';

type VistaCategorias = 'categoria' | 'aplicacion';

/**
 * Pestañas para explorar el catálogo por categoría real del backend o por
 * una agrupación orientativa según la forma de aplicación.
 */
@Component({
  selector: 'app-category-tabs',
  standalone: true,
  imports: [RouterLink, IconComponent],
  template: `
    <section id="categorias" class="container-page py-16 sm:py-20">
      <div class="flex flex-wrap items-end justify-between gap-5">
        <div class="max-w-2xl">
          <span class="eyebrow">
            <span class="h-1 w-1 rounded-full bg-brand-500"></span>
            Catálogo de insumos
          </span>
          <h2 class="section-title mt-2.5">Encuentra el insumo por su uso</h2>
          <p class="section-subtitle">
            Explora las categorías registradas en AgroCorp o agrupa la búsqueda según el tipo de
            aplicación que planeas en tu parcela.
          </p>
        </div>
        <a routerLink="/insumos" class="btn-secondary group">
          Ver todo el catálogo
          <app-icon
            name="arrow-right"
            [tamano]="16"
            class="transition-transform duration-300 group-hover:translate-x-0.5"
          />
        </a>
      </div>

      <div
        class="mt-8 inline-flex rounded-xl border border-ink-200 bg-white p-1 shadow-[0_1px_2px_rgba(15,23,42,0.04)]"
        role="tablist"
        aria-label="Formas de explorar los insumos"
      >
        <button
          type="button"
          id="tab-categorias"
          role="tab"
          class="inline-flex h-11 items-center gap-2 rounded-lg px-4 text-[12px] font-semibold transition"
          [class]="vista() === 'categoria' ? 'bg-brand-700 text-white shadow-sm' : 'text-ink-600 hover:bg-ink-50'"
          [attr.aria-selected]="vista() === 'categoria'"
          aria-controls="panel-categorias"
          (click)="vista.set('categoria')"
        >
          <app-icon name="grid" [tamano]="15" />
          Por categoría
        </button>
        <button
          type="button"
          id="tab-aplicaciones"
          role="tab"
          class="inline-flex h-11 items-center gap-2 rounded-lg px-4 text-[12px] font-semibold transition"
          [class]="vista() === 'aplicacion' ? 'bg-brand-700 text-white shadow-sm' : 'text-ink-600 hover:bg-ink-50'"
          [attr.aria-selected]="vista() === 'aplicacion'"
          aria-controls="panel-aplicaciones"
          (click)="vista.set('aplicacion')"
        >
          <app-icon name="droplet" [tamano]="15" />
          Por aplicación
        </button>
      </div>

      @if (cargando()) {
        <div class="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-3" aria-hidden="true">
          @for (n of [1, 2, 3, 4, 5, 6]; track n) {
            <div class="card flex items-center gap-4 p-5">
              <div class="skeleton h-11 w-11 shrink-0 rounded-xl"></div>
              <div class="flex-1 space-y-2">
                <div class="skeleton h-4 w-1/2"></div>
                <div class="skeleton h-3 w-4/5"></div>
              </div>
            </div>
          }
        </div>
      } @else {
        @switch (vista()) {
          @case ('categoria') {
            <div
              id="panel-categorias"
              role="tabpanel"
              aria-labelledby="tab-categorias"
              class="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-3"
            >
              @for (categoria of categorias; track categoria.valor) {
                @if (conteo(categoria.valor) > 0) {
                  <a
                    [routerLink]="'/insumos'"
                    [queryParams]="{ categoria: categoria.valor }"
                    class="card card-hover group flex items-start gap-4 p-5"
                  >
                    <span
                      class="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-brand-50 text-brand-700 ring-1 ring-inset ring-brand-600/10 transition group-hover:bg-brand-700 group-hover:text-white"
                      aria-hidden="true"
                    >
                      <app-icon [name]="categoria.icono" [tamano]="20" />
                    </span>
                    <span class="min-w-0 flex-1">
                      <span class="flex items-center justify-between gap-2">
                        <span class="font-display text-[15px] font-semibold text-ink-900">
                          {{ categoria.etiqueta }}
                        </span>
                        <span class="badge-neutral shrink-0">
                          {{ conteo(categoria.valor) }}
                          {{ conteo(categoria.valor) === 1 ? 'insumo' : 'insumos' }}
                        </span>
                      </span>
                      <span class="mt-1.5 block text-[12px] leading-relaxed text-ink-500">
                        {{ categoria.descripcion }}
                      </span>
                      <span class="mt-2 inline-flex items-center gap-1 text-[11px] font-semibold text-brand-700">
                        Explorar categoría
                        <app-icon name="arrow-right" [tamano]="11" />
                      </span>
                    </span>
                  </a>
                } @else {
                  <div
                    class="flex items-start gap-4 rounded-2xl border border-dashed border-ink-200 bg-sand-50/70 p-5"
                    aria-disabled="true"
                  >
                    <span
                      class="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-ink-100 text-ink-400"
                      aria-hidden="true"
                    >
                      <app-icon [name]="categoria.icono" [tamano]="20" />
                    </span>
                    <div class="min-w-0 flex-1">
                      <div class="flex flex-wrap items-center gap-2">
                        <p class="font-display text-[15px] font-semibold text-ink-600">
                          {{ categoria.etiqueta }}
                        </p>
                        <span class="badge-neutral">Sin productos</span>
                      </div>
                      <p class="mt-1.5 text-[12px] leading-relaxed text-ink-400">
                        Aún no hay insumos registrados en esta categoría. Un administrador puede
                        incorporarlos al catálogo.
                      </p>
                    </div>
                  </div>
                }
              }
            </div>
          }
          @case ('aplicacion') {
            <div
              id="panel-aplicaciones"
              role="tabpanel"
              aria-labelledby="tab-aplicaciones"
              class="mt-6 grid gap-4 lg:grid-cols-3"
            >
              @for (aplicacion of aplicaciones; track aplicacion.id) {
                <article class="card flex h-full flex-col p-5">
                  <div class="flex items-start gap-4">
                    <span
                      class="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-gold-400/20 text-brand-900 ring-1 ring-inset ring-gold-500/25"
                      aria-hidden="true"
                    >
                      <app-icon [name]="aplicacion.icono" [tamano]="20" />
                    </span>
                    <div class="min-w-0">
                      <h3 class="font-display text-[16px] font-semibold text-ink-900">
                        {{ aplicacion.etiqueta }}
                      </h3>
                      <p class="mt-1 text-[12px] leading-relaxed text-ink-500">
                        {{ aplicacion.descripcion }}
                      </p>
                    </div>
                  </div>

                  <div class="mt-4 flex flex-wrap gap-1.5">
                    @for (categoria of aplicacion.categorias; track categoria) {
                      <a
                        [routerLink]="'/insumos'"
                        [queryParams]="{ categoria: categoria }"
                        class="badge-brand transition hover:bg-brand-100"
                      >
                        {{ etiqueta(categoria) }}
                        @if (conteo(categoria) > 0) {
                          <span class="tabular-nums">· {{ conteo(categoria) }}</span>
                        }
                      </a>
                    }
                  </div>

                  <p class="mt-4 flex-1 text-[10px] leading-relaxed text-ink-400">
                    {{ aplicacion.nota }}
                  </p>

                  <a
                    [routerLink]="'/insumos'"
                    [queryParams]="{ aplicacion: aplicacion.id }"
                    class="btn-secondary btn-sm mt-4 w-full"
                  >
                    Ver insumos de {{ aplicacion.etiqueta }}
                    <app-icon name="arrow-right" [tamano]="13" />
                  </a>
                </article>
              }
            </div>
          }
        }
      }
    </section>
  `,
})
export class CategoryTabsComponent {
  readonly productos = input<ProductoQuimico[]>([]);
  readonly cargando = input(false);

  readonly vista = signal<VistaCategorias>('categoria');

  readonly categorias = CATEGORIAS_CATALOGO;
  readonly aplicaciones = APLICACIONES_CATALOGO;

  private readonly conteos = computed(() => {
    const mapa = new Map<string, number>();
    for (const producto of this.productos()) {
      if (producto.categoria) {
        mapa.set(producto.categoria, (mapa.get(producto.categoria) ?? 0) + 1);
      }
    }
    return mapa;
  });

  conteo(categoria: string): number {
    return this.conteos().get(categoria) ?? 0;
  }

  etiqueta(categoria: string): string {
    return etiquetaCategoria(categoria);
  }
}
