import { Component, HostListener, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import {
  APLICACIONES_CATALOGO,
  CATEGORIAS_CATALOGO,
} from '../core/config/catalogo.config';
import { CONTACTO, SITE } from '../core/config/site.config';
import { AuthService } from '../core/services/auth.service';
import { CarritoService } from '../core/services/carrito.service';
import { IconComponent } from '../shared/ui/icon.component';

interface EnlaceMega {
  etiqueta: string;
  ruta: string;
  queryParams?: Record<string, string>;
  fragment?: string;
}

interface ColumnaMega {
  titulo: string;
  enlaces: EnlaceMega[];
}

interface MenuMega {
  id: 'insumos' | 'cultivos';
  etiqueta: string;
  columnas: ColumnaMega[];
  nota: string;
}

/**
 * Header institucional con barra de confianza, mega menú, carrito, cuenta y
 * navegación móvil. Todo el menú funciona con teclado y se cierra con Escape
 * o al hacer clic fuera del header.
 */
@Component({
  selector: 'app-site-header',
  standalone: true,
  imports: [RouterLink, RouterLinkActive, IconComponent],
  host: {
    '(document:click)': 'cerrarMenus()',
    '(document:keydown.escape)': 'cerrarTodo()',
  },
  template: `
    <div class="sticky top-0 z-50 px-3 pt-3 sm:px-4">
      <!-- Header principal -->
      <header
        class="mx-auto w-full max-w-[1320px] overflow-visible rounded-[1.25rem] border border-white/70 bg-white/80 shadow-[0_18px_44px_-28px_rgba(18,46,34,0.55)] backdrop-blur-xl supports-[backdrop-filter]:bg-white/70"
        (click)="$event.stopPropagation()"
      >
        <div class="container-page flex h-[70px] items-center justify-between gap-3">
          <!-- Marca -->
          <a
            routerLink="/"
            class="group flex shrink-0 items-center gap-2.5"
            [attr.aria-label]="sitio.nombre + ', ir al inicio'"
            (click)="cerrarTodo()"
          >
            <span
              class="relative flex h-10 w-10 items-center justify-center rounded-xl bg-gradient-to-br from-brand-600 via-brand-700 to-brand-950 text-white shadow-[0_10px_20px_-10px_rgba(4,120,87,0.8)] ring-1 ring-inset ring-white/20"
              aria-hidden="true"
            >
              <app-icon name="sprout" [tamano]="21" />
              <span
                class="absolute -right-0.5 -top-0.5 h-2.5 w-2.5 rounded-full bg-gold-400 ring-2 ring-white"
              ></span>
            </span>
            <span class="leading-none">
              <span class="block font-display text-[16px] font-semibold tracking-tight text-ink-900">
                AgroCorp
              </span>
              <span class="mt-1 block text-[10px] font-bold uppercase tracking-[0.24em] text-brand-700">
                Piura
              </span>
            </span>
          </a>

          <!-- Navegación escritorio -->
          <nav class="hidden items-center gap-0.5 lg:flex" aria-label="Navegación principal">
            <a
              routerLink="/"
              routerLinkActive="bg-brand-50 text-brand-800 ring-1 ring-inset ring-brand-600/15"
              [routerLinkActiveOptions]="{ exact: true }"
              class="inline-flex min-h-11 items-center rounded-full px-3 py-2 text-[12px] font-semibold text-ink-600 transition hover:bg-ink-100/80 hover:text-ink-900"
            >
              Inicio
            </a>

            @for (menu of menus; track menu.id) {
              <div class="relative">
                <button
                  type="button"
                  class="inline-flex min-h-11 items-center gap-1 rounded-full px-3 py-2 text-[12px] font-semibold text-ink-600 transition hover:bg-ink-100/80 hover:text-ink-900"
                  [class.bg-brand-50]="menuAbierto() === menu.id"
                  [class.text-brand-800]="menuAbierto() === menu.id"
                  [attr.aria-expanded]="menuAbierto() === menu.id"
                  [attr.aria-controls]="'mega-' + menu.id"
                  aria-haspopup="true"
                  (click)="alternarMenu(menu.id)"
                >
                  {{ menu.etiqueta }}
                  <app-icon
                    name="chevron-down"
                    [tamano]="12"
                    class="transition-transform duration-200"
                    [class.rotate-180]="menuAbierto() === menu.id"
                  />
                </button>

                @if (menuAbierto() === menu.id) {
                  <div
                    [id]="'mega-' + menu.id"
                    class="absolute left-1/2 top-full z-50 mt-1 w-[min(92vw,780px)] -translate-x-1/2 animate-scale-in rounded-2xl border border-ink-200 bg-white p-5 shadow-[0_28px_70px_-24px_rgba(15,23,42,0.35)]"
                  >
                    <div class="grid gap-6 sm:grid-cols-3">
                      @for (columna of menu.columnas; track columna.titulo) {
                        <div>
                          <p class="text-[10px] font-bold uppercase tracking-[0.14em] text-ink-400">
                            {{ columna.titulo }}
                          </p>
                          <ul class="mt-2.5 space-y-0.5">
                            @for (enlace of columna.enlaces; track enlace.etiqueta) {
                              <li>
                                <a
                                  [routerLink]="enlace.ruta"
                                  [queryParams]="enlace.queryParams"
                                  [fragment]="enlace.fragment"
                                  class="block rounded-lg px-2.5 py-2 text-[12px] font-medium text-ink-600 transition hover:bg-brand-50 hover:text-brand-800"
                                  (click)="cerrarTodo()"
                                >
                                  {{ enlace.etiqueta }}
                                </a>
                              </li>
                            }
                          </ul>
                        </div>
                      }
                    </div>
                    <p class="mt-4 border-t border-ink-100 pt-3 text-[10px] leading-relaxed text-ink-400">
                      {{ menu.nota }}
                    </p>
                  </div>
                }
              </div>
            }

            <a
              routerLink="/asesoramiento"
              routerLinkActive="bg-brand-50 text-brand-800 ring-1 ring-inset ring-brand-600/15"
              class="inline-flex min-h-11 items-center rounded-full px-3 py-2 text-[12px] font-semibold text-ink-600 transition hover:bg-ink-100/80 hover:text-ink-900"
            >
              Asesoramiento
            </a>
            <a
              routerLink="/"
              fragment="contacto"
              class="inline-flex min-h-11 items-center rounded-full px-3 py-2 text-[12px] font-semibold text-ink-600 transition hover:bg-ink-100/80 hover:text-ink-900"
              (click)="cerrarTodo()"
            >
              Contacto
            </a>
          </nav>

          <!-- Acciones -->
          <div class="flex shrink-0 items-center gap-1">
            <a
              routerLink="/carrito"
              class="relative flex h-11 w-11 items-center justify-center rounded-full text-ink-600 transition hover:bg-ink-100 hover:text-ink-900"
              aria-label="Carrito de compras"
            >
              <app-icon name="cart" [tamano]="19" />
              @if (carrito.totalItems() > 0) {
                <span
                  class="absolute right-0.5 top-0.5 flex h-[18px] min-w-[18px] items-center justify-center rounded-full bg-brand-700 px-1 text-[10px] font-bold leading-none text-white ring-2 ring-white"
                >
                  {{ carrito.totalItems() > 99 ? '99+' : carrito.totalItems() }}
                </span>
              }
            </a>

            @if (auth.autenticado()) {
              <div class="relative">
                <button
                  type="button"
                  class="flex h-11 items-center gap-2 rounded-full border border-transparent pl-1 pr-2 transition hover:border-ink-200 hover:bg-white"
                  (click)="alternarCuenta()"
                  [attr.aria-expanded]="menuCuenta()"
                  aria-haspopup="menu"
                  [attr.aria-label]="'Menú de cuenta de ' + (auth.usuario()?.nombre ?? 'usuario')"
                >
                  <span
                    class="flex h-8 w-8 items-center justify-center rounded-full bg-gradient-to-br from-brand-100 to-brand-200 text-[12px] font-bold text-brand-900 ring-1 ring-inset ring-brand-600/10"
                  >
                    {{ inicial() }}
                  </span>
                  <span class="hidden max-w-24 truncate text-[12px] font-semibold text-ink-700 sm:block">
                    {{ auth.nombreCorto() }}
                  </span>
                  <app-icon
                    name="chevron-down"
                    [tamano]="12"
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
                      <p class="mt-0.5 truncate text-[11px] text-ink-500">
                        {{ auth.usuario()?.email }}
                      </p>
                      <span class="badge-brand mt-2">{{ etiquetaRol() }}</span>
                    </div>

                    <a
                      routerLink="/perfil"
                      class="mt-1 flex items-center gap-2.5 rounded-lg px-3 py-2.5 text-[12px] font-medium text-ink-600 transition hover:bg-ink-50 hover:text-ink-900"
                      role="menuitem"
                      (click)="cerrarTodo()"
                    >
                      <app-icon name="user" [tamano]="15" class="text-ink-400" />
                      Mi perfil
                    </a>
                    <a
                      routerLink="/pedidos"
                      class="flex items-center gap-2.5 rounded-lg px-3 py-2.5 text-[12px] font-medium text-ink-600 transition hover:bg-ink-50 hover:text-ink-900"
                      role="menuitem"
                      (click)="cerrarTodo()"
                    >
                      <app-icon name="package" [tamano]="15" class="text-ink-400" />
                      Mis pedidos
                    </a>
                    <a
                      routerLink="/chat"
                      class="flex items-center gap-2.5 rounded-lg px-3 py-2.5 text-[12px] font-medium text-ink-600 transition hover:bg-ink-50 hover:text-ink-900"
                      role="menuitem"
                      (click)="cerrarTodo()"
                    >
                      <app-icon name="sparkles" [tamano]="15" class="text-ink-400" />
                      Asesor IA
                    </a>
                    @if (auth.esAdmin()) {
                      <a
                        routerLink="/admin"
                        class="flex items-center gap-2.5 rounded-lg px-3 py-2.5 text-[12px] font-medium text-ink-600 transition hover:bg-ink-50 hover:text-ink-900"
                        role="menuitem"
                        (click)="cerrarTodo()"
                      >
                        <app-icon name="dashboard" [tamano]="15" class="text-ink-400" />
                        Panel de administración
                      </a>
                    }
                    <div class="my-1 h-px bg-ink-100"></div>
                    <button
                      type="button"
                      class="flex w-full items-center gap-2.5 rounded-lg px-3 py-2.5 text-left text-[12px] font-medium text-danger-700 transition hover:bg-danger-50"
                      role="menuitem"
                      (click)="salir()"
                    >
                      <app-icon name="logout" [tamano]="15" />
                      Cerrar sesión
                    </button>
                  </div>
                }
              </div>
            } @else {
              <a routerLink="/auth/login" class="btn-secondary btn-sm hidden sm:inline-flex">
                Ingresar
              </a>
              <a routerLink="/auth/registro" class="btn-primary btn-sm hidden md:inline-flex">
                Crear cuenta
              </a>
            }

            <button
              type="button"
              class="flex h-11 w-11 items-center justify-center rounded-full text-ink-600 transition hover:bg-ink-100 lg:hidden"
              (click)="alternarMovil()"
              [attr.aria-expanded]="menuMovil()"
              aria-controls="menu-movil"
              [attr.aria-label]="menuMovil() ? 'Cerrar menú de navegación' : 'Abrir menú de navegación'"
            >
              <app-icon [name]="menuMovil() ? 'x' : 'menu'" [tamano]="22" />
            </button>
          </div>
        </div>

        <!-- Menú móvil -->
        @if (menuMovil()) {
          <div
            id="menu-movil"
            class="mt-2 max-h-[calc(100dvh-9rem)] overflow-y-auto rounded-[1.25rem] border border-white/70 bg-white/95 shadow-[0_18px_44px_-28px_rgba(18,46,34,0.55)] backdrop-blur-xl lg:hidden"
          >
            <nav class="container-page py-4" aria-label="Navegación móvil">
              <a
                routerLink="/"
                class="flex min-h-11 items-center rounded-lg px-3 text-[13px] font-semibold text-ink-700 transition hover:bg-ink-100"
                (click)="cerrarTodo()"
              >
                Inicio
              </a>

              @for (menu of menus; track menu.id) {
                <div class="border-b border-ink-100">
                  <button
                    type="button"
                    class="flex min-h-11 w-full items-center justify-between rounded-lg px-3 text-left text-[13px] font-semibold text-ink-700 transition hover:bg-ink-100"
                    [attr.aria-expanded]="seccionMovil() === menu.id"
                    [attr.aria-controls]="'movil-' + menu.id"
                    (click)="alternarSeccionMovil(menu.id)"
                  >
                    {{ menu.etiqueta }}
                    <app-icon
                      name="chevron-down"
                      [tamano]="14"
                      class="text-ink-400 transition"
                      [class.rotate-180]="seccionMovil() === menu.id"
                    />
                  </button>

                  @if (seccionMovil() === menu.id) {
                    <div [id]="'movil-' + menu.id" class="animate-fade-in px-2 pb-3">
                      @for (columna of menu.columnas; track columna.titulo) {
                        <p class="mt-3 px-2 text-[10px] font-bold uppercase tracking-[0.14em] text-ink-400">
                          {{ columna.titulo }}
                        </p>
                        <div class="mt-1 grid gap-0.5 xs:grid-cols-2">
                          @for (enlace of columna.enlaces; track enlace.etiqueta) {
                            <a
                              [routerLink]="enlace.ruta"
                              [queryParams]="enlace.queryParams"
                              [fragment]="enlace.fragment"
                              class="flex min-h-11 items-center rounded-lg px-2 text-[12px] font-medium text-ink-600 transition hover:bg-brand-50 hover:text-brand-800"
                              (click)="cerrarTodo()"
                            >
                              {{ enlace.etiqueta }}
                            </a>
                          }
                        </div>
                      }
                    </div>
                  }
                </div>
              }

              <a
                routerLink="/asesoramiento"
                class="flex min-h-11 items-center rounded-lg px-3 text-[13px] font-semibold text-ink-700 transition hover:bg-ink-100"
                (click)="cerrarTodo()"
              >
                Asesoramiento
              </a>
              <a
                routerLink="/"
                fragment="contacto"
                class="flex min-h-11 items-center rounded-lg px-3 text-[13px] font-semibold text-ink-700 transition hover:bg-ink-100"
                (click)="cerrarTodo()"
              >
                Contacto
              </a>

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
                  <a routerLink="/perfil" class="btn-secondary" (click)="cerrarTodo()">
                    <app-icon name="user" [tamano]="16" />
                    Mi perfil
                  </a>
                  <a routerLink="/pedidos" class="btn-secondary" (click)="cerrarTodo()">
                    <app-icon name="package" [tamano]="16" />
                    Mis pedidos
                  </a>
                  @if (auth.esAdmin()) {
                    <a routerLink="/admin" class="btn-secondary" (click)="cerrarTodo()">
                      <app-icon name="dashboard" [tamano]="16" />
                      Panel de administración
                    </a>
                  }
                  <button type="button" class="btn-secondary" (click)="salir()">
                    <app-icon name="logout" [tamano]="16" />
                    Cerrar sesión
                  </button>
                } @else {
                  <a routerLink="/auth/login" class="btn-secondary" (click)="cerrarTodo()">
                    Ingresar
                  </a>
                  <a routerLink="/auth/registro" class="btn-primary" (click)="cerrarTodo()">
                    Crear cuenta
                  </a>
                }
              </div>

              <div class="mt-4 flex items-center gap-3 rounded-xl bg-brand-50/70 px-3 py-2.5">
                <app-icon name="phone" [tamano]="15" class="text-brand-700" />
                <div class="min-w-0 text-[11px]">
                  <p class="font-semibold text-brand-900">{{ contacto.telefono }}</p>
                  <p class="text-brand-700/70">{{ contacto.horario }}</p>
                </div>
              </div>
            </nav>
          </div>
        }
      </header>
    </div>
  `,
})
export class SiteHeaderComponent {
  readonly auth = inject(AuthService);
  readonly carrito = inject(CarritoService);
  readonly sitio = SITE;
  readonly contacto = CONTACTO;

  private readonly router = inject(Router);

  readonly menuAbierto = signal<'insumos' | 'cultivos' | null>(null);
  readonly menuMovil = signal(false);
  readonly menuCuenta = signal(false);
  readonly seccionMovil = signal<'insumos' | 'cultivos' | null>(null);

  readonly menuInsumos: MenuMega = {
    id: 'insumos',
    etiqueta: 'Insumos',
    columnas: [
      {
        titulo: 'Fertilizantes',
        enlaces: CATEGORIAS_CATALOGO.slice(0, 5).map((categoria) => ({
          etiqueta: categoria.etiqueta,
          ruta: '/insumos',
          queryParams: { categoria: categoria.valor },
        })),
      },
      {
        titulo: 'Protección y otros',
        enlaces: CATEGORIAS_CATALOGO.slice(5).map((categoria) => ({
          etiqueta: categoria.etiqueta,
          ruta: '/insumos',
          queryParams: { categoria: categoria.valor },
        })),
      },
      {
        titulo: 'Por aplicación',
        enlaces: [
          ...APLICACIONES_CATALOGO.map((aplicacion) => ({
            etiqueta: aplicacion.etiqueta,
            ruta: '/insumos',
            queryParams: { aplicacion: aplicacion.id },
          })),
          { etiqueta: 'Todo el catálogo', ruta: '/insumos' },
        ],
      },
    ],
    nota: 'Categorías y aplicaciones se basan en los datos registrados. Verifica siempre la ficha técnica antes de aplicar.',
  };

  readonly menuCultivos: MenuMega = {
    id: 'cultivos',
    etiqueta: 'Mango',
    columnas: [
      {
        titulo: 'Mango',
        enlaces: [
          { etiqueta: 'Variedades registradas', ruta: '/variedades' },
          { etiqueta: 'Etapas fenológicas', ruta: '/asesoramiento' },
          { etiqueta: 'Soluciones por etapa', ruta: '/asesoramiento' },
          { etiqueta: 'Asesoría de manejo', ruta: '/asesoramiento' },
        ],
      },
      {
        titulo: 'Manejo del mango',
        enlaces: [
          { etiqueta: 'Floración y cuajado', ruta: '/asesoramiento' },
          { etiqueta: 'Riego y nutrición', ruta: '/asesoramiento' },
          { etiqueta: 'Cosecha y poscosecha', ruta: '/asesoramiento' },
          { etiqueta: 'Consultar por variedad', ruta: '/variedades' },
        ],
      },
      {
        titulo: 'Territorio y recursos',
        enlaces: [
          { etiqueta: 'Zonas productivas', ruta: '/asesoramiento' },
          { etiqueta: 'Agroconocimiento', ruta: '/asesoramiento' },
          { etiqueta: 'Asesor IA', ruta: '/chat' },
          { etiqueta: 'Contacto', ruta: '/', fragment: 'contacto' },
        ],
      },
    ],
    nota: 'Trabajamos exclusivamente mango: fichas por variedad, etapas fenológicas y asesoría de manejo.',
  };

  readonly menus = [this.menuInsumos, this.menuCultivos];

  @HostListener('window:resize')
  alRedimensionar(): void {
    if (window.innerWidth >= 1024) {
      this.menuMovil.set(false);
      this.seccionMovil.set(null);
    }
  }

  alternarMenu(id: 'insumos' | 'cultivos'): void {
    this.menuCuenta.set(false);
    this.menuAbierto.update((actual) => (actual === id ? null : id));
  }

  alternarCuenta(): void {
    this.menuAbierto.set(null);
    this.menuCuenta.update((abierto) => !abierto);
  }

  alternarMovil(): void {
    const abierto = !this.menuMovil();
    this.menuMovil.set(abierto);
    if (!abierto) {
      this.seccionMovil.set(null);
    }
    this.menuAbierto.set(null);
    this.menuCuenta.set(false);
  }

  alternarSeccionMovil(id: 'insumos' | 'cultivos'): void {
    this.seccionMovil.update((actual) => (actual === id ? null : id));
  }

  cerrarMenus(): void {
    this.menuAbierto.set(null);
    this.menuCuenta.set(false);
    this.menuMovil.set(false);
    this.seccionMovil.set(null);
  }

  cerrarTodo(): void {
    this.cerrarMenus();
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

  salir(): void {
    this.cerrarTodo();
    this.auth.cerrarSesion();
    void this.router.navigate(['/']);
  }
}
