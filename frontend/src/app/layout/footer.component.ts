import { Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../core/services/auth.service';
import { IconComponent } from '../shared/ui/icon.component';

/**
 * Pie de página corporativo con enlaces, contacto y sello de calidad.
 */
@Component({
  selector: 'app-footer',
  standalone: true,
  imports: [RouterLink, IconComponent],
  template: `
    <footer class="relative mt-24 overflow-hidden bg-ink-950 text-ink-300">
      <div
        class="pointer-events-none absolute inset-0 opacity-[0.35] surface-grid"
        aria-hidden="true"
      ></div>
      <div
        class="pointer-events-none absolute -right-24 -top-24 h-72 w-72 rounded-full bg-brand-600/20 blur-3xl"
        aria-hidden="true"
      ></div>

      <div class="container-page relative z-10">
        <div class="grid gap-10 py-14 sm:grid-cols-2 lg:grid-cols-[1.4fr_1fr_1fr_1.2fr]">
          <div>
            <div class="flex items-center gap-2.5">
              <span
                class="flex h-9 w-9 items-center justify-center rounded-[11px] bg-gradient-to-br from-brand-500 to-brand-800 text-white ring-1 ring-inset ring-white/20"
                aria-hidden="true"
              >
                <app-icon name="mango" [tamano]="19" />
              </span>
              <span class="leading-none">
                <span class="block font-display text-[15px] font-semibold text-white">AgroCorp</span>
                <span class="mt-1 block text-[10px] font-bold uppercase tracking-[0.22em] text-brand-400">
                  Mango
                </span>
              </span>
            </div>
            <p class="mt-5 max-w-xs text-sm leading-relaxed text-ink-400">
              Plataforma de gestión agronómica y exportación de mango en la costa norte del Perú.
              Fichas técnicas, trazabilidad y asesoramiento de precisión.
            </p>
            <div class="mt-5 flex items-center gap-2">
              <span
                class="inline-flex items-center gap-1.5 rounded-full border border-white/10 bg-white/5 px-2.5 py-1 text-[10px] font-semibold uppercase tracking-wider text-ink-300"
              >
                <app-icon name="map-pin" [tamano]="12" class="text-brand-400" />
                Piura · Perú
              </span>
              <span
                class="inline-flex items-center gap-1.5 rounded-full border border-white/10 bg-white/5 px-2.5 py-1 text-[10px] font-semibold uppercase tracking-wider text-ink-300"
              >
                <app-icon name="leaf" [tamano]="12" class="text-brand-400" />
                Mango de exportación
              </span>
            </div>
          </div>

          <div>
            <h3 class="text-[11px] font-bold uppercase tracking-[0.16em] text-white">Catálogo</h3>
            <ul class="mt-4 space-y-2.5 text-[13px]">
              <li>
                <a routerLink="/variedades" class="inline-flex items-center gap-1.5 text-ink-400 transition hover:text-brand-300">
                  Variedades
                </a>
              </li>
              <li>
                <a routerLink="/insumos" class="text-ink-400 transition hover:text-brand-300">
                  Insumos agrícolas
                </a>
              </li>
              <li>
                <a routerLink="/asesoramiento" class="text-ink-400 transition hover:text-brand-300">
                  Asesoramiento técnico
                </a>
              </li>
              <li>
                <a routerLink="/chat" class="text-ink-400 transition hover:text-brand-300">
                  Asesor IA
                </a>
              </li>
            </ul>
          </div>

          <div>
            <h3 class="text-[11px] font-bold uppercase tracking-[0.16em] text-white">Cuenta</h3>
            <ul class="mt-4 space-y-2.5 text-[13px]">
              <li>
                <a routerLink="/auth/login" class="text-ink-400 transition hover:text-brand-300">
                  Iniciar sesión
                </a>
              </li>
              <li>
                <a routerLink="/auth/registro" class="text-ink-400 transition hover:text-brand-300">
                  Crear cuenta
                </a>
              </li>
              <li>
                <a routerLink="/pedidos" class="text-ink-400 transition hover:text-brand-300">
                  Mis pedidos
                </a>
              </li>
              <li>
                <a routerLink="/perfil" class="text-ink-400 transition hover:text-brand-300">
                  Mi perfil
                </a>
              </li>
            </ul>
          </div>

          <div>
            <h3 class="text-[11px] font-bold uppercase tracking-[0.16em] text-white">
              Contacto técnico
            </h3>
            <ul class="mt-4 space-y-3 text-[13px] text-ink-400">
              <li class="flex items-start gap-2.5">
                <app-icon name="map-pin" [tamano]="15" class="mt-0.5 text-brand-500" />
                <span>Piura, Perú<br /><span class="text-[11px] text-ink-500">Costa norte · Zona mango</span></span>
              </li>
              <li class="flex items-center gap-2.5">
                <app-icon name="mail" [tamano]="15" class="text-brand-500" />
                <a href="mailto:soporte@agrocorp.com" class="transition hover:text-brand-300">
                  soporte&#64;agrocorp.com
                </a>
              </li>
              <li class="flex items-center gap-2.5">
                <app-icon name="phone" [tamano]="15" class="text-brand-500" />
                <a href="tel:+51999000111" class="transition hover:text-brand-300">+51 999 000 111</a>
              </li>
            </ul>
          </div>
        </div>

        <div class="flex flex-col items-center justify-between gap-3 border-t border-white/10 py-6 text-[11px] text-ink-500 sm:flex-row">
          <p>© {{ anio }} AgroCorp Mango Platform. Todos los derechos reservados.</p>
          <p class="flex items-center gap-2">
            <span class="inline-flex h-1.5 w-1.5 rounded-full bg-brand-500 animate-pulse-ring"></span>
            Operación activa · Piura, PE
          </p>
        </div>
      </div>
    </footer>
  `,
})
export class FooterComponent {
  readonly anio = new Date().getFullYear();
  readonly auth = inject(AuthService);
}
