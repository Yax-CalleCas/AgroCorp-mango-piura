import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { VariedadService } from '../../core/services/variedad.service';
import { ProductoService } from '../../core/services/producto.service';
import { CalificacionService } from '../../core/services/chat.service';
import { ImagenService } from '../../core/services/imagen.service';
import { VariedadMango, ProductoQuimico, Calificacion } from '../../core/models/api.models';
import { SolesPipe } from '../../shared/pipes/formato.pipes';
import { ImagenComponent } from '../../shared/ui/imagen.component';
import { IconComponent } from '../../shared/ui/icon.component';
import { RatingBarComponent } from '../../shared/ui/rating-bar.component';

/**
 * Landing corporativa: hero editorial, catálogo destacado con datos reales
 * de la API, bloque de asesoramiento y reseñas verificadas.
 */
@Component({
  selector: 'app-home-page',
  standalone: true,
  imports: [RouterLink, SolesPipe, ImagenComponent, IconComponent, RatingBarComponent],
  template: `
    <!-- ══════════════ HERO ══════════════ -->
    <section class="relative isolate overflow-hidden bg-brand-950 text-white">
      <div
        class="absolute inset-0 opacity-[0.5] surface-grid"
        aria-hidden="true"
      ></div>
      <div
        class="absolute -left-40 -top-40 h-[34rem] w-[34rem] rounded-full bg-brand-600/25 blur-[120px]"
        aria-hidden="true"
      ></div>
      <div
        class="absolute -bottom-52 right-0 h-[32rem] w-[32rem] rounded-full bg-emerald-400/10 blur-[120px]"
        aria-hidden="true"
      ></div>

      <div class="container-page relative z-10 py-16 sm:py-20 lg:py-24">
        <div class="grid items-center gap-12 lg:grid-cols-[1.05fr_0.95fr] lg:gap-16">
          <!-- Copy -->
          <div class="animate-fade-up">
            <span
              class="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/[0.06] px-3 py-1.5 text-[11px] font-semibold tracking-wide text-brand-100 backdrop-blur"
            >
              <span class="relative flex h-1.5 w-1.5">
                <span class="absolute inline-flex h-full w-full rounded-full bg-brand-400 opacity-80 animate-ping"></span>
                <span class="relative inline-flex h-1.5 w-1.5 rounded-full bg-brand-300"></span>
              </span>
              Agtech para la costa norte del Perú
            </span>

            <h1
              class="mt-6 font-display text-[38px] font-semibold leading-[1.04] tracking-[-0.02em] text-white sm:text-[52px] lg:text-[58px]"
            >
              Precisión agronómica
              <span class="mt-1 block text-brand-300">para tu cultivo de mango.</span>
            </h1>

            <p class="mt-6 max-w-xl text-[15px] leading-relaxed text-brand-100/75 sm:text-base">
              Catálogo técnico de variedades, fichas de insumos con dosis por etapa fisiológica y
              asesoramiento con IA entrenado en la base de conocimiento de tu operación.
            </p>

            <div class="mt-8 flex flex-col gap-2.5 sm:flex-row sm:items-center">
              <a
                routerLink="/insumos"
                class="btn-light group h-12 px-6"
              >
                Explorar catálogo
                <app-icon
                  name="arrow-right"
                  [tamano]="17"
                  class="transition-transform duration-300 group-hover:translate-x-1"
                />
              </a>
              <a
                routerLink="/asesoramiento"
                class="btn h-12 rounded-xl border border-white/20 bg-white/[0.04] px-6 text-white backdrop-blur transition hover:border-white/35 hover:bg-white/[0.09]"
              >
                <app-icon name="sprout" [tamano]="17" class="text-brand-300" />
                Plan de manejo
              </a>
            </div>

            <!-- Stats reales -->
            <dl
              class="mt-12 grid max-w-lg grid-cols-3 divide-x divide-white/10 border-t border-white/10 pt-7"
            >
              <div class="pr-4">
                <dt class="text-[10px] font-bold uppercase tracking-[0.16em] text-brand-300/80">
                  Variedades
                </dt>
                <dd class="mt-2 font-display text-[28px] font-semibold leading-none tabular-nums">
                  {{ variedades().length || '—' }}
                </dd>
              </div>
              <div class="px-4">
                <dt class="text-[10px] font-bold uppercase tracking-[0.16em] text-brand-300/80">
                  Insumos
                </dt>
                <dd class="mt-2 font-display text-[28px] font-semibold leading-none tabular-nums">
                  {{ productos().length || '—' }}
                </dd>
              </div>
              <div class="pl-4">
                <dt class="text-[10px] font-bold uppercase tracking-[0.16em] text-brand-300/80">
                  Valoración
                </dt>
                <dd class="mt-2 flex items-baseline gap-1 font-display text-[28px] font-semibold leading-none tabular-nums">
                  @if (promedio() > 0) {
                    {{ promedio().toFixed(1) }}
                    <app-icon
                      name="star-filled"
                      [tamano]="14"
                      class="translate-y-[-1px] text-gold-400"
                    />
                  } @else {
                    <span class="text-white/40">—</span>
                  }
                </dd>
              </div>
            </dl>
          </div>

          <!-- Collage de imágenes reales -->
          <div class="relative hidden lg:block">
            @if (variedades().length > 0) {
              <div class="grid grid-cols-2 gap-4">
                @for (variedad of variedades().slice(0, 2); track variedad.id) {
                  <a
                    [routerLink]="['/variedades', variedad.id]"
                    class="group relative flex flex-col overflow-hidden rounded-2xl border border-white/12 bg-white shadow-[0_30px_60px_-30px_rgba(0,0,0,0.7)] transition duration-300 hover:-translate-y-1"
                    [class.mt-10]="$index === 1"
                  >
                    <app-imagen
                      [src]="img.resolver(variedad.imagenPerfil)"
                      [alt]="variedad.nombre"
                      contenedor="h-[250px] w-full"
                      ajuste="object-cover"
                      [prioridad]="true"
                    />
                    <span class="flex flex-1 flex-col bg-brand-975 px-5 py-4">
                      <span class="flex items-center gap-1.5">
                        <app-icon name="map-pin" [tamano]="10" class="text-brand-400" />
                        <span class="truncate text-[9px] font-bold uppercase tracking-[0.14em] text-brand-400">
                          {{ variedad.origen ?? 'Variedad' }}
                        </span>
                      </span>
                      <span class="mt-1 flex items-center justify-between gap-2">
                        <span class="font-display text-lg font-semibold text-white">
                          {{ variedad.nombre }}
                        </span>
                        <app-icon
                          name="arrow-up-right"
                          [tamano]="14"
                          class="text-white/30 transition group-hover:text-brand-300"
                        />
                      </span>
                      <span class="mt-0.5 flex items-center gap-1.5 text-[10px] text-white/50">
                        <app-icon name="calendar" [tamano]="10" />
                        {{ variedad.temporada ?? 'Ventana por definir' }}
                      </span>
                    </span>
                  </a>
                }
              </div>

              <!-- Tarjeta flotante -->
              <div
                class="mt-4 flex items-center gap-4 rounded-2xl border border-white/12 bg-white/[0.06] p-4 backdrop-blur-xl"
              >
                <span
                  class="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-brand-500/15 text-brand-300 ring-1 ring-inset ring-brand-400/25"
                >
                  <app-icon name="shield-check" [tamano]="21" />
                </span>
                <div class="min-w-0 flex-1">
                  <p class="text-[12px] font-semibold text-white">Trazabilidad por etapa</p>
                  <p class="mt-0.5 text-[11px] leading-snug text-white/55">
                    Dosis y manejo validados por el equipo agronómico.
                  </p>
                </div>
                <app-icon name="chevrons-right" [tamano]="16" class="shrink-0 text-white/30" />
              </div>
            } @else {
              <div class="aspect-[4/5] w-full rounded-2xl border border-white/10 bg-white/[0.03]"></div>
            }
          </div>
        </div>
      </div>

      <!-- Banda de confianza -->
      <div class="relative z-10 border-t border-white/10 bg-brand-975/60">
        <div class="container-page grid grid-cols-2 gap-y-5 py-6 sm:grid-cols-4">
          @for (item of pilares; track item.titulo) {
            <div class="flex items-center gap-3">
              <app-icon [name]="item.icono" [tamano]="18" class="shrink-0 text-brand-400" />
              <div>
                <p class="text-[12px] font-semibold text-white">{{ item.titulo }}</p>
                <p class="text-[10px] text-white/45">{{ item.detalle }}</p>
              </div>
            </div>
          }
        </div>
      </div>
    </section>

    <!-- ══════════════ VARIEDADES ══════════════ -->
    <section class="container-page py-16 sm:py-20">
      <div class="flex flex-wrap items-end justify-between gap-5">
        <div class="max-w-xl">
          <span class="eyebrow">
            <span class="h-1 w-1 rounded-full bg-brand-500"></span>
            Catálogo botánico
          </span>
          <h2 class="section-title mt-2.5">Variedades cultivadas</h2>
          <p class="section-subtitle">
            Perfil sensorial, origen y ventana de cosecha de cada variedad registrada en la
            operación.
          </p>
        </div>
        <a routerLink="/variedades" class="btn-secondary group">
          Ver todas
          <app-icon
            name="arrow-right"
            [tamano]="16"
            class="transition-transform duration-300 group-hover:translate-x-0.5"
          />
        </a>
      </div>

      <div class="mt-9 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
        @for (variedad of variedades().slice(0, 3); track variedad.id; let i = $index) {
          <a
            [routerLink]="['/variedades', variedad.id]"
            class="card card-hover group flex flex-col overflow-hidden animate-fade-up"
            [class.delay-1]="i === 1"
            [class.delay-2]="i === 2"
          >
            <div class="relative">
              <app-imagen
                [src]="img.resolver(variedad.imagenPerfil)"
                [alt]="variedad.nombre"
                contenedor="h-48 w-full"
              />
              <span
                class="absolute left-3 top-3 inline-flex items-center gap-1 rounded-full bg-white/90 px-2.5 py-1 text-[10px] font-bold uppercase tracking-wider text-brand-800 shadow-sm backdrop-blur"
              >
                <app-icon name="sprout" [tamano]="11" />
                {{ variedad.totalEtapas }} etapas
              </span>
            </div>

            <div class="flex flex-1 flex-col p-6">
              <div class="flex items-start justify-between gap-3">
                <div class="min-w-0">
                  <h3 class="font-display text-[19px] font-semibold leading-tight text-ink-900">
                    {{ variedad.nombre }}
                  </h3>
                  <p class="mt-1 flex items-center gap-1 text-[11px] font-semibold uppercase tracking-wider text-brand-700">
                    <app-icon name="map-pin" [tamano]="11" />
                    {{ variedad.origen ?? 'Origen no registrado' }}
                  </p>
                </div>
              </div>

              <p class="mt-3 line-clamp-2 text-[13px] leading-relaxed text-ink-500">
                {{ variedad.descripcion ?? 'Sin descripción registrada.' }}
              </p>

              <div class="mt-auto space-y-2 border-t border-ink-100 pt-4 mt-5">
                <app-rating-bar etiqueta="Dulzor" [valor]="variedad.dulzor" />
                <app-rating-bar etiqueta="Acidez" [valor]="variedad.acidez" color="amber" />
              </div>

              <div class="mt-4 flex items-center justify-between">
                <span class="flex items-center gap-1.5 text-[11px] font-medium text-ink-400">
                  <app-icon name="calendar" [tamano]="13" />
                  {{ variedad.temporada ?? 'No definida' }}
                </span>
                <span
                  class="flex h-8 w-8 items-center justify-center rounded-full border border-ink-200 text-ink-400 transition duration-300 group-hover:border-brand-600 group-hover:bg-brand-700 group-hover:text-white"
                >
                  <app-icon name="arrow-up-right" [tamano]="14" />
                </span>
              </div>
            </div>
          </a>
        } @empty {
          @for (n of [1, 2, 3]; track n) {
            <div class="card overflow-hidden">
              <div class="skeleton h-48 w-full"></div>
              <div class="space-y-3 p-6">
                <div class="skeleton h-5 w-2/3"></div>
                <div class="skeleton h-3 w-1/2"></div>
                <div class="skeleton h-3 w-full"></div>
              </div>
            </div>
          }
        }
      </div>
    </section>

    <!-- ══════════════ INSUMOS ══════════════ -->
    <section class="relative border-y border-ink-200/60 bg-sand-50 py-16 sm:py-20">
      <div class="container-page">
        <div class="flex flex-wrap items-end justify-between gap-5">
          <div class="max-w-xl">
            <span class="eyebrow">
              <span class="h-1 w-1 rounded-full bg-brand-500"></span>
              Ficha técnica
            </span>
            <h2 class="section-title mt-2.5">Insumos con respaldo técnico</h2>
            <p class="section-subtitle">
              Composición, presentación y dosis recomendada según la etapa fisiológica del cultivo.
            </p>
          </div>
          <a routerLink="/insumos" class="btn-secondary group">
            Explorar catálogo
            <app-icon
              name="arrow-right"
              [tamano]="16"
              class="transition-transform duration-300 group-hover:translate-x-0.5"
            />
          </a>
        </div>

        <div class="mt-9 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          @for (producto of productos().slice(0, 3); track producto.id) {
            <a
              [routerLink]="['/insumos', producto.id]"
              class="card card-hover group flex flex-col overflow-hidden"
            >
              <div class="relative">
                <app-imagen
                  [src]="img.resolver(producto.imagenUrl)"
                  [alt]="producto.nombre"
                  contenedor="h-40 w-full"
                />
                <span class="badge absolute left-3 top-3 bg-white/90 text-ink-700 backdrop-blur">
                  {{ etiquetaCategoria(producto.categoria) }}
                </span>
                @if (producto.stock > 0) {
                  <span
                    class="absolute right-3 top-3 inline-flex items-center gap-1 rounded-full bg-brand-800/90 px-2.5 py-1 text-[10px] font-bold text-white backdrop-blur"
                  >
                    <app-icon name="check" [tamano]="11" />
                    {{ producto.stock }} {{ producto.unidadMedida ?? 'u' }}
                  </span>
                } @else {
                  <span class="badge-danger absolute right-3 top-3 backdrop-blur">Agotado</span>
                }
              </div>

              <div class="flex flex-1 flex-col p-6">
                <h3 class="font-display text-[16px] font-semibold leading-snug text-ink-900">
                  {{ producto.nombre }}
                </h3>
                @if (producto.composicion) {
                  <p class="mt-1.5 font-mono text-[11px] tracking-tight text-brand-800">
                    {{ producto.composicion }}
                  </p>
                }

                <p class="mt-2.5 line-clamp-2 flex-1 text-[13px] leading-relaxed text-ink-500">
                  {{ producto.descripcion ?? 'Sin descripción registrada.' }}
                </p>

                @if (producto.dosisRecomendada) {
                  <div class="mt-4 flex items-start gap-2 rounded-lg bg-brand-50/70 px-3 py-2">
                    <app-icon name="droplet" [tamano]="13" class="mt-0.5 shrink-0 text-brand-600" />
                    <p class="text-[11px] leading-snug text-brand-900">
                      <span class="font-semibold">Dosis:</span>
                      {{ producto.dosisRecomendada }}
                    </p>
                  </div>
                }

                <div class="mt-5 flex items-end justify-between border-t border-ink-100 pt-4">
                  <div>
                    <p class="text-[10px] font-semibold uppercase tracking-wider text-ink-400">
                      Precio unitario
                    </p>
                    <p class="mt-0.5 font-display text-[19px] font-semibold tabular-nums text-ink-900">
                      {{ producto.precio | soles }}
                    </p>
                  </div>
                  <span
                    class="flex h-9 w-9 items-center justify-center rounded-full border border-ink-200 text-ink-400 transition duration-300 group-hover:border-brand-600 group-hover:bg-brand-700 group-hover:text-white"
                  >
                    <app-icon name="arrow-up-right" [tamano]="15" />
                  </span>
                </div>
              </div>
            </a>
          } @empty {
            @for (n of [1, 2, 3]; track n) {
              <div class="card overflow-hidden">
                <div class="skeleton h-40 w-full"></div>
                <div class="space-y-3 p-6">
                  <div class="skeleton h-4 w-3/4"></div>
                  <div class="skeleton h-3 w-1/3"></div>
                  <div class="skeleton h-3 w-full"></div>
                </div>
              </div>
            }
          }
        </div>
      </div>
    </section>

    <!-- ══════════════ ASESORAMIENTO IA ══════════════ -->
    <section class="container-page py-16 sm:py-20">
      <div
        class="relative overflow-hidden rounded-3xl border border-brand-900/10 bg-gradient-to-br from-brand-900 via-brand-950 to-ink-950 px-6 py-12 text-white sm:px-12 sm:py-14"
      >
        <div class="absolute inset-0 opacity-40 surface-grid" aria-hidden="true"></div>
        <div
          class="absolute -right-24 -top-24 h-72 w-72 rounded-full bg-brand-500/20 blur-3xl"
          aria-hidden="true"
        ></div>

        <div class="relative z-10 grid items-center gap-10 lg:grid-cols-[1.15fr_0.85fr]">
          <div>
            <span
              class="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/[0.06] px-3 py-1.5 text-[10px] font-bold uppercase tracking-[0.16em] text-brand-200"
            >
              <app-icon name="sparkles" [tamano]="12" />
              Asesor IA híbrido
            </span>
            <h2 class="mt-5 font-display text-[30px] font-semibold leading-tight tracking-tight text-white sm:text-[38px]">
              Consulta técnica inmediata,
              <span class="text-brand-300">con fuente verificable.</span>
            </h2>
            <p class="mt-4 max-w-lg text-sm leading-relaxed text-brand-100/70">
              Cada respuesta indica si proviene de la base de conocimiento, del modelo generativo
              o de la guía interna. Sin dosis inventadas.
            </p>

            <div class="mt-7 flex flex-col gap-2.5 sm:flex-row">
              <a routerLink="/chat" class="btn-light group">
                <app-icon name="chat" [tamano]="17" />
                Abrir asesor IA
                <app-icon
                  name="arrow-right"
                  [tamano]="16"
                  class="transition-transform duration-300 group-hover:translate-x-1"
                />
              </a>
              <a
                routerLink="/asesoramiento"
                class="btn rounded-xl border border-white/20 bg-transparent px-5 text-white hover:bg-white/10"
              >
                Ver ciclos fenológicos
              </a>
            </div>
          </div>

          <!-- Capacidades del motor de consultas -->
          <div class="relative hidden lg:block">
            <div class="rounded-2xl border border-white/10 bg-white/[0.05] p-5 backdrop-blur-sm">
              <p class="text-[10px] font-bold uppercase tracking-[0.16em] text-brand-300">
                Origen de cada respuesta
              </p>
              <ul class="mt-4 space-y-3">
                @for (fuente of fuentesIa; track fuente.titulo) {
                  <li class="flex items-start gap-3 rounded-xl border border-white/10 bg-white/[0.03] px-3.5 py-3">
                    <span
                      class="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-brand-500/15 text-brand-300 ring-1 ring-inset ring-brand-400/20"
                    >
                      <app-icon [name]="fuente.icono" [tamano]="14" />
                    </span>
                    <div class="min-w-0">
                      <p class="text-[12px] font-semibold text-white">{{ fuente.titulo }}</p>
                      <p class="mt-0.5 text-[11px] leading-snug text-white/50">
                        {{ fuente.detalle }}
                      </p>
                    </div>
                  </li>
                }
              </ul>
              <p class="mt-4 flex items-center gap-1.5 text-[10px] text-white/35">
                <app-icon name="lock" [tamano]="11" />
                Consultas asociadas a tu cuenta
              </p>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ══════════════ RESEÑAS ══════════════ -->
    @if (calificaciones().length > 0) {
      <section class="border-t border-ink-200/60 bg-white py-16 sm:py-20">
        <div class="container-page">
          <div class="flex flex-wrap items-end justify-between gap-5">
            <div class="max-w-xl">
              <span class="eyebrow">
                <span class="h-1 w-1 rounded-full bg-brand-500"></span>
                Confianza operativa
              </span>
              <h2 class="section-title mt-2.5">Lo que dicen nuestros clientes</h2>
              <p class="section-subtitle">Reseñas verificadas de pedidos entregados.</p>
            </div>

            <div
              class="flex items-center gap-3 rounded-xl border border-ink-200/80 bg-ink-50/60 px-4 py-3"
            >
              <div class="flex gap-0.5 text-gold-400">
                @for (n of [1, 2, 3, 4, 5]; track n) {
                  <app-icon
                    [name]="n <= Math.round(promedio()) ? 'star-filled' : 'star'"
                    [tamano]="14"
                  />
                }
              </div>
              <div class="leading-none">
                <p class="text-[13px] font-bold tabular-nums text-ink-900">
                  {{ promedio().toFixed(1) }} / 5
                </p>
                <p class="mt-1 text-[10px] text-ink-500">
                  {{ calificaciones().length }} reseñas
                </p>
              </div>
            </div>
          </div>

          <div class="mt-9 grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
            @for (calificacion of calificaciones().slice(0, 3); track calificacion.id) {
              <article class="card relative p-6">
                <app-icon
                  name="message"
                  [tamano]="30"
                  class="absolute right-5 top-5 text-brand-100"
                />
                <div class="flex gap-0.5 text-gold-400" aria-hidden="true">
                  @for (n of [1, 2, 3, 4, 5]; track n) {
                    <app-icon
                      [name]="n <= calificacion.puntuacion ? 'star-filled' : 'star'"
                      [tamano]="14"
                    />
                  }
                </div>
                <p class="mt-4 text-[13px] leading-relaxed text-ink-600">
                  “{{ calificacion.comentario ?? 'Sin comentario.' }}”
                </p>
                <div class="mt-5 flex items-center gap-2.5 border-t border-ink-100 pt-4">
                  <span
                    class="flex h-8 w-8 items-center justify-center rounded-full bg-brand-50 text-[11px] font-bold text-brand-800 ring-1 ring-inset ring-brand-600/10"
                  >
                    {{ calificacion.nombreCliente.charAt(0) }}
                  </span>
                  <div class="min-w-0">
                    <p class="truncate text-[12px] font-semibold text-ink-900">
                      {{ calificacion.nombreCliente }}
                    </p>
                    <p class="flex items-center gap-1 text-[10px] text-ink-400">
                      <app-icon name="circle-check" [tamano]="10" class="text-brand-600" />
                      Reseña registrada
                    </p>
                  </div>
                </div>
              </article>
            }
          </div>
        </div>
      </section>
    }

    <!-- ══════════════ CTA FINAL ══════════════ -->
    <section class="container-page pb-4 pt-16 sm:pt-20">
      <div
        class="flex flex-col items-start justify-between gap-6 rounded-2xl border border-ink-200/80 bg-white p-8 sm:flex-row sm:items-center sm:p-10"
        style="box-shadow: var(--shadow-soft)"
      >
        <div class="max-w-xl">
          <h2 class="font-display text-[24px] font-semibold tracking-tight text-ink-900 sm:text-[28px]">
            ¿Listo para profesionalizar tu operación?
          </h2>
          <p class="mt-2 text-sm leading-relaxed text-ink-500">
            Crea tu cuenta para registrar pedidos, calificar entregas y acceder al asesor
            agronómico con IA.
          </p>
        </div>
        <div class="flex w-full shrink-0 flex-col gap-2 sm:w-auto sm:flex-row">
          <a routerLink="/auth/registro" class="btn-primary">Crear cuenta</a>
          <a routerLink="/insumos" class="btn-secondary">Ver insumos</a>
        </div>
      </div>
    </section>
  `,
})
export class HomePage implements OnInit {
  private readonly variedadService = inject(VariedadService);
  private readonly productoService = inject(ProductoService);
  private readonly calificacionService = inject(CalificacionService);

