import { Component, computed, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ZONAS_PRODUCTIVAS } from '../../core/config/catalogo.config';
import { CONTACTO, WHATSAPP_URL } from '../../core/config/site.config';
import { IconComponent } from '../ui/icon.component';

/**
 * Selector interactivo de zonas productivas de Piura.
 * La información es referencial y editable, no proviene de un mapa externo.
 */
@Component({
  selector: 'app-zona-selector',
  standalone: true,
  imports: [RouterLink, IconComponent],
  template: `
    <section id="zonas" class="relative overflow-hidden border-y border-ink-200/60 bg-white">
      <div
        class="pointer-events-none absolute inset-x-0 top-0 h-64 bg-gradient-to-b from-brand-50/70 to-transparent"
        aria-hidden="true"
      ></div>

      <div class="container-page relative py-16 sm:py-20">
        <div class="flex flex-wrap items-end justify-between gap-5">
          <div class="max-w-2xl">
            <span class="eyebrow">
              <span class="h-1 w-1 rounded-full bg-brand-500"></span>
              Territorio
            </span>
            <h2 class="section-title mt-2.5">Explora por zona productiva</h2>
            <p class="section-subtitle">
              Piura no es una sola realidad agrícola. Elige tu zona para revisar el manejo del
              mango, la temporada referencial y las necesidades técnicas que más consultan los
              productores.
            </p>
          </div>
          <span class="badge-neutral">
            <app-icon name="map-pin" [tamano]="11" />
            {{ zonas.length }} zonas de atención
          </span>
        </div>

        <div class="mt-9 grid gap-6 lg:grid-cols-[0.78fr_1.22fr]">
          <!-- Selector -->
          <div
            class="grid content-start gap-2.5 sm:grid-cols-2 lg:grid-cols-1"
            role="tablist"
            aria-label="Zonas productivas de Piura"
          >
            @for (zona of zonas; track zona.id) {
              <button
                type="button"
                [id]="'tab-' + zona.id"
                role="tab"
                class="flex min-h-11 items-center gap-3 rounded-xl border px-4 py-3 text-left transition"
                [class]="
                  zonaActual().id === zona.id
                    ? 'border-brand-300 bg-brand-50/80 shadow-[var(--shadow-soft)]'
                    : 'border-ink-200 bg-white hover:border-brand-200 hover:bg-brand-50/40'
                "
                [attr.aria-selected]="zonaActual().id === zona.id"
                [attr.aria-controls]="'panel-' + zona.id"
                (click)="seleccionada.set(zona.id)"
              >
                <span
                  class="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg transition"
                  [class]="
                    zonaActual().id === zona.id
                      ? 'bg-brand-700 text-white'
                      : 'bg-ink-100 text-ink-500'
                  "
                  aria-hidden="true"
                >
                  <app-icon name="map-pin" [tamano]="16" />
                </span>
                <span class="min-w-0 flex-1">
                  <span class="block text-[13px] font-bold text-ink-900">{{ zona.nombre }}</span>
                  <span class="mt-0.5 block truncate text-[10px] text-ink-400">
                    {{ zona.cultivos.slice(0, 2).join(' · ') }}
                  </span>
                </span>
                <app-icon
                  name="chevron-right"
                  [tamano]="14"
                  class="shrink-0"
                  [class]="zonaActual().id === zona.id ? 'text-brand-700' : 'text-ink-300'"
                />
              </button>
            }

            <div class="rounded-xl border border-dashed border-ink-200 bg-sand-50/70 p-4 sm:col-span-2 lg:col-span-1">
              <p class="flex items-center gap-1.5 text-[10px] font-bold uppercase tracking-wider text-ink-500">
                <app-icon name="info" [tamano]="11" class="text-brand-600" />
                Cobertura referencial
              </p>
              <p class="mt-1 text-[11px] leading-relaxed text-ink-400">
                ¿Tu parcela está fuera de estas zonas? Escríbenos y coordinamos una visita técnica.
              </p>
              <a
                [href]="whatsapp"
                target="_blank"
                rel="noopener noreferrer"
                class="mt-2 inline-flex items-center gap-1 text-[11px] font-bold text-brand-700 transition hover:gap-1.5"
              >
                Consultar cobertura
                <app-icon name="arrow-up-right" [tamano]="11" />
              </a>
            </div>
          </div>

          <!-- Panel de la zona -->
          <div
            [id]="'panel-' + zonaActual().id"
            role="tabpanel"
            [attr.aria-labelledby]="'tab-' + zonaActual().id"
            class="card overflow-hidden"
          >
            <div class="relative overflow-hidden bg-brand-950 px-6 py-6 text-white sm:px-8">
              <div class="absolute inset-0 opacity-35 surface-grid" aria-hidden="true"></div>
              <div
                class="absolute -right-14 -top-16 h-48 w-48 rounded-full bg-brand-500/25 blur-3xl"
                aria-hidden="true"
              ></div>
              <div class="relative z-10">
                <p class="text-[10px] font-bold uppercase tracking-[0.16em] text-brand-300">
                  Zona productiva
                </p>
                <h3 class="mt-1 font-display text-[26px] font-semibold text-white sm:text-[30px]">
                  {{ zonaActual().nombre }}
                </h3>
                <p class="mt-2 max-w-xl text-[13px] leading-relaxed text-brand-100/75">
                  {{ zonaActual().resumen }}
                </p>
                <div class="mt-4 flex flex-wrap gap-1.5">
                  @for (cultivo of zonaActual().cultivos; track cultivo) {
                    <span
                      class="inline-flex items-center gap-1 rounded-full border border-white/15 bg-white/10 px-2.5 py-1 text-[10px] font-semibold text-white"
                    >
                      <app-icon name="leaf" [tamano]="10" class="text-brand-300" />
                      {{ cultivo }}
                    </span>
                  }
                </div>
              </div>
            </div>

            <div class="grid gap-0 sm:grid-cols-2">
              <div class="border-b border-ink-100 p-5 sm:border-b-0 sm:border-r sm:p-6">
                <p class="flex items-center gap-1.5 text-[10px] font-bold uppercase tracking-[0.12em] text-ink-400">
                  <app-icon name="calendar" [tamano]="12" class="text-brand-600" />
                  Temporada referencial
                </p>
                <p class="mt-2 text-[12px] leading-relaxed text-ink-600">
                  {{ zonaActual().temporada }}
                </p>
              </div>

              <div class="p-5 sm:p-6">
                <p class="flex items-center gap-1.5 text-[10px] font-bold uppercase tracking-[0.12em] text-ink-400">
                  <app-icon name="clipboard" [tamano]="12" class="text-brand-600" />
                  Necesidades frecuentes
                </p>
                <ul class="mt-2.5 space-y-2">
                  @for (necesidad of zonaActual().necesidades; track necesidad) {
                    <li class="flex items-start gap-2 text-[12px] leading-snug text-ink-600">
                      <app-icon name="check" [tamano]="12" class="mt-0.5 shrink-0 text-brand-600" />
                      {{ necesidad }}
                    </li>
                  }
                </ul>
              </div>
            </div>

            <div class="flex flex-col gap-3 border-t border-ink-100 bg-ink-50/50 px-5 py-4 sm:flex-row sm:items-center sm:justify-between sm:px-6">
              <p class="text-[10px] leading-relaxed text-ink-400">
                {{ zonaActual().nota }}
              </p>
              <div class="flex shrink-0 flex-col gap-2 xs:flex-row">
                <a
                  [routerLink]="'/asesoramiento'"
                  [queryParams]="{ zona: zonaActual().id }"
                  class="btn-primary btn-sm"
                >
                  Pedir asesoría
                </a>
                <a
                  [href]="whatsapp"
                  target="_blank"
                  rel="noopener noreferrer"
                  class="btn-secondary btn-sm"
                >
                  WhatsApp
                  <app-icon name="arrow-up-right" [tamano]="12" />
                </a>
              </div>
            </div>
          </div>
        </div>

        <p class="mt-5 text-[10px] leading-relaxed text-ink-400">
          Zonas y necesidades mostradas con fines informativos. La recomendación final depende de la
          evaluación de suelo, agua y estado fenológico de cada parcela. Contacto:
          {{ contacto.telefono }}.
        </p>
      </div>
    </section>
  `,
})
export class ZonaSelectorComponent {
  readonly zonas = ZONAS_PRODUCTIVAS;
  readonly contacto = CONTACTO;
  readonly whatsapp = WHATSAPP_URL;

  readonly seleccionada = signal(this.zonas[0]!.id);
  readonly zonaActual = computed(
    () => this.zonas.find((zona) => zona.id === this.seleccionada()) ?? this.zonas[0]!,
  );
}
