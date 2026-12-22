import { Component, inject, signal } from '@angular/core';
import { NavigationEnd, Router } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { filter, map, startWith } from 'rxjs';
import { CONTACTO, MAIL_URL, TEL_URL, WHATSAPP_URL } from '../core/config/site.config';
import { IconComponent } from '../shared/ui/icon.component';

/**
 * Contacto rápido flotante para móvil y escritorio.
 * Abre un diálogo con llamada, WhatsApp y correo; se cierra con Escape o clic
 * fuera. Los canales se configuran en `core/config/site.config.ts`.
 *
 * H27: se oculta en el carrito/checkout para no tapar el subtotal en móvil.
 */
@Component({
  selector: 'app-floating-contact',
  standalone: true,
  imports: [IconComponent],
  host: {
    '(document:click)': 'abierto.set(false)',
    '(document:keydown.escape)': 'abierto.set(false)',
  },
  template: `
    @if (!oculto()) {
    <div class="fixed bottom-4 right-4 z-50 print-hidden sm:bottom-6 sm:right-6">
      @if (abierto()) {
        <div
          id="contacto-flotante"
          class="mb-3 w-[min(calc(100vw-2rem),19rem)] animate-scale-in overflow-hidden rounded-2xl border border-ink-200 bg-white shadow-[0_24px_60px_-20px_rgba(15,23,42,0.4)]"
          role="dialog"
          aria-label="Canales de contacto de AgroCorp Piura"
        >
          <div class="relative overflow-hidden bg-brand-950 px-4 py-4 text-white">
            <div class="absolute inset-0 opacity-30 surface-grid" aria-hidden="true"></div>
            <div class="relative z-10 flex items-start justify-between gap-2">
              <div>
                <p class="text-[10px] font-bold uppercase tracking-[0.14em] text-brand-300">
                  Estamos para ayudarte
                </p>
                <p class="mt-1 font-display text-[16px] font-semibold text-white">
                  Habla con AgroCorp
                </p>
                <p class="mt-1 text-[11px] leading-snug text-brand-100/70">
                  {{ contacto.horario }}
                </p>
              </div>
              <button
                type="button"
                class="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg text-white/70 transition hover:bg-white/10 hover:text-white"
                (click)="abierto.set(false); $event.stopPropagation()"
                aria-label="Cerrar canales de contacto"
              >
                <app-icon name="x" [tamano]="16" />
              </button>
            </div>
          </div>

          <div class="space-y-1.5 p-3">
            <a
              [href]="telUrl"
              class="flex min-h-11 items-center gap-3 rounded-xl px-3 py-2.5 transition hover:bg-brand-50"
              (click)="abierto.set(false)"
            >
              <span
                class="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-brand-50 text-brand-700"
                aria-hidden="true"
              >
                <app-icon name="phone" [tamano]="17" />
              </span>
              <span class="min-w-0">
                <span class="block text-[12px] font-semibold text-ink-900">Llamar</span>
                <span class="block text-[11px] text-ink-500">{{ contacto.telefono }}</span>
              </span>
            </a>

            <a
              [href]="whatsappUrl"
              target="_blank"
              rel="noopener noreferrer"
              class="flex min-h-11 items-center gap-3 rounded-xl px-3 py-2.5 transition hover:bg-brand-50"
              (click)="abierto.set(false)"
            >
              <span
                class="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-brand-50 text-brand-700"
                aria-hidden="true"
              >
                <app-icon name="message" [tamano]="17" />
              </span>
              <span class="min-w-0">
                <span class="block text-[12px] font-semibold text-ink-900">Enviar WhatsApp</span>
                <span class="block text-[11px] text-ink-500">Respuesta del equipo técnico</span>
              </span>
            </a>

            <a
              [href]="mailUrl"
              class="flex min-h-11 items-center gap-3 rounded-xl px-3 py-2.5 transition hover:bg-brand-50"
              (click)="abierto.set(false)"
            >
              <span
                class="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-brand-50 text-brand-700"
                aria-hidden="true"
              >
                <app-icon name="mail" [tamano]="17" />
              </span>
              <span class="min-w-0">
                <span class="block text-[12px] font-semibold text-ink-900">Escribir un correo</span>
                <span class="block truncate text-[11px] text-ink-500">{{ contacto.correo }}</span>
              </span>
            </a>
          </div>
        </div>
      }

      <button
        type="button"
        class="group flex h-14 w-14 items-center justify-center rounded-full bg-brand-700 text-white shadow-[0_14px_34px_-12px_rgba(4,120,87,0.85)] ring-1 ring-inset ring-white/20 transition hover:bg-brand-800 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-600"
        (click)="alternar($event)"
        [attr.aria-expanded]="abierto()"
        aria-controls="contacto-flotante"
        [attr.aria-label]="abierto() ? 'Cerrar canales de contacto' : 'Abrir canales de contacto'"
      >
        <app-icon [name]="abierto() ? 'x' : 'chat'" [tamano]="23" />
        @if (!abierto()) {
          <span
            class="pointer-events-none absolute right-14 hidden whitespace-nowrap rounded-lg bg-ink-900 px-2.5 py-1 text-[10px] font-semibold text-white opacity-0 shadow-sm transition group-hover:opacity-100 sm:block"
            aria-hidden="true"
          >
            ¿Necesitas ayuda?
          </span>
        }
      </button>
    </div>
    }
  `,
})
export class FloatingContactComponent {
  readonly contacto = CONTACTO;
  readonly telUrl = TEL_URL;
  readonly whatsappUrl = WHATSAPP_URL;
  readonly mailUrl = MAIL_URL;

  private readonly router = inject(Router);

  readonly abierto = signal(false);

  /** H27: en carrito/checkout el botón tapaba el subtotal a 375 px. */
  readonly oculto = toSignal(
    this.router.events.pipe(
      filter((evento): evento is NavigationEnd => evento instanceof NavigationEnd),
      map((evento) => evento.urlAfterRedirects.startsWith('/carrito')),
      startWith(this.router.url.startsWith('/carrito')),
    ),
    { initialValue: this.router.url.startsWith('/carrito') },
  );

  alternar(evento: MouseEvent): void {
    evento.stopPropagation();
    this.abierto.update((abierto) => !abierto);
  }
}