  readonly img = inject(ImagenService);
  readonly Math = Math;

  readonly variedades = signal<VariedadMango[]>([]);
  readonly productos = signal<ProductoQuimico[]>([]);
  readonly calificaciones = signal<Calificacion[]>([]);
  readonly promedio = signal(0);

  readonly pilares = [
    { icono: 'shield-check', titulo: 'Trazabilidad', detalle: 'Registro por etapa' },
    { icono: 'droplet', titulo: 'Riego de precisión', detalle: 'Recomendación técnica' },
    { icono: 'flask', titulo: 'Fichas técnicas', detalle: 'Dosis verificadas' },
    { icono: 'truck', titulo: 'Exportación', detalle: 'Estándar internacional' },
  ];

  /** Explica el modelo de fuentes del backend; no reproduce respuestas. */
  readonly fuentesIa = [
    {
      icono: 'file-text',
      titulo: 'Base de conocimiento',
      detalle: 'Fichas y dosis registradas por el equipo agronómico.',
    },
    {
      icono: 'sparkles',
      titulo: 'IA generativa',
      detalle: 'Apoyo conversacional para consultas abiertas.',
    },
    {
      icono: 'clipboard',
      titulo: 'Guía interna',
      detalle: 'Respuesta de respaldo cuando no hay coincidencia.',
    },
  ];

  ngOnInit(): void {
    this.variedadService.listar().subscribe((data) => this.variedades.set(data));
    this.productoService
      .listar({ soloConStock: true })
      .subscribe((data) => this.productos.set(data));
    this.calificacionService.listar().subscribe((data) => this.calificaciones.set(data));
    this.calificacionService.promedio().subscribe((data) => this.promedio.set(data));
  }

  etiquetaCategoria(categoria: string | null): string {
    const etiquetas: Record<string, string> = {
      NITROGENADO: 'Nitrogenado',
      POTASICO: 'Potásico',
      FOSFORADO: 'Fosforado',
      FOLIAR: 'Foliar',
      MICRONUTRIENTE: 'Micronutriente',
      FUNGICIDA: 'Fungicida',
      INSECTICIDA: 'Insecticida',
      HERBICIDA: 'Herbicida',
      OTRO: 'Insumo',
    };
    return categoria ? (etiquetas[categoria] ?? categoria) : 'Insumo';
  }
}
