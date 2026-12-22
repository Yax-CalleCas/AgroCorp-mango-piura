import { Component, HostListener, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, Router } from '@angular/router';
import { AuthService } from '../core/services/auth.service';
import { CarritoService } from '../core/services/carrito.service';
import { IconComponent } from '../shared/ui/icon.component';

interface EnlaceNav {
  ruta: string;
  etiqueta: string;
  /** F4: visible solo para ADMIN, AGRONOMO o CAJERO. */
  soloPanel?: boolean;
  soloSesion?: boolean;
}

/**
 * Barra de navegación corporativa: glass sutil, accesos por rol,
 * contador de carrito y menú de cuenta.
 */
@Component({
  selector: 'app-navbar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, IconComponent],
  host: {
    '(document:click)': 'cerrarMenus()',
    '(document:keydown.escape)': 'cerrarMenus()',
  },
  template: `
    <header
      class="sticky top-0 z-40 border-b border-ink-200/70 bg-white/80 backdrop-blur-xl supports-[backdrop-filter]:bg-white/65"
    >
      <div class="container-page flex h-[68px] items-center justify-between gap-4">
        <!-- Marca -->
        <a
          routerLink="/"
          class="group flex items-center gap-2.5"
          aria-label="AgroCorp Piura, inicio"
          (click)="cerrarMenus()"
        >
          <span
            class="relative flex h-9 w-9 items-center justify-center rounded-[11px] bg-gradient-to-br from-brand-600 to-brand-900 text-white shadow-[0_8px_18px_-8px_rgba(4,120,87,0.8)] ring-1 ring-inset ring-white/20"
            aria-hidden="true"
          >
            <app-icon name="mango" [tamano]="19" />
          </span>
          <span class="leading-none">
            <span class="block font-display text-[15px] font-semibold tracking-tight text-ink-900">
              AgroCorp
            </span>
            <span class="mt-1 block text-[10px] font-bold uppercase tracking-[0.22em] text-brand-700">
              Piura
            </span>
          </span>
        </a>

        <!-- Navegación escritorio -->
        <nav class="hidden items-center gap-0.5 lg:flex" aria-label="Navegación principal">
          @for (enlace of enlacesVisibles(); track enlace.ruta) {
            <a
              [routerLink]="enlace.ruta"
              routerLinkActive="bg-brand-50 text-brand-800 ring-1 ring-inset ring-brand-600/10"
              [routerLinkActiveOptions]="{ exact: enlace.ruta === '/' }"
              class="rounded-lg px-3 py-2 text-[13px] font-medium text-ink-600 transition duration-200 hover:bg-ink-100/80 hover:text-ink-900"
            >
              {{ enlace.etiqueta }}
            </a>
          }
        </nav>

        <!-- Acciones -->
        <div class="flex items-center gap-1.5">
          <!-- Carrito -->
          @if (auth.autenticado()) {
            <a
              routerLink="/carrito"
              class="tooltip relative flex h-10 w-10 items-center justify-center rounded-xl text-ink-600 transition hover:bg-ink-100 hover:text-ink-900"
              data-tip="Mi pedido"
              aria-label="Carrito de compras"
            >
              <app-icon name="cart" [tamano]="19" />
              @if (carrito.totalItems() > 0) {
                <span
                  class="absolute right-1 top-1 flex h-[17px] min-w-[17px] items-center justify-center rounded-full bg-brand-700 px-1 text-[10px] font-bold leading-none text-white ring-2 ring-white"
                >
                  {{ carrito.totalItems() > 99 ? '99+' : carrito.totalItems() }}
                </span>
              }
            </a>
          }

          @if (auth.autenticado()) {
            <!-- Menú de cuenta -->
            <div class="relative" (click)="$event.stopPropagation()">
              <button
                type="button"
                class="flex h-10 items-center gap-2 rounded-xl border border-transparent pl-1 pr-2 transition hover:border-ink-200 hover:bg-white"
                (click)="menuCuenta.set(!menuCuenta())"
                [attr.aria-expanded]="menuCuenta()"
                aria-haspopup="menu"
              >
                <span
                  class="flex h-8 w-8 items-center justify-center rounded-full bg-gradient-to-br from-brand-100 to-brand-200 text-[12px] font-bold text-brand-900 ring-1 ring-inset ring-brand-600/10"
                >
                  {{ inicial() }}
                </span>
                <span class="hidden max-w-24 truncate text-[13px] font-semibold text-ink-700 sm:block">
                  {{ auth.nombreCorto() }}
                </span>
                <app-icon
                  name="chevron-down"
                  [tamano]="14"
                  class="hidden text-ink-400 transition sm:block"
                  [class.rotate-180]="menuCuenta()"
                />
              </button>

              @if (menuCuenta()) {
                <div
                  class="absolute right-0 mt-2 w-64 origin-top-right animate-scale-in overflow-hidden rounded-xl border border-ink-200 bg-white p-1.5 shadow-[0_24px_50px_-20px_rgba(15,23,42,0.35)]"
                  role="menu"
                >
                  <div class="border-b border-ink-100 px-3 py-2.5">
                    <p class="truncate text-[13px] font-semibold text-ink-900">
                      {{ auth.usuario()?.nombre }}
                    </p>
                    <p class="mt-0.5 truncate text-[11px] text-ink-500">{{ auth.usuario()?.email }}</p>
                    <span class="badge-brand mt-2">{{ etiquetaRol() }}</span>
                  </div>

                  <a
                    routerLink="/perfil"
                    class="mt-1 flex items-center gap-2.5 rounded-lg px-3 py-2 text-[13px] font-medium text-ink-600 transition hover:bg-ink-50 hover:text-ink-900"
                    role="menuitem"
                    (click)="cerrarMenus()"
                  >
                    <app-icon name="user" [tamano]="16" class="text-ink-400" />
                    Mi perfil
                  </a>
                  <a
                    routerLink="/pedidos"
                    class="flex items-center gap-2.5 rounded-lg px-3 py-2 text-[13px] font-medium text-ink-600 transition hover:bg-ink-50 hover:text-ink-900"
                    role="menuitem"
                    (click)="cerrarMenus()"
                  >
                    <app-icon name="package" [tamano]="16" class="text-ink-400" />
                    Mis pedidos
                  </a>
                  @if (auth.puedePanel()) {
                    <a
                      [routerLink]="auth.rutaPanel() ?? '/admin'"
                      class="flex items-center gap-2.5 rounded-lg px-3 py-2 text-[13px] font-medium text-ink-600 transition hover:bg-ink-50 hover:text-ink-900"
                      role="menuitem"
                      (click)="cerrarMenus()"
                    >
                      <app-icon name="dashboard" [tamano]="16" class="text-ink-400" />
                      {{ auth.etiquetaPanel() }}
                    </a>
                  }
                  <div class="my-1 h-px bg-ink-100"></div>
                  <button
                    type="button"
                    class="flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-left text-[13px] font-medium text-danger-700 transition hover:bg-danger-50"
                    role="menuitem"
                    (click)="salir()"
                  >
                    <app-icon name="logout" [tamano]="16" />
                    Cerrar sesión
                  </button>
                </div>
              }
            </div>
          } @else {
            <a routerLink="/auth/login" class="btn-ghost btn-sm hidden sm:inline-flex">
              Ingresar
            </a>
            <a routerLink="/auth/registro" class="btn-primary btn-sm hidden sm:inline-flex">
              Crear cuenta
            </a>
          }

          <!-- Botón menú móvil -->
          <button
            type="button"
            class="flex h-10 w-10 items-center justify-center rounded-xl text-ink-600 transition hover:bg-ink-100 lg:hidden"
            (click)="menuAbierto.set(!menuAbierto()); $event.stopPropagation()"
            [attr.aria-expanded]="menuAbierto()"
            aria-label="Abrir menú"
          >
            <app-icon [name]="menuAbierto() ? 'x' : 'menu'" [tamano]="21" />
          </button>
        </div>
      </div>

      <!-- Menú móvil -->
      @if (menuAbierto()) {
        <nav
          class="animate-fade-in border-t border-ink-200/70 bg-white/95 backdrop-blur-xl lg:hidden"
          aria-label="Navegación móvil"
        >
          <div class="container-page flex flex-col gap-0.5 py-4">
            @for (enlace of enlacesVisibles(); track enlace.ruta) {
              <a
                [routerLink]="enlace.ruta"
                routerLinkActive="bg-brand-50 text-brand-800"
                [routerLinkActiveOptions]="{ exact: enlace.ruta === '/' }"
                class="rounded-lg px-3 py-2.5 text-sm font-medium text-ink-700 transition hover:bg-ink-100"
                (click)="menuAbierto.set(false)"
              >
                {{ enlace.etiqueta }}
              </a>
            }

            <div class="mt-3 flex flex-col gap-2 border-t border-ink-200/70 pt-4">
              @if (auth.autenticado()) {
                <div class="mb-1 flex items-center gap-3 px-1">
                  <span
                    class="flex h-9 w-9 items-center justify-center rounded-full bg-brand-100 text-xs font-bold text-brand-800"
                  >
                    {{ inicial() }}
                  </span>
                  <div class="min-w-0">
                    <p class="truncate text-sm font-semibold text-ink-900">
                      {{ auth.usuario()?.nombre }}
                    </p>
                    <p class="truncate text-xs text-ink-500">{{ auth.usuario()?.email }}</p>
                  </div>
                </div>
                <a routerLink="/perfil" class="btn-secondary" (click)="menuAbierto.set(false)">
                  <app-icon name="user" [tamano]="16" />
                  Mi perfil
                </a>
                @if (auth.puedePanel()) {
                  <a
                    [routerLink]="auth.rutaPanel() ?? '/admin'"
                    class="btn-secondary"
                    (click)="menuAbierto.set(false)"
                  >
                    <app-icon name="dashboard" [tamano]="16" />
                    {{ auth.etiquetaPanel() }}
                  </a>
                }
                <button type="button" class="btn-secondary" (click)="salir()">
                  <app-icon name="logout" [tamano]="16" />
                  Cerrar sesión
                </button>
              } @else {
                <a routerLink="/auth/login" class="btn-secondary" (click)="menuAbierto.set(false)">
                  Ingresar
                </a>
                <a routerLink="/auth/registro" class="btn-primary" (click)="menuAbierto.set(false)">
                  Crear cuenta
                </a>
              }
            </div>
          </div>
        </nav>
      }
    </header>
  `,
})
export class NavbarComponent {
  readonly auth = inject(AuthService);
  readonly carrito = inject(CarritoService);
  private readonly router = inject(Router);

