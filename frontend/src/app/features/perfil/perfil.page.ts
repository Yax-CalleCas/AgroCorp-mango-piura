import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { PedidoService } from '../../core/services/pedido.service';
import { CalificacionService } from '../../core/services/chat.service';
import { Calificacion, Pedido } from '../../core/models/api.models';
import { EstadoPedidoPipe, FechaCortaPipe, FechaPipe, SolesPipe } from '../../shared/pipes/formato.pipes';
import { SpinnerComponent } from '../../shared/ui/spinner.component';
import { IconComponent } from '../../shared/ui/icon.component';

/**
 * Perfil del usuario: identidad, métricas de actividad, pedidos y reseñas.
 */
@Component({
  selector: 'app-perfil-page',
  standalone: true,
  imports: [RouterLink, SolesPipe, FechaPipe, FechaCortaPipe, EstadoPedidoPipe, SpinnerComponent, IconComponent],
  template: `
    <div class="container-page py-8 sm:py-12">
      @if (!auth.usuario()) {
        <app-spinner etiqueta="Cargando perfil..." [bloque]="true" />
      } @else {
        <div class="flex flex-wrap items-end justify-between gap-4">
          <div>
            <span class="eyebrow">
              <span class="h-1 w-1 rounded-full bg-brand-500"></span>
              Mi cuenta
            </span>
            <h1 class="section-title mt-2.5">Mi perfil</h1>
            <p class="section-subtitle">Resumen de tu actividad y datos de cuenta.</p>
          </div>
          <div class="flex flex-wrap gap-2">
            <a routerLink="/pedidos" class="btn-secondary">
              <app-icon name="package" [tamano]="16" />
              Mis pedidos
            </a>
            <a routerLink="/insumos" class="btn-primary">
              <app-icon name="cart" [tamano]="16" />
              Comprar insumos
            </a>
          </div>
        </div>

        <div class="mt-8 grid items-start gap-6 lg:grid-cols-[320px_1fr]">
          <!-- Tarjeta de identidad -->
          <aside class="space-y-5 lg:sticky lg:top-[84px]">
            <div class="card overflow-hidden">
              <div class="relative h-24 overflow-hidden bg-brand-950">
                <div class="absolute inset-0 opacity-50 surface-grid" aria-hidden="true"></div>
                <div
                  class="absolute -right-10 -top-16 h-40 w-40 rounded-full bg-brand-500/25 blur-2xl"
                  aria-hidden="true"
                ></div>
              </div>

              <div class="px-6 pb-6">
                <div class="-mt-9 flex items-end justify-between">
                  <span
                    class="relative z-10 flex h-[72px] w-[72px] items-center justify-center rounded-2xl border-4 border-white bg-gradient-to-br from-brand-100 to-brand-200 font-display text-2xl font-bold text-brand-900 shadow-sm"
                  >
                    {{ inicial() }}
                  </span>
                  <span
                    class="badge mb-1"
                    [class]="auth.usuario()!.activo ? 'badge-brand' : 'badge-danger'"
                  >
                    {{ auth.usuario()!.activo ? 'Cuenta activa' : 'Cuenta inactiva' }}
                  </span>
                </div>

                <h2 class="mt-3 font-display text-[19px] font-semibold leading-snug text-ink-900">
                  {{ auth.usuario()!.nombre }}
                </h2>
                <p class="mt-0.5 truncate text-[12px] text-ink-500">{{ auth.usuario()!.email }}</p>
                <span class="badge-brand mt-2.5">{{ etiquetaRol() }}</span>

                <dl class="mt-5 space-y-2.5 border-t border-ink-100 pt-4 text-[12px]">
                  <div class="flex items-start justify-between gap-3">
                    <dt class="flex items-center gap-1.5 text-ink-400">
                      <app-icon name="phone" [tamano]="13" />
                      Teléfono
                    </dt>
                    <dd class="text-right font-medium text-ink-800">
                      {{ auth.usuario()!.telefono ?? 'No registrado' }}
                    </dd>
                  </div>
                  <div class="flex items-start justify-between gap-3">
                    <dt class="flex items-center gap-1.5 text-ink-400">
                      <app-icon name="calendar" [tamano]="13" />
                      Miembro desde
                    </dt>
                    <dd class="text-right font-medium text-ink-800">
                      {{ auth.usuario()!.fechaRegistro | fechaCorta }}
                    </dd>
                  </div>
                  <div class="flex items-start justify-between gap-3">
                    <dt class="flex items-center gap-1.5 text-ink-400">
                      <app-icon name="shield" [tamano]="13" />
                      Rol
                    </dt>
                    <dd class="text-right font-medium text-ink-800">{{ etiquetaRol() }}</dd>
                  </div>
                </dl>
              </div>
            </div>

            <!-- Métricas reales -->
            <div class="grid grid-cols-3 gap-3">
              <div class="card px-3 py-4 text-center">
                <p class="font-display text-xl font-semibold tabular-nums text-ink-900">
                  {{ pedidos().length }}
                </p>
                <p class="mt-0.5 text-[9px] font-bold uppercase tracking-wider text-ink-400">
                  Pedidos
                </p>
              </div>
              <div class="card px-3 py-4 text-center">
                <p class="font-display text-xl font-semibold tabular-nums text-ink-900">
                  {{ entregados() }}
                </p>
                <p class="mt-0.5 text-[9px] font-bold uppercase tracking-wider text-ink-400">
                  Entregados
                </p>
              </div>
              <div class="card px-3 py-4 text-center">
                <p class="font-display text-xl font-semibold tabular-nums text-ink-900">
                  {{ calificaciones().length }}
                </p>
                <p class="mt-0.5 text-[9px] font-bold uppercase tracking-wider text-ink-400">
                  Reseñas
                </p>
              </div>
            </div>
          </aside>

          <!-- Contenido -->
          <div class="min-w-0 space-y-6">
            <!-- Pedidos -->
            <div class="card overflow-hidden">
              <div class="flex items-center justify-between border-b border-ink-100 px-5 py-4">
                <h2 class="flex items-center gap-2 text-[11px] font-bold uppercase tracking-[0.12em] text-ink-900">
                  <app-icon name="package" [tamano]="14" class="text-brand-600" />
                  Últimos pedidos
                </h2>
                <a
                  routerLink="/pedidos"
                  class="inline-flex items-center gap-1 text-[10px] font-bold uppercase tracking-wider text-brand-700 transition hover:gap-1.5"
                >
                  Ver todos
                  <app-icon name="arrow-right" [tamano]="11" />
                </a>
              </div>

              @if (pedidos().length === 0) {
                <div class="px-5 py-10 text-center">
                  <span
                    class="mx-auto flex h-11 w-11 items-center justify-center rounded-xl bg-ink-100 text-ink-400"
                  >
                    <app-icon name="package" [tamano]="20" />
                  </span>
                  <p class="mt-3 text-[12px] text-ink-400">
                    Todavía no tienes pedidos registrados.
                  </p>
                  <a routerLink="/insumos" class="btn-secondary btn-sm mt-3">Explorar insumos</a>
                </div>
              } @else {
                <ul class="divide-y divide-ink-100">
                  @for (pedido of pedidos().slice(0, 5); track pedido.id) {
                    <li class="flex flex-wrap items-center justify-between gap-3 px-5 py-3.5 transition hover:bg-ink-50/50">
                      <div class="flex items-center gap-3">
                        <span
                          class="flex h-9 w-9 items-center justify-center rounded-lg bg-ink-100 text-[10px] font-bold text-ink-600"
                        >
                          #{{ pedido.id }}
                        </span>
                        <div>
                          <p class="text-[12px] font-semibold text-ink-900">
                            Pedido #{{ pedido.id }}
                          </p>
                          <p class="flex items-center gap-1 text-[10px] text-ink-400">
                            <app-icon name="clock" [tamano]="10" />
                            {{ pedido.fechaCreacion | fecha }}
                          </p>
                        </div>
                      </div>
                      <div class="flex items-center gap-3">
                        <span [class]="claseEstado(pedido.estadoPedido)">
                          {{ pedido.estadoPedido | estadoPedido }}
                        </span>
                        <span class="text-[13px] font-bold tabular-nums text-ink-900">
                          {{ pedido.total | soles }}
                        </span>
                      </div>
                    </li>
                  }
                </ul>
              }
            </div>

            <!-- Calificaciones -->
            <div class="card overflow-hidden">
              <div class="border-b border-ink-100 px-5 py-4">
                <h2 class="flex items-center gap-2 text-[11px] font-bold uppercase tracking-[0.12em] text-ink-900">
                  <app-icon name="star" [tamano]="14" class="text-gold-400" />
                  Mis calificaciones
                </h2>
              </div>

              @if (calificaciones().length === 0) {
                <div class="px-5 py-10 text-center">
                  <span
                    class="mx-auto flex h-11 w-11 items-center justify-center rounded-xl bg-ink-100 text-ink-400"
                  >
                    <app-icon name="star" [tamano]="20" />
                  </span>
                  <p class="mt-3 text-[12px] text-ink-400">
                    Aún no has calificado ningún pedido entregado.
                  </p>
                </div>
              } @else {
                <ul class="divide-y divide-ink-100">
                  @for (calificacion of calificaciones(); track calificacion.id) {
                    <li class="px-5 py-4">
                      <div class="flex flex-wrap items-center justify-between gap-2">
                        <div class="flex gap-0.5 text-gold-400">
                          @for (n of [1, 2, 3, 4, 5]; track n) {
                            <app-icon
                              [name]="n <= calificacion.puntuacion ? 'star-filled' : 'star'"
                              [tamano]="13"
                            />
                          }
                        </div>
                        <p class="text-[10px] text-ink-400">
                          Pedido #{{ calificacion.pedidoId }} ·
                          {{ calificacion.fechaCalificacion | fechaCorta }}
                        </p>
                      </div>
                      <p class="mt-1.5 text-[12px] leading-relaxed text-ink-600">
                        {{ calificacion.comentario ?? 'Sin comentario.' }}
                      </p>
                    </li>
                  }
                </ul>
              }
            </div>
          </div>
        </div>
      }
    </div>
  `,
})
export class PerfilPage implements OnInit {
  readonly auth = inject(AuthService);
  private readonly pedidoService = inject(PedidoService);
  private readonly calificacionService = inject(CalificacionService);

