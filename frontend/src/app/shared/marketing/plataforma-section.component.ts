import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IconComponent } from '../ui/icon.component';

/**
 * Presentación de la plataforma AgroCorp: fenología, catálogo, asesor IA,
 * territorio y acompañamiento. Los conteos llegan del backend; si aún no
 * cargan se muestran como guion, nunca como cifras inventadas.
 */
@Component({
  selector: 'app-plataforma-section',
  standalone: true,
  imports: [RouterLink, IconComponent],
  template: `
    <section id="plataforma" class="relative overflow-hidden bg-white py-20 sm:py-24">
      <div
        class="pointer-events-none absolute -right-40 top-0 h-[32rem] w-[32rem] rounded-full bg-brand-100/50 blur-3xl"
        aria-hidden="true"
      ></div>

      <div class="container-page relative">
        <div class="flex flex-col gap-8 lg:flex-row lg:items-end lg:justify-between">
          <div class="max-w-2xl">
            <span class="eyebrow">
              <span class="h-1 w-1 rounded-full bg-brand-500"></span>
              La plataforma
            </span>
            <h2 class="section-title mt-3">
              Todo el ciclo del mango,
              <span class="text-brand-700">en un solo lugar.</span>
            </h2>
            <p class="section-subtitle">
              Catálogo técnico, etapas fenológicas, territorio y asesoría conectados. La información
              que necesitas para decidir en campo, sin saltar entre herramientas.
            </p>
          </div>

          <dl class="grid grid-cols-2 gap-x-8 gap-y-4 sm:grid-cols-4 lg:shrink-0 lg:text-right">
            @for (metrica of metricas(); track metrica.etiqueta) {
              <div>
                <dd class="font-display text-[28px] font-semibold leading-none tracking-tight text-ink-900">
                  {{ metrica.valor }}
                </dd>
                <dt class="mt-1.5 text-[10px] font-bold uppercase tracking-[0.14em] text-ink-400">
                  {{ metrica.etiqueta }}
                </dt>
              </div>
            }
          </dl>
        </div>

        <div class="mt-12 grid gap-4 lg:grid-cols-3">
          <!-- Fenología -->
          <article
            class="relative overflow-hidden rounded-[1.75rem] bg-ink-950 p-7 text-white sm:p-9"
          >
            <div class="absolute inset-0 opacity-30 surface-grid" aria-hidden="true"></div>
            <div
              class="pointer-events-none absolute -right-20 -top-20 h-64 w-64 rounded-full bg-brand-500/25 blur-3xl"
              aria-hidden="true"
            ></div>

            <div class="relative">
              <span
                class="inline-flex items-center gap-1.5 rounded-full border border-white/15 bg-white/[0.06] px-3 py-1 text-[10px] font-bold uppercase tracking-[0.14em] text-brand-200"
              >
                <app-icon name="sprout" [tamano]="12" />
                Fenología conectada
              </span>
              <h3 class="mt-5 max-w-md font-display text-[26px] font-semibold leading-tight text-white sm:text-[30px]">
                El ciclo del mango, etapa por etapa.
              </h3>
              <p class="mt-2.5 max-w-lg text-[13px] leading-relaxed text-brand-100/65">
                Cada momento del cultivo enlazado a su manejo, sus recomendaciones y los insumos del
                catálogo. Sin recetas genéricas ni umbrales sin fuente.
              </p>

              <ol class="mt-7 flex flex-wrap items-center gap-x-1 gap-y-3">
                @for (etapa of etapasCiclo; track etapa; let i = $index) {
                  <li class="flex items-center gap-1">
                    <span
                      class="flex h-8 w-8 items-center justify-center rounded-full border border-white/15 bg-white/[0.06] text-[10px] font-bold text-brand-100"
                    >
                      {{ i + 1 }}
                    </span>
                    <span class="px-1 text-[10px] font-semibold text-brand-100/75">{{ etapa }}</span>
                    @if (i < etapasCiclo.length - 1) {
                      <span class="mx-2 hidden h-px w-6 bg-white/20 sm:block" aria-hidden="true"></span>
                    }
                  </li>
                }
              </ol>

              <a
                routerLink="/asesoramiento"
                class="mt-7 inline-flex items-center gap-1.5 text-[12px] font-semibold text-gold-300 transition hover:gap-2.5"
              >
                Ver ciclo fenológico
                <app-icon name="arrow-right" [tamano]="14" />
              </a>
            </div>
          </article>

          <!-- Catálogo -->
          <article class="flex flex-col rounded-[1.75rem] border border-ink-200/80 bg-sand-50 p-7">
            <span class="badge-brand w-fit">
              <app-icon name="flask" [tamano]="11" />
              Catálogo técnico
            </span>
            <h3 class="mt-4 font-display text-[21px] font-semibold leading-snug text-ink-900">
              Fichas que responden antes de comprar.
            </h3>
            <ul class="mt-5 flex-1 space-y-3">
              @for (fila of catalogo; track fila) {
                <li class="flex items-start gap-2.5 text-[12px] leading-snug text-ink-600">
                  <app-icon name="check" [tamano]="13" class="mt-0.5 shrink-0 text-brand-600" />
                  {{ fila }}
                </li>
              }
            </ul>
            <a
              routerLink="/insumos"
              class="mt-6 inline-flex items-center gap-1.5 text-[12px] font-semibold text-brand-700 transition hover:gap-2.5"
            >
              Explorar insumos
              <app-icon name="arrow-right" [tamano]="14" />
            </a>
          </article>

          <!-- Asesor IA -->
          <article class="flex flex-col rounded-[1.75rem] border border-ink-200/80 bg-white p-7">
            <span class="badge-brand w-fit">
              <app-icon name="sparkles" [tamano]="11" />
              Asesor IA
            </span>
            <h3 class="mt-4 font-display text-[21px] font-semibold leading-snug text-ink-900">
              Respuestas con cita, no con memoria.
            </h3>

            <div class="mt-5 flex-1 space-y-2">
              <p class="ml-6 rounded-2xl rounded-br-md bg-ink-100 px-3.5 py-2.5 text-[11px] leading-snug text-ink-700">
                ¿Cómo manejo el riego en floración?
              </p>
              <div class="mr-4 rounded-2xl rounded-bl-md border border-brand-600/15 bg-brand-50/70 px-3.5 py-2.5">
                <p class="text-[11px] leading-snug text-brand-900">
                  Revisemos la etapa registrada y el manejo validado para tu variedad.
                </p>
                <p class="mt-2 border-t border-brand-600/10 pt-2 text-[9px] font-medium text-brand-700">
                  Base AgroCorp · fuente verificable
                </p>
              </div>
            </div>

            <a
              routerLink="/chat"
              class="mt-6 inline-flex items-center gap-1.5 text-[12px] font-semibold text-brand-700 transition hover:gap-2.5"
            >
              Abrir asesor IA
              <app-icon name="arrow-right" [tamano]="14" />
            </a>
          </article>
        </div>

        <!-- Cobertura y acompañamiento -->
        <div
          class="mt-4 flex flex-col gap-3 rounded-2xl border border-ink-200/80 bg-sand-50 px-5 py-4 sm:flex-row sm:items-center sm:justify-between"
        >
          <p class="flex flex-wrap items-center gap-2 text-[11px] text-ink-500">
            <app-icon name="map-pin" [tamano]="13" class="text-brand-600" />
            <span class="font-semibold text-ink-700">Cobertura en Piura:</span>
            @for (zona of zonas; track zona) {
              <span class="rounded-full border border-ink-200 bg-white px-2 py-0.5 text-[10px] font-semibold text-ink-600">
                {{ zona }}
              </span>
            }
          </p>
          <a
            routerLink="/asesoramiento"
            class="inline-flex shrink-0 items-center gap-1.5 text-[12px] font-semibold text-brand-700 transition hover:gap-2.5"
          >
            Hablar con un agrónomo
            <app-icon name="arrow-right" [tamano]="14" />
          </a>
        </div>
      </div>
    </section>
  `,
})
export class PlataformaSectionComponent {
  readonly variedadesCount = input(0);
  readonly etapasCount = input(0);
  readonly productosCount = input(0);

  readonly etapasCiclo = ['Brotación', 'Inducción', 'Floración', 'Cuajado', 'Cosecha'];
  readonly zonas = ['San Lorenzo', 'Chira – Sullana', 'Medio Piura', 'Bajo Piura'];
  readonly catalogo = [
    'Composición y presentación visibles',
    'Dosis registrada por producto',
    'Stock y precio actualizados',
  ];

  metricas() {
    const valor = (n: number) => (n > 0 ? String(n) : '—');
    return [
      { valor: valor(this.variedadesCount()), etiqueta: 'Variedades' },
      { valor: valor(this.etapasCount()), etiqueta: 'Etapas' },
      { valor: valor(this.productosCount()), etiqueta: 'Insumos' },
      { valor: '4', etiqueta: 'Zonas' },
    ];
  }
}