  readonly menuAbierto = signal(false);
  readonly menuCuenta = signal(false);

  private readonly todosLosEnlaces: EnlaceNav[] = [
    { ruta: '/', etiqueta: 'Inicio' },
    { ruta: '/variedades', etiqueta: 'Variedades' },
    { ruta: '/insumos', etiqueta: 'Insumos' },
    { ruta: '/asesoramiento', etiqueta: 'Asesoramiento' },
    { ruta: '/chat', etiqueta: 'Asesor IA', soloSesion: true },
    { ruta: '/pedidos', etiqueta: 'Mis pedidos', soloSesion: true },
    { ruta: '/admin', etiqueta: 'Panel de gestión', soloPanel: true },
  ];

  @HostListener('window:resize')
  alRedimensionar(): void {
    if (window.innerWidth >= 1024) {
      this.menuAbierto.set(false);
    }
  }

  enlacesVisibles(): EnlaceNav[] {
    return this.todosLosEnlaces.filter((e) => {
      if (e.soloPanel) {
        return this.auth.puedePanel();
      }
      if (e.soloSesion) {
        return this.auth.autenticado();
      }
      return true;
    });
  }

  etiquetaRol(): string {
    const rol = this.auth.usuario()?.rol?.nombre ?? 'CLIENTE';
    const etiquetas: Record<string, string> = {
      VISITANTE: 'Visitante',
      CLIENTE: 'Cliente',
      AGRONOMO: 'Agrónomo',
      ADMIN: 'Administrador',
      CAJERO: 'Cajero',
    };
    return etiquetas[rol] ?? rol;
  }

  inicial(): string {
    return (this.auth.usuario()?.nombre ?? '?').charAt(0).toUpperCase();
  }

  cerrarMenus(): void {
    this.menuCuenta.set(false);
  }

  salir(): void {
    this.menuAbierto.set(false);
    this.menuCuenta.set(false);
    this.auth.cerrarSesion();
    void this.router.navigate(['/']);
  }
}