  readonly pedidos = signal<Pedido[]>([]);
  readonly calificaciones = signal<Calificacion[]>([]);

  readonly entregados = computed(
    () => this.pedidos().filter((p) => p.estadoPedido === 'ENTREGADO').length,
  );

  ngOnInit(): void {
    this.pedidoService.listar().subscribe((data) => this.pedidos.set(data));
    this.calificacionService.mias().subscribe((data) => this.calificaciones.set(data));
  }

  inicial(): string {
    return (this.auth.usuario()?.nombre ?? '?').charAt(0).toUpperCase();
  }

  etiquetaRol(): string {
    const rol = this.auth.usuario()?.rol?.nombre ?? 'CLIENTE';
    const etiquetas: Record<string, string> = {
      VISITANTE: 'Visitante',
      CLIENTE: 'Cliente',
      AGRONOMO: 'Agrónomo',
      ADMIN: 'Administrador',
    };
    return etiquetas[rol] ?? rol;
  }

  claseEstado(estado: string): string {
    const mapa: Record<string, string> = {
      PENDIENTE: 'badge-warn',
      PAGADO: 'badge-brand',
      EN_PROCESO: 'badge-brand',
      ENVIADO: 'badge-brand',
      ENTREGADO: 'badge-neutral',
      CANCELADO: 'badge-danger',
    };
    return mapa[estado] ?? 'badge-neutral';
  }
}
