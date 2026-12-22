import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AdminService } from '../../core/services/chat.service';
import { NotificationService } from '../../core/services/notification.service';
import { Dashboard, Rol, UsuarioAdmin } from '../../core/models/api.models';
import { SolesPipe, FechaPipe } from '../../shared/pipes/formato.pipes';
import { IconComponent } from '../../shared/ui/icon.component';
import { ConfirmService } from '../../shared/ui/confirm.service';

/**
 * Dashboard de administración: KPIs, distribución de pedidos,
 * stock bajo y gestión de usuarios/roles.
 */
@Component({
  selector: 'app-admin-page',
  standalone: true,
  imports: [RouterLink, SolesPipe, FechaPipe, IconComponent],
  template: `
    <div class="space-y-6">
      <!-- Encabezado -->
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <p class="text-[11px] font-semibold uppercase tracking-[0.14em] text-brand-700">
            Resumen operativo
          </p>
          <h1 class="mt-1 font-display text-[26px] font-semibold tracking-tight text-ink-900">
            Dashboard general
          </h1>
          <p class="mt-1 text-[13px] text-ink-500">
            Métricas del negocio y control de accesos en tiempo real.
          </p>
        </div>
        <div class="flex flex-wrap gap-2">
          <a routerLink="/admin/pedidos" class="btn-secondary btn-sm">
            <app-icon name="package" [tamano]="15" />
            Gestionar pedidos
          </a>
          <a routerLink="/admin/insumos" class="btn-primary btn-sm">
            <app-icon name="plus" [tamano]="15" />
            Nuevo insumo
          </a>
        </div>
      </div>

      @if (cargando()) {
        <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          @for (n of [1, 2, 3, 4]; track n) {
            <div class="card p-5">
              <div class="skeleton h-3 w-24"></div>
              <div class="skeleton mt-3 h-8 w-32"></div>
              <div class="skeleton mt-3 h-3 w-20"></div>
            </div>
          }
        </div>
      } @else {
        <!-- KPIs -->
        <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <!-- Ventas -->
          <div class="card group relative overflow-hidden p-5 transition duration-300 hover:shadow-[var(--shadow-lift)]">
            <div class="absolute inset-x-0 top-0 h-0.5 bg-gradient-to-r from-brand-500 to-brand-300"></div>
            <div class="flex items-start justify-between">
              <div>
                <p class="text-[10px] font-bold uppercase tracking-[0.12em] text-ink-400">
                  Ventas totales
                </p>
                <p class="mt-2 font-display text-[26px] font-semibold leading-none tabular-nums text-ink-900">
                  {{ dashboard()?.ventasTotales ?? 0 | soles }}
                </p>
              </div>
              <span
                class="flex h-10 w-10 items-center justify-center rounded-xl bg-brand-50 text-brand-700 ring-1 ring-inset ring-brand-600/10"
              >
                <app-icon name="trending-up" [tamano]="19" />
              </span>
            </div>
            <p class="mt-3 flex items-center gap-1.5 text-[11px] text-ink-500">
              <app-icon name="wallet" [tamano]="12" class="text-ink-400" />
              Facturación acumulada registrada
            </p>
          </div>

          <!-- Pedidos -->
          <div class="card group relative overflow-hidden p-5 transition duration-300 hover:shadow-[var(--shadow-lift)]">
            <div class="flex items-start justify-between">
              <div>
                <p class="text-[10px] font-bold uppercase tracking-[0.12em] text-ink-400">
                  Pedidos
                </p>
                <p class="mt-2 font-display text-[26px] font-semibold leading-none tabular-nums text-ink-900">
                  {{ dashboard()?.totalPedidos ?? 0 }}
                </p>
              </div>
              <span
                class="flex h-10 w-10 items-center justify-center rounded-xl bg-ink-100 text-ink-600 ring-1 ring-inset ring-ink-900/5"
              >
                <app-icon name="package" [tamano]="19" />
              </span>
            </div>
            <a
              routerLink="/admin/pedidos"
              class="mt-3 inline-flex items-center gap-1.5 text-[11px] font-semibold text-warn-700 transition hover:gap-2"
            >
              <span class="inline-flex h-1.5 w-1.5 rounded-full bg-warn-500"></span>
              {{ dashboard()?.pedidosPendientes ?? 0 }}
              {{ (dashboard()?.pedidosPendientes ?? 0) === 1 ? 'pendiente' : 'pendientes' }}
              <app-icon name="arrow-right" [tamano]="11" />
            </a>
          </div>

          <!-- Usuarios -->
          <div class="card group relative overflow-hidden p-5 transition duration-300 hover:shadow-[var(--shadow-lift)]">
            <div class="flex items-start justify-between">
              <div>
                <p class="text-[10px] font-bold uppercase tracking-[0.12em] text-ink-400">
                  Usuarios
                </p>
                <p class="mt-2 font-display text-[26px] font-semibold leading-none tabular-nums text-ink-900">
                  {{ dashboard()?.totalUsuarios ?? 0 }}
                </p>
              </div>
              <span
                class="flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-50 text-indigo-600 ring-1 ring-inset ring-indigo-600/10"
              >
                <app-icon name="users" [tamano]="19" />
              </span>
            </div>
            <a
              routerLink="/admin/usuarios"
              class="mt-3 inline-flex items-center gap-1.5 text-[11px] font-semibold text-ink-500 transition hover:gap-2 hover:text-brand-700"
            >
              Gestionar roles
              <app-icon name="arrow-right" [tamano]="11" />
            </a>
          </div>

          <!-- Valoración -->
          <div class="card group relative overflow-hidden p-5 transition duration-300 hover:shadow-[var(--shadow-lift)]">
            <div class="flex items-start justify-between">
              <div>
                <p class="text-[10px] font-bold uppercase tracking-[0.12em] text-ink-400">
                  Valoración media
                </p>
                <p class="mt-2 flex items-baseline gap-1 font-display text-[26px] font-semibold leading-none tabular-nums text-ink-900">
                  {{ dashboard()?.promedioCalificaciones ?? 0 }}
                  <app-icon name="star-filled" [tamano]="14" class="text-gold-400" />
                </p>
              </div>
              <span
                class="flex h-10 w-10 items-center justify-center rounded-xl bg-warn-50 text-warn-700 ring-1 ring-inset ring-warn-500/15"
              >
                <app-icon name="star" [tamano]="19" />
              </span>
            </div>
            <p class="mt-3 flex items-center gap-1.5 text-[11px] text-ink-500">
              <app-icon name="alert" [tamano]="12" [class]="(dashboard()?.productosStockBajo ?? 0) > 0 ? 'text-danger-500' : 'text-ink-400'" />
              {{ dashboard()?.productosStockBajo ?? 0 }}
              {{ (dashboard()?.productosStockBajo ?? 0) === 1 ? 'producto con stock bajo' : 'productos con stock bajo' }}
            </p>
          </div>
        </div>

        <!-- Distribución + stock -->
        <div class="grid gap-5 xl:grid-cols-[1.35fr_1fr]">
          <div class="card overflow-hidden">
            <div class="flex items-center justify-between border-b border-ink-100 px-5 py-4">
              <h2 class="flex items-center gap-2 text-[11px] font-bold uppercase tracking-[0.12em] text-ink-900">
                <app-icon name="layers" [tamano]="14" class="text-brand-600" />
                Pedidos por estado
              </h2>
              <span class="badge-neutral">{{ estados().length }} estados</span>
            </div>

            <div class="p-5">
              @if (estados().length === 0) {
                <p class="py-8 text-center text-[12px] text-ink-400">
                  Aún no hay pedidos registrados.
                </p>
              } @else {
                <div class="space-y-3.5">
                  @for (estado of estados(); track estado.clave) {
                    <div>
                      <div class="flex items-center justify-between text-[11px]">
                        <span class="flex items-center gap-2 font-medium text-ink-700">
                          <span class="h-2 w-2 rounded-full" [class]="colorPunto(estado.clave)"></span>
                          {{ etiquetaEstado(estado.clave) }}
                        </span>
                        <span class="font-semibold tabular-nums text-ink-900">
                          {{ estado.valor }}
                          <span class="ml-1 font-normal text-ink-400">
                            ({{ porcentaje(estado.valor) }}%)
                          </span>
                        </span>
                      </div>
                      <div class="mt-1.5 h-1.5 overflow-hidden rounded-full bg-ink-100">
                        <div
                          class="h-full rounded-full transition-all duration-700"
                          [class]="colorBarra(estado.clave)"
                          [style.width.%]="porcentaje(estado.valor)"
                        ></div>
                      </div>
                    </div>
                  }
                </div>
              }
            </div>
          </div>

          <div class="card overflow-hidden">
            <div class="border-b border-ink-100 px-5 py-4">
              <h2 class="flex items-center gap-2 text-[11px] font-bold uppercase tracking-[0.12em] text-ink-900">
                <app-icon name="activity" [tamano]="14" class="text-brand-600" />
                Accesos rápidos
              </h2>
            </div>
            <div class="grid grid-cols-2 gap-2 p-3">
              @for (acceso of accesos; track acceso.ruta) {
                <a
                  [routerLink]="acceso.ruta"
                  class="group flex flex-col gap-2 rounded-xl border border-ink-200/70 p-3 transition duration-200 hover:border-brand-300 hover:bg-brand-50/50"
                >
                  <span
                    class="flex h-8 w-8 items-center justify-center rounded-lg bg-ink-100 text-ink-500 transition group-hover:bg-brand-700 group-hover:text-white"
                  >
                    <app-icon [name]="acceso.icono" [tamano]="15" />
                  </span>
                  <span class="text-[11px] font-semibold leading-tight text-ink-800">
                    {{ acceso.etiqueta }}
                  </span>
                </a>
              }
            </div>
          </div>
        </div>

        <!-- Usuarios -->
        <div class="table-wrap overflow-hidden">
          <div class="flex flex-wrap items-center justify-between gap-3 border-b border-ink-200/70 px-5 py-4">
            <div>
              <h2 class="flex items-center gap-2 text-[11px] font-bold uppercase tracking-[0.12em] text-ink-900">
                <app-icon name="users" [tamano]="14" class="text-brand-600" />
                Usuarios del sistema
              </h2>
              <p class="mt-0.5 text-[11px] text-ink-400">
                {{ usuarios().length }} cuentas en la vista actual
              </p>
            </div>

            <select
              class="field !w-auto !min-h-0 !py-1.5 text-[11px]"
              [value]="filtroRol()"
              (change)="cambiarFiltro($any($event.target).value)"
              aria-label="Filtrar por rol"
            >
              <option value="">Todos los roles</option>
              <option value="CLIENTE">Clientes</option>
              <option value="AGRONOMO">Agrónomos</option>
              <option value="CAJERO">Cajeros</option>
              <option value="ADMIN">Administradores</option>
            </select>
          </div>

          <div class="overflow-x-auto">
            <table class="data-table min-w-[720px]">
              <thead>
                <tr>
                  <th>Usuario</th>
                  <th>Rol</th>
                  <th>Estado</th>
                  <th>Registro</th>
                  <th class="!text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                @for (usuario of usuarios(); track usuario.id) {
                  <tr>
                    <td>
                      <div class="flex items-center gap-3">
                        <span
                          class="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-brand-100 to-brand-200 text-[11px] font-bold text-brand-900"
                        >
                          {{ usuario.nombre.charAt(0).toUpperCase() }}
                        </span>
                        <div class="min-w-0">
                          <p class="truncate text-[12px] font-semibold text-ink-900">
                            {{ usuario.nombre }}
                          </p>
                          <p class="truncate text-[11px] text-ink-400">{{ usuario.email }}</p>
                        </div>
                      </div>
                    </td>
                    <td>
                      <select
                        class="field !min-h-0 !w-auto !rounded-lg !py-1 !text-[11px]"
                        [value]="usuario.rol"
                        (change)="cambiarRol(usuario, $any($event.target).value)"
                        [attr.aria-label]="'Rol de ' + usuario.nombre"
                      >
                        @for (rol of roles; track rol) {
                          <option [value]="rol">{{ etiquetaRol(rol) }}</option>
                        }
                      </select>
                    </td>
                    <td>
                      <span [class]="usuario.activo ? 'badge-brand' : 'badge-danger'">
                        {{ usuario.activo ? 'Activo' : 'Inactivo' }}
                      </span>
                    </td>
                    <td class="whitespace-nowrap text-[11px] text-ink-500">
                      {{ usuario.fechaRegistro | fecha }}
                    </td>
                    <td class="text-right">
                      <button
                        type="button"
                        class="inline-flex items-center gap-1 rounded-lg px-2 py-1 text-[11px] font-semibold transition"
                        [class]="
                          usuario.activo
                            ? 'text-danger-700 hover:bg-danger-50'
                            : 'text-brand-700 hover:bg-brand-50'
                        "
                        (click)="alternarEstado(usuario)"
                      >
                        <app-icon [name]="usuario.activo ? 'x' : 'check'" [tamano]="12" />
                        {{ usuario.activo ? 'Desactivar' : 'Activar' }}
                      </button>
                    </td>
                  </tr>
                } @empty {
                  <tr>
                    <td colspan="5" class="!py-12 text-center text-[12px] text-ink-400">
                      No hay usuarios con ese filtro.
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }
    </div>
  `,
})
export class AdminPage implements OnInit {
  private readonly adminService = inject(AdminService);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);

  readonly dashboard = signal<Dashboard | null>(null);
  readonly usuarios = signal<UsuarioAdmin[]>([]);
  readonly cargando = signal(true);
  readonly filtroRol = signal('');

  readonly roles: Rol[] = ['VISITANTE', 'CLIENTE', 'AGRONOMO', 'CAJERO', 'ADMIN'];

  readonly accesos = [
    { ruta: '/admin/insumos', etiqueta: 'Inventario', icono: 'flask' },
    { ruta: '/admin/variedades', etiqueta: 'Variedades', icono: 'mango' },
    { ruta: '/admin/etapas', etiqueta: 'Etapas', icono: 'sprout' },
    { ruta: '/admin/plagas', etiqueta: 'Fitosanitario', icono: 'bug' },
    { ruta: '/admin/caja', etiqueta: 'Caja de tienda', icono: 'wallet' },
    { ruta: '/admin/pagos', etiqueta: 'Conciliación', icono: 'shield-check' },
    { ruta: '/admin/pedidos', etiqueta: 'Pedidos', icono: 'package' },
    { ruta: '/admin/calificaciones', etiqueta: 'Reseñas', icono: 'star' },
  ];

  readonly totalEstados = computed(() =>
    this.estados().reduce((total, e) => total + e.valor, 0),
  );

  estados(): { clave: string; valor: number }[] {
    const mapa = this.dashboard()?.pedidosPorEstado ?? {};
    return Object.entries(mapa)
      .map(([clave, valor]) => ({ clave, valor }))
      .sort((a, b) => b.valor - a.valor);
  }

  porcentaje(valor: number): number {
    const total = this.totalEstados();
    return total > 0 ? Math.round((valor / total) * 100) : 0;
  }

  etiquetaEstado(estado: string): string {
    const etiquetas: Record<string, string> = {
      PENDIENTE: 'Pendiente',
      PAGADO: 'Pagado',
      EN_PROCESO: 'En proceso',
      ENVIADO: 'Enviado',
      ENTREGADO: 'Entregado',
      CANCELADO: 'Cancelado',
    };
    return etiquetas[estado] ?? estado;
  }

  etiquetaRol(rol: string): string {
    const etiquetas: Record<string, string> = {
      VISITANTE: 'Visitante',
      CLIENTE: 'Cliente',
      AGRONOMO: 'Agrónomo',
      CAJERO: 'Cajero',
      ADMIN: 'Administrador',
    };
    return etiquetas[rol] ?? rol;
  }

  colorPunto(estado: string): string {
    const mapa: Record<string, string> = {
      PENDIENTE: 'bg-warn-500',
      PAGADO: 'bg-brand-500',
      EN_PROCESO: 'bg-indigo-500',
      ENVIADO: 'bg-sky-500',
      ENTREGADO: 'bg-ink-400',
      CANCELADO: 'bg-danger-500',
    };
    return mapa[estado] ?? 'bg-ink-400';
  }

  colorBarra(estado: string): string {
    const mapa: Record<string, string> = {
      PENDIENTE: 'bg-gradient-to-r from-warn-500 to-amber-400',
      PAGADO: 'bg-gradient-to-r from-brand-600 to-brand-400',
      EN_PROCESO: 'bg-gradient-to-r from-indigo-600 to-indigo-400',
      ENVIADO: 'bg-gradient-to-r from-sky-600 to-sky-400',
      ENTREGADO: 'bg-gradient-to-r from-ink-500 to-ink-400',
      CANCELADO: 'bg-gradient-to-r from-danger-500 to-red-400',
    };
    return mapa[estado] ?? 'bg-ink-400';
  }

  ngOnInit(): void {
    this.cargar();
  }

  cambiarFiltro(rol: string): void {
    this.filtroRol.set(rol);
    this.cargarUsuarios();
  }

  cambiarRol(usuario: UsuarioAdmin, rol: string): void {
    this.adminService.cambiarRol(usuario.id, rol).subscribe({
      next: () => {
        this.notify.exito(`Rol de ${usuario.nombre} actualizado.`);
        this.cargarUsuarios();
      },
    });
  }

  async alternarEstado(usuario: UsuarioAdmin): Promise<void> {
    const confirmado = await this.confirm.confirmar({
      titulo: usuario.activo ? 'Desactivar cuenta' : 'Activar cuenta',
      mensaje: usuario.activo
        ? `${usuario.nombre} no podrá iniciar sesión mientras la cuenta esté desactivada.`
        : `${usuario.nombre} podrá iniciar sesión nuevamente.`,
      etiquetaConfirmar: usuario.activo ? 'Desactivar' : 'Activar',
      peligro: usuario.activo,
    });
    if (!confirmado) return;

    this.adminService.cambiarEstado(usuario.id, !usuario.activo).subscribe({
      next: () => {
        this.notify.info(`Cuenta ${usuario.activo ? 'desactivada' : 'activada'}.`);
        this.cargarUsuarios();
      },
    });
  }

  private cargar(): void {
    this.cargando.set(true);

    this.adminService.dashboard().subscribe({
      next: (data) => {
        this.dashboard.set(data);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });

    this.cargarUsuarios();
  }

  private cargarUsuarios(): void {
    const rol = this.filtroRol() || undefined;
    this.adminService.usuarios(rol).subscribe((data) => this.usuarios.set(data));
  }
}
