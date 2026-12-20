import {
  Component,
  DestroyRef,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, of, switchMap, tap } from 'rxjs';
import { EtapaFenologica, ProductoQuimico } from '../../core/models/api.models';
import { EtapaService } from '../../core/services/variedad.service';
import { ProductoService } from '../../core/services/producto.service';
import { ImagenService } from '../../core/services/imagen.service';
import { SolesPipe } from '../pipes/formato.pipes';
import { EmptyStateComponent } from '../ui/empty-state.component';
import { IconComponent } from '../ui/icon.component';
import { ImagenComponent } from '../ui/imagen.component';

/**
 * Bloque de soluciones por etapa fenológica.
 *
 * Las etapas y los productos provienen de los endpoints existentes. Si una
 * variedad aún no tiene etapas o insumos vinculados, se muestra un estado
 * vacío con la siguiente acción recomendada.
 */
@Component({
  selector: 'app-fenologia-section',
  standalone: true,
  imports: [RouterLink, SolesPipe, EmptyStateComponent, IconComponent, ImagenComponent],
  template: `
    <section id="etapas" class="relative overflow-hidden border-y border-ink-200/60 bg-sand-50">
      <div
        class="pointer-events-none absolute -right-32 top-10 h-80 w-80 rounded-full bg-brand-200/30 blur-3xl"
        aria-hidden="true"
      ></div>

      <div class="container-page relative py-16 sm:py-20">
        <div class="grid items-start gap-10 lg:grid-cols-[0.85fr_1.15fr] lg:gap-14">
          <!-- Presentación -->
          <div class="lg:sticky lg:top-32">
            <span class="eyebrow">
              <span class="h-1 w-1 rounded-full bg-brand-500"></span>
              Ciclo del cultivo
            </span>
            <h2 class="section-title mt-2.5">Soluciones integrales por etapa fenológica</h2>
            <p class="section-subtitle">
              Te acompañamos desde la preparación del suelo hasta la cosecha. Cada etapa del mango
              tiene necesidades distintas de agua, nutrición y protección; el catálogo se organiza
              para ayudarte a decidir con información técnica.
            </p>

            <div class="relative mt-7 overflow-hidden rounded-2xl border border-ink-200/80 bg-white">
              <app-imagen
                [src]="imagen()"
                [alt]="'Cultivo de mango ' + (variedadNombre() || 'en Piura')"
                contenedor="h-56 w-full sm:h-64"
                ajuste="object-cover"
              />
              <div
                class="pointer-events-none absolute inset-0 bg-gradient-to-t from-brand-975/80 via-transparent to-transparent"
                aria-hidden="true"
              ></div>
              <div class="absolute inset-x-0 bottom-0 p-5">
                <span
                  class="inline-flex items-center gap-1.5 rounded-full border border-white/20 bg-white/10 px-2.5 py-1 text-[10px] font-bold uppercase tracking-wider text-white backdrop-blur"
                >
                  <app-icon name="sprout" [tamano]="11" />
                  {{ variedadNombre() || 'Mango' }}
                </span>
                <p class="mt-2 text-[13px] font-semibold text-white">
                  Manejo por etapa, con respaldo técnico.
                </p>
              </div>
            </div>

            <div class="mt-6 flex flex-col gap-2 sm:flex-row">
              <a routerLink="/insumos" class="btn-primary">
                Ver insumos
                <app-icon name="arrow-right" [tamano]="15" />
              </a>
              <a routerLink="/variedades" class="btn-secondary">
                Explorar variedades
              </a>
            </div>

            <p class="mt-5 flex items-start gap-2 text-[11px] leading-relaxed text-ink-400">
              <app-icon name="info" [tamano]="13" class="mt-0.5 shrink-0 text-brand-600" />
              Las recomendaciones son una guía. Valida dosis, momentos de aplicación y productos
              con un ingeniero agrónomo antes de intervenir tu parcela.
            </p>
          </div>

          <!-- Etapas y recomendaciones -->
          <div class="min-w-0">
            @if (!variedadId()) {
              <div class="card p-6 sm:p-8" role="status" aria-live="polite">
                <div class="flex items-center gap-2 text-[12px] font-semibold text-ink-500">
                  <span class="h-2 w-2 animate-pulse rounded-full bg-brand-500"></span>
                  Cargando etapas de la variedad principal…
                </div>
                <div class="mt-6 space-y-3" aria-hidden="true">
                  @for (n of [1, 2, 3, 4]; track n) {
                    <div class="skeleton h-16 w-full"></div>
                  }
                </div>
              </div>
            } @else if (cargando()) {
              <div class="card p-6 sm:p-8" role="status" aria-live="polite">
                <div class="skeleton h-6 w-2/3"></div>
                <div class="mt-6 space-y-3" aria-hidden="true">
                  @for (n of [1, 2, 3, 4]; track n) {
                    <div class="skeleton h-16 w-full"></div>
                  }
                </div>
              </div>
            } @else if (etapas().length === 0) {
              <app-empty-state
                titulo="Aún no hay etapas registradas"
                mensaje="La variedad principal todavía no tiene su ciclo fenológico cargado. Puedes consultar el catálogo o solicitar asesoría técnica."
                icono="sprout"
              >
                <a routerLink="/asesoramiento" class="btn-primary">Solicitar asesoría</a>
                <a routerLink="/insumos" class="btn-secondary">Ver insumos</a>
              </app-empty-state>
            } @else {
              <div class="card overflow-hidden">
                <div class="border-b border-ink-100 px-5 py-5 sm:px-6">
                  <div class="flex flex-wrap items-center justify-between gap-2">
                    <div>
                      <p class="text-[10px] font-bold uppercase tracking-[0.14em] text-brand-700">
                        Etapas de {{ variedadNombre() || 'la variedad' }}
                      </p>
                      <p class="mt-1 text-[12px] text-ink-500">
                        Selecciona una etapa para ver el manejo y los insumos vinculados.
                      </p>
                    </div>
                    <span class="badge-neutral">{{ etapas().length }} etapas</span>
                  </div>
                </div>

                <div class="grid gap-0 lg:grid-cols-[0.9fr_1.1fr]">
                  <!-- Lista de etapas -->
                  <ol class="border-b border-ink-100 p-4 sm:p-5 lg:border-b-0 lg:border-r">
                    @for (etapa of etapas(); track etapa.id; let ultimo = $last) {
                      <li class="relative flex gap-3 pb-3 last:pb-0">
                        <div class="flex flex-col items-center">
                          <span
                            class="flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-[11px] font-bold ring-4 ring-white transition"
                            [class]="
                              seleccionadaId() === etapa.id
                                ? 'bg-brand-700 text-white'
                                : 'bg-brand-50 text-brand-700'
                            "
                            aria-hidden="true"
                          >
                            {{ etapa.orden ?? $index + 1 }}
                          </span>
                          @if (!ultimo) {
                            <span class="mt-1 w-px flex-1 bg-ink-200" aria-hidden="true"></span>
                          }
                        </div>

                        <button
                          type="button"
                          class="min-h-11 flex-1 rounded-xl border px-3 py-2.5 text-left transition"
                          [class]="
                            seleccionadaId() === etapa.id
                              ? 'border-brand-300 bg-brand-50/80'
                              : 'border-transparent hover:border-ink-200 hover:bg-ink-50'
                          "
                          [attr.aria-pressed]="seleccionadaId() === etapa.id"
                          (click)="seleccionar(etapa)"
                        >
                          <span class="block text-[12px] font-bold leading-snug text-ink-900">
                            {{ etapa.nombreEtapa }}
                          </span>
                          <span class="mt-0.5 flex flex-wrap items-center gap-2 text-[10px] text-ink-400">
                            <span>
                              {{
                                etapa.faseFisiologica === 'ESTRES_NECESARIO'
                                  ? 'Estrés necesario'
                                  : 'Energía / balance'
                              }}
                            </span>
                            @if (etapa.diasDuracion) {
                              <span class="inline-flex items-center gap-1">
                                <app-icon name="clock" [tamano]="10" />
                                {{ etapa.diasDuracion }} días
                              </span>
                            }
                          </span>
                        </button>
                      </li>
                    }
                  </ol>

                  <!-- Detalle de la etapa -->
                  <div class="min-w-0 p-5 sm:p-6">
                    @if (etapaSeleccionada(); as etapa) {
                      <div class="flex flex-wrap items-center gap-2">
                        <h3 class="font-display text-[18px] font-semibold text-ink-900">
                          {{ etapa.nombreEtapa }}
                        </h3>
                        <span
                          class="badge"
                          [class]="
                            etapa.faseFisiologica === 'ESTRES_NECESARIO' ? 'badge-warn' : 'badge-brand'
                          "
                        >
                          {{
                            etapa.faseFisiologica === 'ESTRES_NECESARIO'
                              ? 'Estrés necesario'
                              : 'Energía / balance'
                          }}
                        </span>
                      </div>

                      <app-imagen
                        class="mt-4 block overflow-hidden rounded-xl border border-ink-200/70"
                        [src]="img.resolver(etapa.imagenUrl)"
                        [alt]="'Etapa ' + etapa.nombreEtapa + ' del cultivo de mango'"
                        contenedor="h-40 w-full sm:h-44"
                        ajuste="object-cover"
                      />

                      @if (etapa.descripcion) {
                        <p class="mt-2 text-[12px] leading-relaxed text-ink-600">
                          {{ etapa.descripcion }}
                        </p>
                      }

                      <div class="mt-3 rounded-xl border border-brand-200/70 bg-brand-50/70 px-3 py-2.5">
                        <p
                          class="flex items-center gap-1.5 text-[10px] font-bold uppercase tracking-wider text-brand-800"
                        >
                          <app-icon name="clipboard" [tamano]="11" />
                          Recomendaciones generales
                        </p>
                        @if (etapa.recomendacionesGenerales) {
                          <p class="mt-1 text-[11px] leading-relaxed text-brand-950">
                            {{ etapa.recomendacionesGenerales }}
                          </p>
                        } @else {
                          <p class="mt-1 text-[11px] italic leading-relaxed text-ink-400">
                            Sin recomendaciones generales registradas para esta etapa.
                          </p>
                        }
                      </div>

                      <div class="mt-2.5 rounded-xl border border-amber-200/70 bg-amber-50/70 px-3 py-2.5">
                        <p
                          class="flex items-center gap-1.5 text-[10px] font-bold uppercase tracking-wider text-amber-800"
                        >
                          <app-icon name="alert" [tamano]="11" />
                          Errores comunes
                        </p>
                        @if (etapa.erroresComunes) {
                          <p class="mt-1 text-[11px] leading-relaxed text-amber-950">
                            {{ etapa.erroresComunes }}
                          </p>
                        } @else {
                          <p class="mt-1 text-[11px] italic leading-relaxed text-ink-400">
                            Sin errores comunes registrados para esta etapa.
                          </p>
                        }
                      </div>

                      @if (etapa.recomendacionesRiego) {
                        <div class="mt-3 rounded-xl border border-sky-200/70 bg-sky-50 px-3 py-2.5">
                          <p class="flex items-center gap-1.5 text-[10px] font-bold uppercase tracking-wider text-sky-800">
                            <app-icon name="droplet" [tamano]="11" />
                            Manejo del riego
                          </p>
                          <p class="mt-1 text-[11px] leading-relaxed text-sky-900">
                            {{ etapa.recomendacionesRiego }}
                          </p>
                        </div>
                      }

                      <div class="mt-4 flex items-center justify-between gap-2">
                        <p class="text-[10px] font-bold uppercase tracking-[0.12em] text-ink-400">
                          Insumos vinculados
                        </p>
                        <a
                          [routerLink]="['/insumos']"
                          [queryParams]="{ etapaId: etapa.id }"
                          class="inline-flex items-center gap-1 text-[10px] font-bold text-brand-700 transition hover:gap-1.5"
                        >
                          Ver todos
                          <app-icon name="arrow-right" [tamano]="10" />
                        </a>
                      </div>

                      @if (cargandoProductos()) {
                        <div class="mt-3 space-y-2" role="status" aria-live="polite">
                          @for (n of [1, 2, 3]; track n) {
                            <div class="skeleton h-14 w-full"></div>
                          }
                        </div>
                      } @else if (productos().length === 0) {
                        <div
                          class="mt-3 rounded-xl border border-dashed border-ink-200 bg-ink-50/50 px-4 py-5 text-center"
                        >
                          <p class="text-[11px] font-medium text-ink-500">
                            Aún no hay insumos asociados a esta etapa.
                          </p>
                          <a routerLink="/asesoramiento" class="btn-ghost btn-sm mt-2">
                            Consultar con un agrónomo
                          </a>
                        </div>
                      } @else {
                        <ul class="mt-3 space-y-2">
                          @for (producto of productos().slice(0, 3); track producto.id) {
                            <li>
                              <a
                                [routerLink]="['/insumos', producto.id]"
                                class="group flex items-center gap-3 rounded-xl border border-ink-200/70 p-2 transition hover:border-brand-300 hover:bg-brand-50/50"
                              >
                                <app-imagen
                                  [src]="img.resolver(producto.imagenUrl)"
                                  [alt]="producto.nombre"
                                  contenedor="h-11 w-11 shrink-0 rounded-lg"
                                />
                                <span class="min-w-0 flex-1">
                                  <span class="block truncate text-[12px] font-semibold text-ink-900">
                                    {{ producto.nombre }}
                                  </span>
                                  <span class="mt-0.5 block text-[10px] text-ink-400">
                                    {{ producto.dosisRecomendada ?? 'Dosis en ficha técnica' }}
                                  </span>
                                </span>
                                <span class="shrink-0 text-right">
                                  <span class="block text-[11px] font-semibold tabular-nums text-ink-800">
                                    {{ producto.precio | soles }}
                                  </span>
                                  <app-icon
                                    name="chevron-right"
                                    [tamano]="12"
                                    class="ml-auto mt-0.5 text-ink-300 transition group-hover:text-brand-600"
                                  />
                                </span>
                              </a>
                            </li>
                          }
                        </ul>
                      }
                    }
                  </div>
                </div>
              </div>
            }
          </div>
        </div>
      </div>
    </section>
  `,
})
export class FenologiaSectionComponent {
  private readonly etapaService = inject(EtapaService);
  private readonly productoService = inject(ProductoService);
  private readonly destroyRef = inject(DestroyRef);

