import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { VariedadService, EtapaService } from '../../core/services/variedad.service';
import { ProductoService } from '../../core/services/producto.service';
import { ImagenService } from '../../core/services/imagen.service';
import { EtapaFenologica, ProductoQuimico, VariedadMango } from '../../core/models/api.models';
import { RatingBarComponent } from '../../shared/ui/rating-bar.component';
import { EmptyStateComponent } from '../../shared/ui/empty-state.component';
import { ImagenComponent } from '../../shared/ui/imagen.component';
import { IconComponent } from '../../shared/ui/icon.component';
import { PageHeadComponent } from '../../shared/ui/page-head.component';
import { SolesPipe } from '../../shared/pipes/formato.pipes';

/**
 * Grid de variedades con imagen de portada y perfil sensorial.
 */
@Component({
  selector: 'app-variedades-page',
  standalone: true,
  imports: [
    RouterLink,
    EmptyStateComponent,
    ImagenComponent,
    RatingBarComponent,
    IconComponent,
    PageHeadComponent,
  ],
  template: `
    <app-page-head
      etiqueta="Catálogo botánico"
      titulo="Variedades de mango"
      descripcion="Fichas técnicas de las variedades cultivadas: origen, ventana de cosecha, perfil sensorial y ciclo fenológico completo."
    >
      <div acciones>
        <a routerLink="/asesoramiento" class="btn-secondary">
          <app-icon name="sprout" [tamano]="16" />
          Ver ciclos
        </a>
      </div>
    </app-page-head>

    <section class="container-page py-10 sm:py-14">
      @if (cargando()) {
        <div class="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          @for (n of [1, 2, 3, 4, 5, 6]; track n) {
            <div class="card overflow-hidden">
              <div class="skeleton h-52 w-full"></div>
              <div class="space-y-3 p-6">
                <div class="skeleton h-5 w-2/3"></div>
                <div class="skeleton h-3 w-1/3"></div>
                <div class="skeleton h-3 w-full"></div>
                <div class="skeleton h-3 w-5/6"></div>
              </div>
            </div>
          }
        </div>
      } @else if (variedades().length === 0) {
        <app-empty-state
          titulo="Aún no hay variedades"
          mensaje="El catálogo está vacío. Un administrador puede registrar la primera."
          icono="mango"
        />
      } @else {
        <div class="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          @for (variedad of variedades(); track variedad.id; let i = $index) {
            <a
              [routerLink]="['/variedades', variedad.id]"
              class="card card-hover group flex flex-col overflow-hidden animate-fade-up"
              [class.delay-1]="i % 3 === 1"
              [class.delay-2]="i % 3 === 2"
            >
              <div class="relative">
                <app-imagen
                  [src]="img.resolver(variedad.imagenPerfil)"
                  [alt]="variedad.nombre"
                  contenedor="h-52 w-full"
                />
                <span
                  class="absolute left-3 top-3 inline-flex items-center gap-1 rounded-full bg-white/90 px-2.5 py-1 text-[10px] font-bold uppercase tracking-wider text-brand-800 shadow-sm backdrop-blur"
                >
                  <app-icon name="sprout" [tamano]="11" />
                  {{ variedad.totalEtapas }} etapas
                </span>
                @if (variedad.temporada) {
                  <span
                    class="absolute right-3 top-3 inline-flex items-center gap-1 rounded-full bg-ink-900/75 px-2.5 py-1 text-[10px] font-semibold text-white backdrop-blur"
                  >
                    <app-icon name="calendar" [tamano]="11" />
                    {{ variedad.temporada }}
                  </span>
                }
              </div>

              <div class="flex flex-1 flex-col p-6">
                <h2 class="font-display text-[20px] font-semibold leading-tight text-ink-900">
                  {{ variedad.nombre }}
                </h2>
                <p
                  class="mt-1 flex items-center gap-1 text-[11px] font-semibold uppercase tracking-wider text-brand-700"
                >
                  <app-icon name="map-pin" [tamano]="11" />
                  {{ variedad.origen ?? 'Origen no registrado' }}
                </p>

                <p class="mt-3 line-clamp-3 flex-1 text-[13px] leading-relaxed text-ink-500">
                  {{ variedad.descripcion ?? 'Sin descripción registrada.' }}
                </p>

                <div class="mt-5 space-y-2 border-t border-ink-100 pt-4">
                  <app-rating-bar etiqueta="Dulzor" [valor]="variedad.dulzor" />
                  <app-rating-bar etiqueta="Acidez" [valor]="variedad.acidez" color="amber" />
                  <app-rating-bar etiqueta="Fibra" [valor]="variedad.fibra" />
                  <app-rating-bar etiqueta="Aroma" [valor]="variedad.aroma" color="amber" />
                </div>

                <span
                  class="mt-5 flex h-10 w-full items-center justify-center gap-2 rounded-xl border border-ink-200 text-[12px] font-semibold text-ink-600 transition duration-300 group-hover:border-brand-600 group-hover:bg-brand-700 group-hover:text-white"
                >
                  Ver ficha completa
                  <app-icon name="arrow-right" [tamano]="14" />
                </span>
              </div>
            </a>
          }
        </div>
      }
    </section>
  `,
})
export class VariedadesPage implements OnInit {
  private readonly variedadService = inject(VariedadService);
  readonly img = inject(ImagenService);

