import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { NavbarComponent } from './navbar.component';
import { FooterComponent } from './footer.component';
import { ToastHostComponent } from '../shared/ui/toast-host.component';
import { ConfirmHostComponent } from '../shared/ui/confirm-host.component';

/**
 * Shell de la aplicación: navbar fija, contenido, footer y hosts globales.
 */
@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, NavbarComponent, FooterComponent, ToastHostComponent, ConfirmHostComponent],
  template: `
    <div class="flex min-h-screen flex-col">
      <a
        href="#contenido"
        class="sr-only focus:not-sr-only focus:absolute focus:left-4 focus:top-4 focus:z-[110] focus:rounded-lg focus:bg-brand-700 focus:px-4 focus:py-2 focus:text-sm focus:font-semibold focus:text-white"
      >
        Saltar al contenido
      </a>
      <app-navbar />
      <main id="contenido" class="flex-1">
        <router-outlet />
      </main>
      <app-footer />
      <app-toast-host />
      <app-confirm-host />
    </div>
  `,
})
export class ShellComponent {}