  readonly img = inject(ImagenService);

  readonly variedadId = input<number | null>(null);
  readonly variedadNombre = input('');
  readonly imagen = input('assets/img/placeholder.svg');

  readonly etapas = signal<EtapaFenologica[]>([]);
  readonly seleccionadaId = signal<number | null>(null);
  readonly productos = signal<ProductoQuimico[]>([]);
  readonly cargando = signal(true);
  readonly cargandoProductos = signal(false);

  readonly etapaSeleccionada = computed(
    () => this.etapas().find((etapa) => etapa.id === this.seleccionadaId()) ?? null,
  );

  private peticionProductos = 0;

  constructor() {
    toObservable(this.variedadId)
      .pipe(
        tap(() => {
          this.cargando.set(true);
          this.etapas.set([]);
          this.productos.set([]);
          this.seleccionadaId.set(null);
        }),
        switchMap((variedadId) =>
          variedadId
            ? this.etapaService.listar(variedadId).pipe(catchError(() => of([])))
            : of([]),
        ),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((etapas) => {
        this.etapas.set(etapas);
        this.cargando.set(false);

        if (etapas.length > 0) {
          this.seleccionar(etapas[0]);
        }
      });
  }

  seleccionar(etapa: EtapaFenologica): void {
    this.seleccionadaId.set(etapa.id);
    const peticion = ++this.peticionProductos;
    this.cargandoProductos.set(true);

    this.productoService
      .porEtapa(etapa.id)
      .pipe(
        catchError(() => of([])),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((productos) => {
        if (peticion !== this.peticionProductos) {
          return;
        }
        this.productos.set(productos);
        this.cargandoProductos.set(false);
      });
  }
}
