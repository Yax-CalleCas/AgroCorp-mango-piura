import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet, Router, NavigationEnd } from '@angular/router';
import { filter, map, startWith } from 'rxjs';
import { toSignal } from '@angular/core/rxjs-interop';
import { AuthService } from '../core/services/auth.service';
import { Rol } from '../core/models/api.models';
import { ToastHostComponent } from '../shared/ui/toast-host.component';
import { ConfirmHostComponent } from '../shared/ui/confirm-host.component';
import { IconComponent } from '../shared/ui/icon.component';

interface EnlaceAdmin {
  ruta: string;
  etiqueta: string;
  icono: string;
  descripcion: string;
  /** F4: roles que ven y pueden abrir el enlace. */
  roles: Rol[];
}

const ROLES_CATALOGO: Rol[] = ['ADMIN', 'AGRONOMO'];

/**
 * Layout exclusivo del panel de administración: sidebar oscuro, barra superior
 * contextual y área de contenido densa.
 */
@Component({
  selector: 'app-admin-layout',
  standalone: true,
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    ToastHostComponent,
    ConfirmHostComponent,
    IconComponent,
  ],
  host: {
    '(document:keydown.escape)': 'menuAbierto.set(false)',
  },
  template: `
    <div class="min-h-screen bg-ink-50 lg:flex">
      <!-- Backdrop móvil -->
      @if (menuAbierto()) {
        <button
          type="button"
          class="fixed inset-0 z-40 bg-ink-950/50 backdrop-blur-[2px] lg:hidden"
          aria-label="Cerrar menú"
          (click)="menuAbierto.set(false)"
        ></button>
      }

      <!-- Sidebar -->
      <aside
        class="fixed inset-y-0 left-0 z-50 flex w-[268px] flex-col border-r border-white/5 bg-ink-950 text-white transition-transform duration-300 lg:translate-x-0"
        [class.-translate-x-full]="!menuAbierto()"
        aria-label="Navegación de administración"
      >
        <div
          class="pointer-events-none absolute inset-x-0 top-0 h-64 bg-gradient-to-b from-brand-900/40 to-transparent"
          aria-hidden="true"
        ></div>

        <!-- Marca -->
        <div class="relative flex h-[68px] items-center gap-3 border-b border-white/[0.07] px-5">
          <span
            class="flex h-9 w-9 items-center justify-center rounded-[11px] bg-gradient-to-br from-brand-500 to-brand-800 text-white ring-1 ring-inset ring-white/20"
            aria-hidden="true"
          >
            <app-icon name="mango" [tamano]="19" />
          </span>
          <div class="leading-none">
            <p class="font-display text-[15px] font-semibold tracking-tight">AgroCorp</p>
            <p class="mt-1 text-[10px] font-bold uppercase tracking-[0.22em] text-brand-400">
              Administración
            </p>
          </div>
          <button
            type="button"
            class="ml-auto flex h-9 w-9 items-center justify-center rounded-lg text-ink-400 transition hover:bg-white/10 hover:text-white lg:hidden"
            (click)="menuAbierto.set(false)"
            aria-label="Cerrar menú"
          >
            <app-icon name="x" [tamano]="18" />
          </button>
        </div>

        <!-- Navegación -->
        <nav class="relative flex-1 space-y-1 overflow-y-auto px-3 py-4">
          <p class="px-3 pb-2 text-[10px] font-bold uppercase tracking-[0.16em] text-ink-500">
            Operación
          </p>
          @for (enlace of enlaces(); track enlace.ruta) {
            <a
              [routerLink]="enlace.ruta"
              routerLinkActive="bg-white/[0.08] text-white shadow-[inset_0_1px_0_rgba(255,255,255,0.06)]"
              [routerLinkActiveOptions]="{ exact: enlace.ruta === '/admin' }"
              class="group relative flex items-start gap-3 rounded-xl px-3 py-2.5 text-ink-400 transition duration-200 hover:bg-white/[0.05] hover:text-white"
              (click)="menuAbierto.set(false)"
            >
              <span
                class="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-white/[0.04] text-ink-400 transition group-hover:bg-brand-600/20 group-hover:text-brand-300"
              >
                <app-icon [name]="enlace.icono" [tamano]="15" />
              </span>
              <span class="min-w-0 flex-1">
                <span class="block text-[13px] font-semibold leading-tight">{{ enlace.etiqueta }}</span>
                <span class="mt-1 block truncate text-[11px] leading-tight text-ink-500">
                  {{ enlace.descripcion }}
                </span>
              </span>
            </a>
          }
        </nav>

        <!-- Pie del sidebar -->
        <div class="relative border-t border-white/[0.07] p-3">
          <a
            routerLink="/"
            class="flex items-center gap-2.5 rounded-xl px-3 py-2.5 text-[12px] font-medium text-ink-400 transition hover:bg-white/[0.05] hover:text-white"
          >
            <app-icon name="arrow-left" [tamano]="15" />
            Volver al sitio público
          </a>
          <div class="mt-2 flex items-center gap-2 rounded-xl bg-white/[0.04] px-3 py-2.5">
            <span class="relative flex h-2 w-2">
              <span class="absolute inline-flex h-full w-full rounded-full bg-brand-400 opacity-75 animate-ping"></span>
              <span class="relative inline-flex h-2 w-2 rounded-full bg-brand-500"></span>
            </span>
            <span class="text-[11px] text-ink-400">Sistema operativo · v2.0</span>
          </div>
        </div>
      </aside>

      <!-- Contenido -->
      <div class="flex min-w-0 flex-1 flex-col lg:pl-[268px]">
        <!-- Barra superior -->
        <header
          class="sticky top-0 z-30 flex h-[68px] items-center justify-between gap-3 border-b border-ink-200/70 bg-white/80 px-4 backdrop-blur-xl sm:px-6"
        >
          <div class="flex min-w-0 items-center gap-3">
            <button
              type="button"
              class="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl text-ink-600 transition hover:bg-ink-100 lg:hidden"
              (click)="menuAbierto.set(!menuAbierto())"
              [attr.aria-expanded]="menuAbierto()"
              aria-label="Abrir menú de administración"
            >
              <app-icon name="menu" [tamano]="20" />
            </button>

            <div class="min-w-0">
              <div class="flex items-center gap-2 text-[11px] font-medium text-ink-400">
                <span>Administración</span>
                <app-icon name="chevron-right" [tamano]="11" />
                <span class="truncate text-brand-700">{{ tituloPagina() }}</span>
              </div>
              <p class="truncate font-display text-[15px] font-semibold tracking-tight text-ink-900">
                {{ tituloPagina() }}
              </p>
            </div>
          </div>

          <div class="flex shrink-0 items-center gap-2">
            <a
              routerLink="/"
              class="btn-ghost btn-sm hidden !px-2.5 sm:inline-flex"
              aria-label="Ver tienda"
            >
              <app-icon name="external" [tamano]="15" />
              <span class="hidden md:inline">Ver tienda</span>
            </a>

            <div class="mx-1 hidden h-7 w-px bg-ink-200 sm:block"></div>

            <div class="hidden text-right sm:block">
              <span class="block max-w-40 truncate text-[12px] font-semibold text-ink-900">
                {{ auth.usuario()?.nombre }}
              </span>
              <span class="block text-[10px] font-bold uppercase tracking-wider text-brand-700">
                {{ auth.usuario()?.rol?.nombre }}
              </span>
            </div>
            <span
              class="flex h-9 w-9 items-center justify-center rounded-full bg-gradient-to-br from-brand-100 to-brand-200 text-[12px] font-bold text-brand-900 ring-1 ring-inset ring-brand-600/10"
            >
              {{ inicial() }}
            </span>
            <button
              type="button"
              class="tooltip flex h-9 w-9 items-center justify-center rounded-xl text-ink-500 transition hover:bg-danger-50 hover:text-danger-700"
              (click)="auth.cerrarSesion()"
              aria-label="Cerrar sesión"
              data-tip="Cerrar sesión"
            >
              <app-icon name="logout" [tamano]="17" />
            </button>
          </div>
        </header>

        <main class="flex-1 px-4 py-6 sm:px-6 sm:py-8">
          <router-outlet />
        </main>

        <footer class="border-t border-ink-200/70 bg-white px-6 py-4 text-[11px] text-ink-400">
          <div class="flex flex-wrap items-center justify-between gap-2">
            <span>AgroCorp Piura · Consola de administración</span>
            <span>Piura, Perú · {{ anio }}</span>
          </div>
        </footer>
      </div>
    </div>

    <app-toast-host />
    <app-confirm-host />
  `,
})
export class AdminLayoutComponent {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly menuAbierto = signal(false);
  readonly anio = new Date().getFullYear();

