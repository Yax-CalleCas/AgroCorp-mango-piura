import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IconComponent } from '../../shared/ui/icon.component';

/**
 * H27: 404 real dentro del layout (antes el wildcard redirigía al inicio sin
 * avisar). Enlaces útiles para recuperar la navegación.
 */
@Component({
  selector: 'app-not-found',
  standalone: true,
  imports: [RouterLink, IconComponent],
  template: `
    <section class="mx-auto flex min-h-[60vh] max-w-2xl flex-col items-center justify-center px-4 py-16 text-center">
      <span
        class="flex h-16 w-16 items-center justify-center rounded-2xl bg-brand-50 text-brand-700"
        aria-hidden="true"
      >
        <app-icon name="circle-alert" [tamano]="30" />
      </span>
      <p class="mt-5 text-[11px] font-bold uppercase tracking-[0.16em] text-brand-700">Error 404</p>
      <h1 class="mt-2 font-display text-[30px] font-semibold tracking-tight text-ink-900">
        Página no encontrada
      </h1>
      <p class="mt-3 max-w-md text-[14px] leading-relaxed text-ink-500">
        La dirección que abriste no existe o cambió de lugar. Puedes volver al inicio o explorar
        el catálogo técnico de insumos.
      </p>
      <div class="mt-7 flex flex-wrap items-center justify-center gap-3">
        <a routerLink="/" class="btn-primary">
          <app-icon name="home" [tamano]="16" />
          Ir al inicio
        </a>
        <a routerLink="/insumos" class="btn-secondary">
          <app-icon name="flask" [tamano]="16" />
          Ver catálogo
        </a>
      </div>
    </section>
  `,
})
export class NotFoundPage {}
