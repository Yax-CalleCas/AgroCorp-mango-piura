import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CATEGORIAS_CATALOGO } from '../core/config/catalogo.config';
import { CONTACTO, MAIL_URL, SITE, TEL_URL, WHATSAPP_URL } from '../core/config/site.config';
import { IconComponent } from '../shared/ui/icon.component';

/**
 * Pie de página institucional con navegación completa, contacto real
 * configurable y enlaces a las secciones del catálogo.
 */
@Component({
  selector: 'app-footer',
  standalone: true,
  imports: [RouterLink, IconComponent],
  template: `
    <footer id="contacto" class="relative mt-12 overflow-hidden bg-ink-950 text-ink-300">
      <div class="pointer-events-none absolute inset-0 opacity-30 surface-grid" aria-hidden="true"></div>
      <div
        class="pointer-events-none absolute -right-24 -top-24 h-72 w-72 rounded-full bg-brand-600/20 blur-3xl"
        aria-hidden="true"
      ></div>

      <div class="container-page relative z-10">
        <div class="grid gap-10 py-14 sm:grid-cols-2 lg:grid-cols-[1.5fr_0.8fr_1fr_0.9fr_1.15fr]">
          <!-- Marca -->
          <div>
            <a routerLink="/" class="flex items-center gap-2.5" [attr.aria-label]="sitio.nombre + ', inicio'">
              <span
                class="flex h-10 w-10 items-center justify-center rounded-xl bg-gradient-to-br from-brand-500 to-brand-800 text-white ring-1 ring-inset ring-white/20"
                aria-hidden="true"
              >
                <app-icon name="sprout" [tamano]="20" />
              </span>
              <span class="leading-none">
                <span class="block font-display text-[16px] font-semibold text-white">AgroCorp</span>
                <span class="mt-1 block text-[10px] font-bold uppercase tracking-[0.24em] text-brand-400">
                  Piura
                </span>
              </span>
            </a>

            <p class="mt-5 max-w-xs text-[13px] leading-relaxed text-ink-400">
              {{ sitio.descripcion }}
            </p>

            <div class="mt-5 flex flex-wrap items-center gap-2">
              <span
                class="inline-flex items-center gap-1.5 rounded-full border border-white/10 bg-white/5 px-2.5 py-1 text-[10px] font-semibold uppercase tracking-wider text-ink-300"
              >
                <app-icon name="map-pin" [tamano]="11" class="text-brand-400" />
                Piura · Perú
              </span>
              <span
                class="inline-flex items-center gap-1.5 rounded-full border border-white/10 bg-white/5 px-2.5 py-1 text-[10px] font-semibold uppercase tracking-wider text-ink-300"
              >
                <app-icon name="leaf" [tamano]="11" class="text-brand-400" />
                Costa norte
              </span>
            </div>

            <p class="mt-5 text-[11px] font-medium italic text-brand-300">
              “{{ sitio.claim }}”
            </p>
          </div>

          <!-- Empresa -->
          <div>
            <h3 class="text-[11px] font-bold uppercase tracking-[0.16em] text-white">Empresa</h3>
            <ul class="mt-4 space-y-2.5 text-[12px]">
              <li><a routerLink="/" class="text-ink-400 transition hover:text-brand-300">Inicio</a></li>
              <li>
                <a routerLink="/" fragment="plataforma" class="text-ink-400 transition hover:text-brand-300">
                  Nosotros
                </a>
              </li>
              <li>
                <a routerLink="/asesoramiento" class="text-ink-400 transition hover:text-brand-300">
                  Asesoramiento
                </a>
              </li>
              <li>
                <a routerLink="/" fragment="plataforma" class="text-ink-400 transition hover:text-brand-300">
                  Agroconocimiento
                </a>
              </li>
              <li>
                <a routerLink="/" fragment="contacto" class="text-ink-400 transition hover:text-brand-300">
                  Contacto
                </a>
              </li>
            </ul>
          </div>

          <!-- Productos -->
          <div>
            <h3 class="text-[11px] font-bold uppercase tracking-[0.16em] text-white">Productos</h3>
            <ul class="mt-4 space-y-2.5 text-[12px]">
              @for (categoria of categorias; track categoria.valor) {
                <li>
                  <a
                    routerLink="/insumos"
                    [queryParams]="{ categoria: categoria.valor }"
                    class="text-ink-400 transition hover:text-brand-300"
                  >
                    {{ categoria.etiqueta }}
                  </a>
                </li>
              }
              <li>
                <a routerLink="/insumos" class="font-semibold text-brand-300 transition hover:text-brand-200">
                  Todos los insumos
                </a>
              </li>
            </ul>
          </div>

          <!-- Mango -->
          <div>
            <h3 class="text-[11px] font-bold uppercase tracking-[0.16em] text-white">Mango</h3>
            <ul class="mt-4 space-y-2.5 text-[12px]">
              <li>
                <a routerLink="/variedades" class="text-ink-400 transition hover:text-brand-300">
                  Mango y variedades
                </a>
              </li>
              <li>
                <a routerLink="/asesoramiento" class="text-ink-400 transition hover:text-brand-300">
                  Etapas fenológicas
                </a>
              </li>
              <li>
                <a routerLink="/asesoramiento" class="text-ink-400 transition hover:text-brand-300">
                  Asesoría de manejo
                </a>
              </li>
            </ul>
          </div>

          <!-- Contacto -->
          <div>
            <h3 class="text-[11px] font-bold uppercase tracking-[0.16em] text-white">Contacto</h3>
            <ul class="mt-4 space-y-3 text-[12px] text-ink-400">
              <li class="flex items-start gap-2.5">
                <app-icon name="map-pin" [tamano]="14" class="mt-0.5 shrink-0 text-brand-500" />
                <span>
                  {{ contacto.direccion }}
                  <span class="mt-0.5 block text-[10px] text-ink-500">Atención con cita previa</span>
                </span>
              </li>
              <li class="flex items-start gap-2.5">
                <app-icon name="phone" [tamano]="14" class="mt-0.5 shrink-0 text-brand-500" />
                <a [href]="telUrl" class="transition hover:text-brand-300">{{ contacto.telefono }}</a>
              </li>
              <li class="flex items-start gap-2.5">
                <app-icon name="mail" [tamano]="14" class="mt-0.5 shrink-0 text-brand-500" />
                <a [href]="mailUrl" class="break-all transition hover:text-brand-300">
                  {{ contacto.correo }}
                </a>
              </li>
              <li class="flex items-start gap-2.5">
                <app-icon name="clock" [tamano]="14" class="mt-0.5 shrink-0 text-brand-500" />
                <span>{{ contacto.horario }}</span>
              </li>
            </ul>

            <a
              [href]="whatsappUrl"
              target="_blank"
              rel="noopener noreferrer"
              class="btn-light btn-sm mt-4 w-full"
            >
              <app-icon name="message" [tamano]="14" />
              Escribir por WhatsApp
            </a>
          </div>
        </div>

        <div
          class="flex flex-col items-center justify-between gap-3 border-t border-white/10 py-6 text-[11px] text-ink-500 sm:flex-row"
        >
          <p>© {{ anio }} {{ sitio.nombre }}. Todos los derechos reservados.</p>
          <p class="flex items-center gap-2">
            <span class="inline-flex h-1.5 w-1.5 rounded-full bg-brand-500 animate-pulse-ring"></span>
            Operación activa · Piura, Perú
          </p>
        </div>

        <p
          class="pb-[5.5rem] text-center text-[10px] leading-relaxed text-ink-600 sm:pb-6 sm:text-left"
        >
          La información agronómica del sitio es de apoyo y no reemplaza la prescripción de un
          ingeniero agrónomo. Los estados de pedido y pago mostrados en la plataforma son los que
          devuelve el sistema de AgroCorp.
        </p>
      </div>
    </footer>
  `,
})
export class AppFooterComponent {
  readonly sitio = SITE;
  readonly contacto = CONTACTO;
  readonly categorias = CATEGORIAS_CATALOGO;
  readonly telUrl = TEL_URL;
  readonly mailUrl = MAIL_URL;
  readonly whatsappUrl = WHATSAPP_URL;
  readonly anio = new Date().getFullYear();
}