  readonly variedades = signal<VariedadMango[]>([]);
  readonly cargando = signal(true);

  ngOnInit(): void {
    this.variedadService.listar().subscribe({
      next: (data) => {
        this.variedades.set(data);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }
}

/**
 * Ficha de variedad: ciclo fenológico, perfil sensorial y
 * los insumos recomendados para cada etapa.
 */
@Component({
  selector: 'app-variedad-detalle-page',
  standalone: true,
  imports: [
    RouterLink,
    EmptyStateComponent,
    RatingBarComponent,
    ImagenComponent,
    IconComponent,
    SolesPipe,
  ],
  template: `
    <div class="container-page py-8 sm:py-10">
      <a
        routerLink="/variedades"
        class="mb-6 inline-flex items-center gap-1.5 text-[12px] font-semibold text-ink-500 transition hover:text-brand-700"
      >
        <app-icon name="arrow-left" [tamano]="14" />
        Volver a variedades
      </a>

      @if (cargando()) {
        <div class="grid gap-8 lg:grid-cols-3">
          <div class="space-y-6 lg:col-span-2">
            <div class="card overflow-hidden">
              <div class="skeleton h-72 w-full sm:h-96"></div>
              <div class="space-y-3 p-8">
                <div class="skeleton h-4 w-24"></div>
                <div class="skeleton h-8 w-2/3"></div>
                <div class="skeleton h-3 w-full"></div>
              </div>
            </div>
          </div>
          <div class="card h-fit p-6">
            <div class="space-y-4">
              <div class="skeleton h-4 w-32"></div>
              <div class="skeleton h-3 w-full"></div>
              <div class="skeleton h-3 w-5/6"></div>
              <div class="skeleton h-3 w-4/5"></div>
            </div>
          </div>
        </div>
      } @else if (!variedad()) {
        <app-empty-state
          titulo="Variedad no encontrada"
          mensaje="La variedad que buscas no existe o fue eliminada."
          icono="mango"
        >
          <a routerLink="/variedades" class="btn-primary mt-2">Ver catálogo</a>
        </app-empty-state>
      } @else {
        <div class="grid gap-8 lg:grid-cols-[1fr_340px]">
          <div class="min-w-0 space-y-6">
            <!-- Portada -->
            <article class="card overflow-hidden">
              <div class="relative">
                <app-imagen
                  [src]="img.resolver(variedad()!.imagenPerfil)"
                  [alt]="variedad()!.nombre"
                  contenedor="h-64 w-full sm:h-[360px]"
                  ajuste="object-cover"
                />
                <div
                  class="pointer-events-none absolute inset-0 bg-gradient-to-t from-ink-950/70 via-transparent to-transparent"
                ></div>
                <div class="absolute inset-x-0 bottom-0 p-6 sm:p-8">
                  <div class="flex flex-wrap items-center gap-2">
                    <span
                      class="inline-flex items-center gap-1 rounded-full border border-white/20 bg-white/10 px-2.5 py-1 text-[10px] font-bold uppercase tracking-wider text-white backdrop-blur"
                    >
                      <app-icon name="map-pin" [tamano]="11" />
                      {{ variedad()!.origen ?? 'Origen no registrado' }}
                    </span>
                    @if (variedad()!.temporada) {
                      <span
                        class="inline-flex items-center gap-1 rounded-full border border-white/20 bg-white/10 px-2.5 py-1 text-[10px] font-bold uppercase tracking-wider text-white backdrop-blur"
                      >
                        <app-icon name="calendar" [tamano]="11" />
                        {{ variedad()!.temporada }}
                      </span>
                    }
                    <span
                      class="inline-flex items-center gap-1 rounded-full border border-white/20 bg-white/10 px-2.5 py-1 text-[10px] font-bold uppercase tracking-wider text-white backdrop-blur"
                    >
                      <app-icon name="sprout" [tamano]="11" />
                      {{ variedad()!.totalEtapas }} etapas
                    </span>
                  </div>
                  <h1
                    class="mt-3 font-display text-[32px] font-semibold leading-tight tracking-tight text-white sm:text-[42px]"
                  >
                    {{ variedad()!.nombre }}
                  </h1>
                </div>
              </div>

              <div class="p-6 sm:p-8">
                <p class="text-[14px] leading-relaxed text-ink-600">
                  {{ variedad()!.descripcion ?? 'Sin descripción registrada.' }}
                </p>

                <div class="mt-6 rounded-xl border border-brand-200/60 bg-brand-50/50 p-4">
                  <p class="flex items-center gap-1.5 text-[10px] font-bold uppercase tracking-[0.14em] text-brand-800">
                    <app-icon name="sun" [tamano]="12" />
                    Características climáticas
                  </p>
                  <p class="mt-1.5 text-[13px] leading-relaxed text-ink-600">
                    {{ variedad()!.caracteristicasClimaticas ?? 'No registradas.' }}
                  </p>
                </div>
              </div>
            </article>

            <!-- Ciclo fenológico -->
            <article class="card p-6 sm:p-8">
              <div class="flex flex-wrap items-center justify-between gap-3">
                <div>
                  <h2 class="font-display text-[19px] font-semibold tracking-tight text-ink-900">
                    Ciclo fenológico
                  </h2>
                  <p class="mt-1 text-[13px] text-ink-500">
                    Etapas ordenadas con fase fisiológica, duración y manejo del riego.
                  </p>
                </div>
                <span class="badge-neutral">{{ etapas().length }} etapas</span>
              </div>

              @if (etapas().length === 0) {
                <p class="mt-6 rounded-xl border border-dashed border-ink-200 bg-ink-50/60 px-4 py-6 text-center text-[13px] text-ink-400">
                  No hay etapas registradas para esta variedad.
                </p>
              } @else {
                <ol class="mt-7 space-y-0">
                  @for (etapa of etapas(); track etapa.id; let ultimo = $last) {
                    <li class="relative flex gap-4 pb-7 last:pb-0">
                      <!-- Línea y nodo -->
                      <div class="flex flex-col items-center">
                        <span
                          class="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-brand-700 text-[11px] font-bold text-white ring-4 ring-brand-50"
                        >
                          {{ etapa.orden ?? '·' }}
                        </span>
                        @if (!ultimo) {
                          <span class="mt-1 w-px flex-1 bg-gradient-to-b from-brand-300 to-brand-100"></span>
                        }
                      </div>

                      <div class="min-w-0 flex-1 pb-1">
                        <div class="flex flex-wrap items-center gap-2">
                          <h3 class="text-[14px] font-bold text-ink-900">{{ etapa.nombreEtapa }}</h3>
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
                          @if (etapa.diasDuracion) {
                            <span class="inline-flex items-center gap-1 text-[11px] font-medium text-ink-400">
                              <app-icon name="clock" [tamano]="11" />
                              {{ etapa.diasDuracion }} días
                            </span>
                          }
                        </div>

                        @if (etapa.descripcion) {
                          <p class="mt-1.5 text-[13px] leading-relaxed text-ink-600">
                            {{ etapa.descripcion }}
                          </p>
                        }

                        @if (etapa.recomendacionesRiego) {
                          <p
                            class="mt-2.5 flex items-start gap-2 rounded-lg border border-sky-200/60 bg-sky-50 px-3 py-2 text-[12px] leading-relaxed text-sky-900"
                          >
                            <app-icon name="droplet" [tamano]="13" class="mt-0.5 shrink-0 text-sky-600" />
                            <span><span class="font-semibold">Riego:</span> {{ etapa.recomendacionesRiego }}</span>
                          </p>
                        }

                        <a
                          routerLink="/insumos"
                          [queryParams]="{ etapaId: etapa.id }"
                          class="mt-2.5 inline-flex items-center gap-1 text-[11px] font-semibold text-brand-700 transition hover:gap-1.5 hover:text-brand-800"
                        >
                          Ver insumos para esta etapa
                          <app-icon name="arrow-right" [tamano]="12" />
                        </a>
                      </div>
                    </li>
                  }
                </ol>
              }
            </article>
          </div>

          <!-- Panel lateral -->
          <aside class="space-y-5 lg:sticky lg:top-[84px] lg:h-fit">
            <!-- Perfil sensorial -->
            <div class="card p-6">
              <div class="flex items-center justify-between">
                <h2 class="text-[11px] font-bold uppercase tracking-[0.14em] text-ink-900">
                  Perfil sensorial
                </h2>
                <app-icon name="sparkles" [tamano]="15" class="text-brand-500" />
              </div>
              <div class="mt-5 space-y-3">
                <app-rating-bar etiqueta="Dulzor" [valor]="variedad()!.dulzor" />
                <app-rating-bar etiqueta="Acidez" [valor]="variedad()!.acidez" color="amber" />
                <app-rating-bar etiqueta="Fibra" [valor]="variedad()!.fibra" />
                <app-rating-bar etiqueta="Aroma" [valor]="variedad()!.aroma" color="amber" />
              </div>
              <p class="mt-5 border-t border-ink-100 pt-4 text-[11px] leading-relaxed text-ink-400">
                Escala de 1 a 5 registrada por el equipo agronómico.
              </p>
            </div>

            <!-- Insumos -->
            <div class="card p-6">
              <h2 class="text-[11px] font-bold uppercase tracking-[0.14em] text-ink-900">
                Insumos recomendados
              </h2>
              <p class="mt-1 text-[11px] text-ink-400">
                Productos vinculados a las etapas de esta variedad.
              </p>

              @if (productos().length === 0) {
                <p class="mt-4 rounded-lg bg-ink-50 px-3 py-4 text-center text-[11px] text-ink-400">
                  Aún no hay insumos asociados a sus etapas.
                </p>
              } @else {
                <ul class="mt-4 space-y-2">
                  @for (producto of productos().slice(0, 5); track producto.id) {
                    <li>
                      <a
                        [routerLink]="['/insumos', producto.id]"
                        class="group flex items-center gap-3 rounded-xl border border-ink-200/70 p-2 transition duration-200 hover:border-brand-300 hover:bg-brand-50/60"
                      >
                        <app-imagen
                          [src]="img.resolver(producto.imagenUrl)"
                          [alt]="producto.nombre"
                          contenedor="h-10 w-10 shrink-0 rounded-lg"
                        />
                        <span class="min-w-0 flex-1">
                          <span class="block truncate text-[12px] font-semibold text-ink-900">
                            {{ producto.nombre }}
                          </span>
                          <span class="block text-[11px] tabular-nums text-ink-500">
                            {{ producto.precio | soles }}
                          </span>
                        </span>
                        <app-icon
                          name="chevron-right"
                          [tamano]="14"
                          class="shrink-0 text-ink-300 transition group-hover:text-brand-600"
                        />
                      </a>
                    </li>
                  }
                </ul>
                @if (productos().length > 5) {
                  <p class="mt-2 text-center text-[10px] text-ink-400">
                    +{{ productos().length - 5 }} insumos más en el catálogo
                  </p>
                }
              }

              <a routerLink="/insumos" class="btn-secondary btn-sm mt-4 w-full">
                Ver todo el catálogo
              </a>
            </div>
          </aside>
        </div>
      }
    </div>
  `,
})
export class VariedadDetallePage implements OnInit {
  private readonly variedadService = inject(VariedadService);
  private readonly etapaService = inject(EtapaService);
  private readonly productoService = inject(ProductoService);
  private readonly route = inject(ActivatedRoute);

  readonly img = inject(ImagenService);

  readonly variedad = signal<VariedadMango | null>(null);
  readonly etapas = signal<EtapaFenologica[]>([]);
  readonly productos = signal<ProductoQuimico[]>([]);
  readonly cargando = signal(true);

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));

    this.variedadService.obtener(id).subscribe({
      next: (data) => {
        this.variedad.set(data);
        this.etapaService.listar(id).subscribe({
          next: (etapas) => {
            this.etapas.set(etapas);
            this.cargarProductosDeEtapas(etapas);
            this.cargando.set(false);
          },
          error: () => this.cargando.set(false),
        });
      },
      error: () => this.cargando.set(false),
    });
  }

  /**
   * Une los insumos de todas las etapas de la variedad, sin duplicados.
   * Usa los endpoints /productos/etapa/{id} del backend.
   */
  private cargarProductosDeEtapas(etapas: EtapaFenologica[]): void {
    if (etapas.length === 0) {
      this.productos.set([]);
      return;
    }

    const acumulado = new Map<number, ProductoQuimico>();
    let pendientes = etapas.length;

    for (const etapa of etapas) {
      this.productoService.porEtapa(etapa.id).subscribe({
        next: (productos) => {
          productos.forEach((p) => acumulado.set(p.id, p));
          if (--pendientes === 0) {
            this.productos.set([...acumulado.values()]);
          }
        },
        error: () => {
          if (--pendientes === 0) {
            this.productos.set([...acumulado.values()]);
          }
        },
      });
    }
  }
}
