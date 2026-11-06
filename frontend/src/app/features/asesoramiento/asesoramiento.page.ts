import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { EtapaService, VariedadService } from '../../core/services/variedad.service';
import { CatalogoService } from '../../core/services/producto.service';
import { EtapaFenologica, PlagaEnfermedad, VariedadMango } from '../../core/models/api.models';
import { EmptyStateComponent } from '../../shared/ui/empty-state.component';
import { SpinnerComponent } from '../../shared/ui/spinner.component';
import { IconComponent } from '../../shared/ui/icon.component';
import { PageHeadComponent } from '../../shared/ui/page-head.component';
import { RouterLink } from '@angular/router';

/**
 * Asesoramiento técnico: ciclo fenológico por variedad, plagas asociadas
 * y enlace directo a los insumos recomendados.
 */
@Component({
  selector: 'app-asesoramiento-page',
  standalone: true,
  imports: [
    FormsModule,
    RouterLink,
    SpinnerComponent,
    EmptyStateComponent,
    IconComponent,
    PageHeadComponent,
  ],
  template: `
    <app-page-head
      etiqueta="Plan de manejo"
      titulo="Asesoramiento agronómico"
      descripcion="Selecciona una variedad para ver su ciclo fenológico, el manejo del riego por etapa y las plagas de mayor riesgo."
    >
      <div acciones>
        <a routerLink="/chat" class="btn-primary">
          <app-icon name="sparkles" [tamano]="16" />
          Consultar al asesor IA
        </a>
      </div>
    </app-page-head>

    <div class="container-page py-8 sm:py-10">
      <!-- Selector de variedad -->
      <div class="card p-5 sm:p-6">
        <div class="flex flex-col gap-4 sm:flex-row sm:items-end">
          <div class="flex-1">
            <label for="variedad" class="label">
              <app-icon name="mango" [tamano]="14" class="text-brand-600" />
              Variedad de mango
            </label>
            <select
              id="variedad"
              class="field max-w-md"
              [ngModel]="variedadSeleccionada()"
              (ngModelChange)="seleccionarVariedad($event)"
            >
              <option [ngValue]="null">Selecciona una variedad</option>
              @for (variedad of variedades(); track variedad.id) {
                <option [ngValue]="variedad.id">{{ variedad.nombre }}</option>
              }
            </select>
          </div>

          @if (variedadSeleccionada() !== null && etapas().length > 0) {
            <div class="flex gap-4 sm:gap-6">
              <div class="rounded-xl bg-brand-50 px-4 py-2.5 ring-1 ring-inset ring-brand-600/10">
                <p class="text-[10px] font-bold uppercase tracking-wider text-brand-700">Etapas</p>
                <p class="mt-0.5 font-display text-lg font-semibold tabular-nums text-brand-900">
                  {{ etapas().length }}
                </p>
              </div>
              <div class="rounded-xl bg-ink-50 px-4 py-2.5 ring-1 ring-inset ring-ink-900/5">
                <p class="text-[10px] font-bold uppercase tracking-wider text-ink-500">Duración</p>
                <p class="mt-0.5 font-display text-lg font-semibold tabular-nums text-ink-900">
                  {{ diasTotales() }}<span class="ml-0.5 text-[11px] font-medium text-ink-400">d</span>
                </p>
              </div>
            </div>
          }
        </div>
      </div>

      @if (cargando()) {
        <app-spinner etiqueta="Cargando asesoramiento..." [bloque]="true" />
      } @else if (variedadSeleccionada() === null) {
        <div class="mt-6">
          <app-empty-state
            titulo="Selecciona una variedad"
            mensaje="Elige una variedad registrada para ver su plan de manejo agronómico completo."
            icono="sprout"
          />
        </div>
      } @else {
        <div class="mt-7 grid items-start gap-7 lg:grid-cols-[1fr_340px]">
          <!-- Ciclo -->
          <div class="min-w-0">
            <div class="card p-6 sm:p-8">
              <div class="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <h2 class="font-display text-[19px] font-semibold tracking-tight text-ink-900">
                    Ciclo de {{ nombreVariedad() }}
                  </h2>
                  <p class="mt-1 text-[13px] text-ink-500">
                    {{ etapas().length }} etapas · {{ diasTotales() }} días estimados
                  </p>
                </div>
        <a routerLink="/insumos" class="btn-secondary btn-sm">
          Ver catálogo
        </a>
              </div>

              @if (etapas().length === 0) {
                <p class="mt-6 rounded-xl border border-dashed border-ink-200 bg-ink-50/60 px-4 py-6 text-center text-[13px] text-ink-400">
                  Esta variedad aún no tiene etapas registradas.
                </p>
              } @else {
                <div class="relative mt-7">
                  <span
                    class="absolute bottom-4 left-[15px] top-4 w-px bg-gradient-to-b from-brand-300 via-brand-200 to-transparent"
                    aria-hidden="true"
                  ></span>

                  <div class="space-y-4">
                    @for (etapa of etapas(); track etapa.id) {
                      <article class="relative pl-11">
                        <span
                          class="absolute left-0 top-4 flex h-8 w-8 items-center justify-center rounded-full border-2 border-white bg-brand-700 text-[11px] font-bold text-white shadow-[0_0_0_4px_rgba(209,250,229,0.6)]"
                        >
                          {{ etapa.orden ?? '·' }}
                        </span>

                        <div
                          class="rounded-xl border border-ink-200/80 bg-white p-4 transition duration-200 hover:border-brand-300 hover:shadow-[var(--shadow-soft)]"
                        >
                          <div class="flex flex-wrap items-center justify-between gap-2">
                            <h3 class="text-[13px] font-bold text-ink-900">{{ etapa.nombreEtapa }}</h3>
                            <div class="flex items-center gap-2">
                              <span
                                class="badge"
                                [class]="
                                  etapa.faseFisiologica === 'ESTRES_NECESARIO'
                                    ? 'badge-warn'
                                    : 'badge-brand'
                                "
                              >
                                {{
                                  etapa.faseFisiologica === 'ESTRES_NECESARIO'
                                    ? 'Estrés necesario'
                                    : 'Energía / balance'
                                }}
                              </span>
                              @if (etapa.diasDuracion) {
                                <span class="inline-flex items-center gap-1 text-[11px] font-medium text-ink-400">
                                  <app-icon name="clock" [tamano]="11" />
                                  {{ etapa.diasDuracion }}d
                                </span>
                              }
                            </div>
                          </div>

                          @if (etapa.descripcion) {
                            <p class="mt-2 text-[12px] leading-relaxed text-ink-600">
                              {{ etapa.descripcion }}
                            </p>
                          }

                          @if (etapa.recomendacionesRiego) {
                            <p
                              class="mt-2.5 flex items-start gap-2 rounded-lg border border-sky-200/60 bg-sky-50 px-3 py-2 text-[11px] leading-relaxed text-sky-900"
                            >
                              <app-icon name="droplet" [tamano]="12" class="mt-0.5 shrink-0 text-sky-600" />
                              <span>{{ etapa.recomendacionesRiego }}</span>
                            </p>
                          }

                          <a
                            [routerLink]="['/insumos']"
                            [queryParams]="{ etapaId: etapa.id }"
                            class="mt-2.5 inline-flex items-center gap-1 text-[11px] font-semibold text-brand-700 transition hover:gap-1.5 hover:text-brand-800"
                          >
                            Ver insumos para esta etapa
                            <app-icon name="arrow-right" [tamano]="12" />
                          </a>
                        </div>
                      </article>
                    }
                  </div>
                </div>
              }
            </div>
          </div>

          <!-- Riesgos -->
          <aside class="space-y-5 lg:sticky lg:top-[84px]">
            <div class="card p-6">
              <div class="flex items-center justify-between">
                <h2 class="text-[11px] font-bold uppercase tracking-[0.14em] text-ink-900">
                  Riesgos fitosanitarios
                </h2>
                <span class="badge-neutral">{{ plagas().length }}</span>
              </div>
              <p class="mt-1 text-[11px] text-ink-400">
                Plagas y enfermedades registradas en la base de conocimiento.
              </p>

              @if (plagas().length === 0) {
                <p class="mt-4 rounded-lg bg-ink-50 px-3 py-4 text-center text-[11px] text-ink-400">
                  No hay registros fitosanitarios disponibles.
                </p>
              } @else {
                <ul class="mt-4 space-y-2.5">
                  @for (plaga of plagas(); track plaga.id) {
                    <li
                      class="rounded-xl border border-ink-200/70 p-3 transition duration-200 hover:border-ink-300 hover:bg-ink-50/40"
                    >
                      <div class="flex items-start justify-between gap-2">
                        <p class="text-[12px] font-bold leading-snug text-ink-900">{{ plaga.nombre }}</p>
                        @if (plaga.nivelRiesgo) {
                          <span
                            class="badge shrink-0"
                            [class]="
                              plaga.nivelRiesgo === 'ALTO'
                                ? 'badge-danger'
                                : plaga.nivelRiesgo === 'MEDIO'
                                  ? 'badge-warn'
                                  : 'badge-brand'
                            "
                          >
                            {{ plaga.nivelRiesgo }}
                          </span>
                        }
                      </div>
                      <p class="mt-0.5 text-[10px] font-medium uppercase tracking-wider text-ink-400">
                        {{ plaga.tipo }}
                      </p>
                      @if (plaga.sintomasDescripcion) {
                        <p class="mt-1.5 line-clamp-2 text-[11px] leading-relaxed text-ink-500">
                          {{ plaga.sintomasDescripcion }}
                        </p>
                      }
                      <a
                        [routerLink]="['/insumos']"
                        [queryParams]="{ plagaId: plaga.id }"
                        class="mt-2 inline-flex items-center gap-1 text-[10px] font-bold text-brand-700 transition hover:gap-1.5"
                      >
                        Insumos recomendados
                        <app-icon name="arrow-right" [tamano]="10" />
                      </a>
                    </li>
                  }
                </ul>
              }
            </div>

            <div class="relative overflow-hidden rounded-2xl bg-brand-900 p-6 text-white">
              <div class="absolute inset-0 opacity-40 surface-grid" aria-hidden="true"></div>
              <div class="relative z-10">
                <span
                  class="flex h-10 w-10 items-center justify-center rounded-xl bg-white/10 text-brand-300 ring-1 ring-inset ring-white/15"
                >
                  <app-icon name="sparkles" [tamano]="19" />
                </span>
                <p class="mt-3 text-[13px] font-semibold">¿Dudas sobre tu cultivo?</p>
                <p class="mt-1 text-[11px] leading-relaxed text-brand-100/70">
                  El asesor IA responde con la base técnica de AgroCorp y cita la fuente de cada
                  respuesta.
                </p>
                <a routerLink="/chat" class="btn-light btn-sm mt-4 w-full">
                  Abrir asesor IA
                  <app-icon name="arrow-right" [tamano]="14" />
                </a>
              </div>
            </div>
          </aside>
        </div>
      }
    </div>
  `,
})
export class AsesoramientoPage implements OnInit {
  private readonly variedadService = inject(VariedadService);
  private readonly etapaService = inject(EtapaService);
  private readonly catalogoService = inject(CatalogoService);

  readonly variedades = signal<VariedadMango[]>([]);
  readonly etapas = signal<EtapaFenologica[]>([]);
  readonly plagas = signal<PlagaEnfermedad[]>([]);
  readonly variedadSeleccionada = signal<number | null>(null);
  readonly cargando = signal(true);

  readonly nombreVariedad = computed(
    () => this.variedades().find((v) => v.id === this.variedadSeleccionada())?.nombre ?? '',
  );

  readonly diasTotales = computed(() =>
    this.etapas().reduce((total, etapa) => total + (etapa.diasDuracion ?? 0), 0),
  );

  ngOnInit(): void {
    this.variedadService.listar().subscribe({
      next: (data) => {
        this.variedades.set(data);
        this.cargando.set(false);

        if (data.length > 0) {
          this.seleccionarVariedad(data[0].id);
        }
      },
      error: () => this.cargando.set(false),
    });

    this.catalogoService.listarPlagas().subscribe((data) => this.plagas.set(data));
  }

  seleccionarVariedad(variedadId: number | null): void {
    this.variedadSeleccionada.set(variedadId);
    if (!variedadId) {
      this.etapas.set([]);
      return;
    }
    this.etapaService.listar(variedadId).subscribe((data) => this.etapas.set(data));
  }
}
