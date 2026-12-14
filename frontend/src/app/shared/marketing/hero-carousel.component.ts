import {
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { IconComponent } from '../ui/icon.component';
import { ImagenComponent } from '../ui/imagen.component';

export interface HeroCta {
  texto: string;
  ruta: string;
  fragment?: string;
}

export interface HeroSlide {
  id: string;
  etiqueta: string;
  titulo: string;
  tituloAcento: string;
  subtitulo: string;
  imagen: string;
  imagenAlt: string;
  ctaPrimario: HeroCta;
  ctaSecundario?: HeroCta;
  chips: string[];
}

/**
 * Hero editorial del home.
 *
 * Composición en dos columnas: narrativa a la izquierda y ficha visual de
 * campaña a la derecha. Accesible por teclado, con pausa y respeto por
 * `prefers-reduced-motion`.
 */
@Component({
  selector: 'app-hero-carousel',
  standalone: true,
  imports: [RouterLink, IconComponent, ImagenComponent],
  host: {
    '(mouseenter)': 'pausaHover.set(true)',
    '(mouseleave)': 'pausaHover.set(false)',
    '(focusin)': 'pausaHover.set(true)',
    '(focusout)': 'pausaHover.set(false)',
  },
  template: `
    <section
      class="relative isolate overflow-hidden bg-ink-950 text-white"
      aria-roledescription="carrusel"
      aria-label="Presentación de AgroCorp Piura"
      tabindex="0"
      (keydown)="alPresionarTecla($event)"
    >
      <!-- Fondo -->
      @if (slideActual(); as slide) {
        <div class="absolute inset-0" aria-hidden="true">
          <img
            [src]="slide.imagen"
            alt=""
            class="h-full w-full scale-105 object-cover opacity-30"
            onerror="this.style.display='none'"
            [attr.loading]="indice() === 0 ? 'eager' : 'lazy'"
            decoding="async"
          />
          <div class="absolute inset-0 bg-gradient-to-r from-ink-950 via-ink-950/95 to-ink-950/40"></div>
          <div class="absolute inset-0 bg-gradient-to-t from-ink-950 via-transparent to-ink-950/60"></div>
        </div>
      }
      <div class="absolute inset-0 opacity-40 surface-grid" aria-hidden="true"></div>
      <div
        class="pointer-events-none absolute -right-32 top-8 h-96 w-96 rounded-full bg-brand-500/20 blur-[120px]"
        aria-hidden="true"
      ></div>
      <div
        class="pointer-events-none absolute -left-24 bottom-0 h-80 w-80 rounded-full bg-gold-400/10 blur-[100px]"
        aria-hidden="true"
      ></div>

      <div class="container-page relative z-10 pb-8 pt-12 sm:pt-16 lg:pb-10 lg:pt-20">
        @if (slideActual(); as slide) {
          <div class="grid items-center gap-12 lg:grid-cols-[1.05fr_0.95fr] lg:gap-16">
            <!-- Narrativa -->
            <div class="max-w-2xl animate-fade-up">
              <span
                class="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/[0.06] px-3 py-1.5 text-[10px] font-bold uppercase tracking-[0.16em] text-brand-100 backdrop-blur"
              >
                <span class="relative flex h-1.5 w-1.5">
                  <span
                    class="absolute inline-flex h-full w-full animate-ping rounded-full bg-gold-400 opacity-75"
                  ></span>
                  <span class="relative inline-flex h-1.5 w-1.5 rounded-full bg-gold-400"></span>
                </span>
                {{ slide.etiqueta }}
              </span>

              <h1
                class="mt-6 font-display text-[40px] font-semibold leading-[0.98] tracking-[-0.035em] text-white sm:text-[54px] lg:text-[62px]"
              >
                {{ slide.titulo }}
                <span class="mt-1 block text-gold-300">{{ slide.tituloAcento }}</span>
              </h1>

              <p class="mt-6 max-w-xl text-[15px] leading-relaxed text-brand-100/75 sm:text-base">
                {{ slide.subtitulo }}
              </p>

              <div class="mt-8 flex flex-col gap-2.5 sm:flex-row sm:items-center">
                <a
                  [routerLink]="slide.ctaPrimario.ruta"
                  [fragment]="slide.ctaPrimario.fragment"
                  class="btn-light btn-lg group"
                >
                  {{ slide.ctaPrimario.texto }}
                  <app-icon
                    name="arrow-right"
                    [tamano]="17"
                    class="transition-transform duration-300 group-hover:translate-x-1"
                  />
                </a>
                @if (slide.ctaSecundario; as cta) {
                  <a
                    [routerLink]="cta.ruta"
                    [fragment]="cta.fragment"
                    class="btn h-12 rounded-xl border border-white/20 bg-white/[0.05] px-6 text-white backdrop-blur transition hover:border-white/35 hover:bg-white/[0.11]"
                  >
                    {{ cta.texto }}
                  </a>
                }
              </div>

              <ul class="mt-8 flex flex-wrap gap-x-5 gap-y-2" aria-label="Garantías del servicio">
                @for (garantia of garantias; track garantia) {
                  <li class="flex items-center gap-1.5 text-[11px] font-medium text-brand-100/70">
                    <app-icon name="check" [tamano]="12" class="text-brand-300" />
                    {{ garantia }}
                  </li>
                }
              </ul>
            </div>

            <!-- Ficha visual -->
            <div class="relative mx-auto w-full max-w-[500px] animate-fade-up delay-1">
              <div
                class="relative overflow-hidden rounded-[2rem] border border-white/10 bg-white/[0.04] p-2 shadow-[0_40px_100px_-30px_rgba(0,0,0,0.8)] backdrop-blur"
              >
                <div class="relative overflow-hidden rounded-[1.55rem]">
                  <app-imagen
                    [src]="slide.imagen"
                    [alt]="slide.imagenAlt"
                    contenedor="aspect-[4/5] w-full"
                    [prioridad]="indice() === 0"
                  />
                  <div
                    class="absolute inset-0 bg-gradient-to-t from-ink-950 via-ink-950/10 to-transparent"
                    aria-hidden="true"
                  ></div>

                  <span
                    class="absolute left-4 top-4 inline-flex items-center gap-1.5 rounded-full border border-white/20 bg-ink-950/50 px-3 py-1.5 text-[10px] font-bold uppercase tracking-wider text-white backdrop-blur"
                  >
                    <app-icon name="mango" [tamano]="12" class="text-gold-300" />
                    Mango · Piura
                  </span>

                  <div class="absolute inset-x-3 bottom-3 rounded-2xl border border-white/15 bg-ink-950/60 p-4 backdrop-blur-xl">
                    <p class="text-[9px] font-bold uppercase tracking-[0.18em] text-brand-200/80">
                      En esta campaña
                    </p>
                    <p class="mt-1 font-display text-[17px] font-semibold text-white">
                      {{ slide.chips[0] }}
                    </p>
                    <div class="mt-3 grid grid-cols-3 gap-1.5">
                      @for (chip of slide.chips; track chip; let i = $index) {
                        @if (i > 0 && i < 4) {
                          <span
                            class="truncate rounded-lg border border-white/10 bg-white/[0.06] px-2 py-1.5 text-center text-[9px] font-semibold text-brand-100/80"
                          >
                            {{ chip }}
                          </span>
                        }
                      }
                    </div>
                  </div>
                </div>
              </div>

              <div
                class="absolute -left-8 top-1/2 hidden -translate-y-1/2 items-center gap-3 rounded-2xl border border-white/15 bg-white/95 px-4 py-3 text-ink-900 shadow-2xl sm:flex"
              >
                <span class="flex h-9 w-9 items-center justify-center rounded-xl bg-brand-700 text-white">
                  <app-icon name="activity" [tamano]="17" />
                </span>
                <div>
                  <p class="text-[9px] font-bold uppercase tracking-wider text-ink-400">Ciclo</p>
                  <p class="text-[12px] font-bold">Del dato a la decisión</p>
                </div>
              </div>

              <div
                class="absolute -right-4 top-10 hidden items-center gap-3 rounded-2xl border border-white/15 bg-white/95 px-4 py-3 text-ink-900 shadow-2xl sm:flex"
              >
                <span class="flex h-9 w-9 items-center justify-center rounded-xl bg-gold-400 text-ink-950">
                  <app-icon name="shield-check" [tamano]="17" />
                </span>
                <div>
                  <p class="text-[9px] font-bold uppercase tracking-wider text-ink-400">Trazabilidad</p>
                  <p class="text-[12px] font-bold">Fuente y cita visibles</p>
                </div>
              </div>
            </div>
          </div>

          <!-- Controles -->
          <div class="mt-12 flex flex-wrap items-center justify-between gap-4 border-t border-white/10 pt-5">
            <div class="flex items-center gap-4">
              <div class="flex items-center gap-1.5" role="tablist" aria-label="Seleccionar diapositiva">
                @for (s of slides(); track s.id; let i = $index) {
                  <button
                    type="button"
                    class="group flex h-10 min-w-10 items-center justify-center rounded-lg px-2 transition"
                    role="tab"
                    [attr.aria-selected]="i === indice()"
                    [attr.aria-label]="'Ir a la diapositiva ' + (i + 1) + ': ' + s.titulo"
                    (click)="ir(i)"
                  >
                    <span
                      class="h-1.5 rounded-full transition-all duration-300"
                      [class]="i === indice() ? 'w-9 bg-gold-400' : 'w-3 bg-white/35 group-hover:bg-white/60'"
                      aria-hidden="true"
                    ></span>
                  </button>
                }
              </div>
              <p class="hidden text-[10px] font-semibold uppercase tracking-[0.16em] text-white/40 sm:block">
                0{{ indice() + 1 }} / 0{{ slides().length }}
              </p>
            </div>

            <div class="flex items-center gap-1.5">
              <button
                type="button"
                class="flex h-10 w-10 items-center justify-center rounded-xl border border-white/15 bg-white/[0.04] text-white transition hover:bg-white/15"
                (click)="anterior()"
                aria-label="Diapositiva anterior"
              >
                <app-icon name="chevron-left" [tamano]="18" />
              </button>
              <button
                type="button"
                class="flex h-10 w-10 items-center justify-center rounded-xl border border-white/15 bg-white/[0.04] text-white transition hover:bg-white/15"
                (click)="siguiente()"
                aria-label="Diapositiva siguiente"
              >
                <app-icon name="chevron-right" [tamano]="18" />
              </button>
              <button
                type="button"
                class="flex h-10 w-10 items-center justify-center rounded-xl border border-white/15 bg-white/[0.04] text-white transition hover:bg-white/15"
                (click)="pausaManual.set(!pausaManual())"
                [attr.aria-pressed]="pausaManual()"
                [attr.aria-label]="pausaManual() ? 'Reanudar presentación automática' : 'Pausar presentación automática'"
              >
                <app-icon [name]="pausaManual() ? 'arrow-right' : 'minus'" [tamano]="17" />
              </button>
            </div>
          </div>
        }
      </div>
    </section>
  `,
})
export class HeroCarouselComponent implements OnInit {
  private readonly destroyRef = inject(DestroyRef);

  readonly slides = input<HeroSlide[]>([]);

  readonly garantias = ['Catálogo real', 'Fuente verificable', 'Validación agronómica'];

  readonly indice = signal(0);
  readonly pausaManual = signal(false);
  readonly pausaHover = signal(false);
  readonly pausado = computed(() => this.pausaManual() || this.pausaHover());
  readonly slideActual = computed(() => this.slides()[this.indice()] ?? null);

  private temporizador: ReturnType<typeof setInterval> | null = null;

  ngOnInit(): void {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      return;
    }

    this.temporizador = setInterval(() => {
      if (!this.pausado()) {
        this.siguiente();
      }
    }, 8000);

    this.destroyRef.onDestroy(() => this.detenerTemporizador());
  }

  ir(posicion: number): void {
    const total = this.slides().length;
    if (total === 0) {
      return;
    }
    this.indice.set(((posicion % total) + total) % total);
  }

  siguiente(): void {
    this.ir(this.indice() + 1);
  }

  anterior(): void {
    this.ir(this.indice() - 1);
  }

  alPresionarTecla(evento: KeyboardEvent): void {
    if (evento.key === 'ArrowRight') {
      evento.preventDefault();
      this.siguiente();
    } else if (evento.key === 'ArrowLeft') {
      evento.preventDefault();
      this.anterior();
    } else if (evento.key === 'Home') {
      evento.preventDefault();
      this.ir(0);
    } else if (evento.key === 'End') {
      evento.preventDefault();
      this.ir(this.slides().length - 1);
    }
  }

  private detenerTemporizador(): void {
    if (this.temporizador !== null) {
      clearInterval(this.temporizador);
      this.temporizador = null;
    }
  }
}