  readonly enlacesTodos: EnlaceAdmin[] = [
    { ruta: '/admin', etiqueta: 'Dashboard', icono: 'dashboard', descripcion: 'Métricas del negocio', roles: ['ADMIN'] },
    { ruta: '/admin/insumos', etiqueta: 'Insumos', icono: 'flask', descripcion: 'Catálogo y stock', roles: ROLES_CATALOGO },
    { ruta: '/admin/variedades', etiqueta: 'Variedades', icono: 'mango', descripcion: 'Fichas técnicas', roles: ROLES_CATALOGO },
    { ruta: '/admin/etapas', etiqueta: 'Etapas fenológicas', icono: 'sprout', descripcion: 'Ciclo de cultivo', roles: ROLES_CATALOGO },
    { ruta: '/admin/plagas', etiqueta: 'Plagas y enfermedades', icono: 'bug', descripcion: 'Base fitosanitaria', roles: ROLES_CATALOGO },
    { ruta: '/admin/caja', etiqueta: 'Caja de tienda', icono: 'wallet', descripcion: 'Cobros en tienda', roles: ['ADMIN', 'CAJERO'] },
    { ruta: '/admin/pagos', etiqueta: 'Conciliación de pagos', icono: 'shield-check', descripcion: 'Transferencias y QR', roles: ['ADMIN'] },
    { ruta: '/admin/pedidos', etiqueta: 'Pedidos', icono: 'package', descripcion: 'Estados y pagos', roles: ['ADMIN'] },
    { ruta: '/admin/usuarios', etiqueta: 'Usuarios', icono: 'users', descripcion: 'Roles y accesos', roles: ['ADMIN'] },
    { ruta: '/admin/bloqueados', etiqueta: 'Cuentas bloqueadas', icono: 'lock', descripcion: 'Bloqueos y desbloqueos', roles: ['ADMIN'] },
    { ruta: '/admin/dlq', etiqueta: 'Mensajes DLQ', icono: 'refresh', descripcion: 'Reproceso de eventos', roles: ['ADMIN'] },
    { ruta: '/admin/calificaciones', etiqueta: 'Calificaciones', icono: 'star', descripcion: 'Reseñas de clientes', roles: ['ADMIN'] },
  ];

  /** F4: solo se muestran los enlaces permitidos para el rol de la sesión. */
  readonly enlaces = computed(() => {
    const rol = this.auth.rol();
    if (!rol) {
      return [];
    }
    return this.enlacesTodos.filter((enlace) => enlace.roles.includes(rol));
  });

  /** Ruta activa, usada para el título contextual de la barra superior. */
  private readonly urlActual = toSignal(
    this.router.events.pipe(
      filter((e): e is NavigationEnd => e instanceof NavigationEnd),
      map((e) => e.urlAfterRedirects),
      startWith(this.router.url),
    ),
    { initialValue: this.router.url },
  );

  readonly tituloPagina = computed(() => {
    const url = this.urlActual().split('?')[0];
    if (url === '/admin' || url === '/admin/') return 'Dashboard general';
    const enlace = this.enlaces().find((e) => e.ruta !== '/admin' && url.startsWith(e.ruta));
    return enlace?.etiqueta ?? 'Gestión del sistema';
  });

  inicial(): string {
    return (this.auth.usuario()?.nombre ?? 'A').charAt(0).toUpperCase();
  }
}
