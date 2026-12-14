import { Component, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { VariedadMango } from '../../core/models/api.models';
import { ImagenService } from '../../core/services/imagen.service';
import { IconComponent } from '../ui/icon.component';
import { ImagenComponent } from '../ui/imagen.component';

/**
 * Tarjeta de variedad de mango con ficha real del backend.
 */
@Component({
  selector: 'app-crop-card',
  standalone: true,
  imports: [RouterLink, IconComponent, ImagenComponent],
  template: `
    @if (variedad(); as v) {
      <article class="card card-hover group flex h-full flex-col overflow-hidden">
        <div class="relative">
          <app-imagen
            [src]="img.resolver(v.imagenPerfil)"
            [alt]="'Cultivo de mango ' + v.nombre"
            contenedor="h-44 w-full"
          />
          <span
            class="absolute left-3 top-3 inline-flex items-center gap-1 rounded-full bg-white/90 px-2.5 py-1 text-[10px] font-bold uppercase tracking-wider text-brand-800 shadow-sm backdrop-blur"
          >
            <app-icon name="sprout" [tamano]="11" />
            {{ v.totalEtapas }} etapas
          </span>
        </div>

        <div class="flex flex-1 flex-col p-5">
          <h3 class="font-display text-[18px] font-semibold text-ink-900">
            Mango {{ v.nombre }}
          </h3>
          <p class="mt-1 flex items-center gap-1 text-[10px] font-semibold uppercase tracking-wider text-brand-700">
            <app-icon name="map-pin" [tamano]="10" />
            {{ v.origen ?? 'Valles de Piura' }}
          </p>
          <p class="mt-2.5 line-clamp-2 flex-1 text-[12px] leading-relaxed text-ink-500">
            {{ v.descripcion ?? 'Ficha de variedad registrada en el catálogo.' }}
          </p>

          <div class="mt-4 grid grid-cols-2 gap-2 border-t border-ink-100 pt-3 text-[10px]">
            <div>
              <p class="font-bold uppercase tracking-wider text-ink-400">Temporada</p>
              <p class="mt-0.5 font-medium text-ink-700">{{ v.temporada ?? 'Por definir' }}</p>
            </div>
            <div>
              <p class="font-bold uppercase tracking-wider text-ink-400">Zona</p>
              <p class="mt-0.5 font-medium text-ink-700">Piura</p>
            </div>
          </div>

          <a
            [routerLink]="['/variedades', v.id]"
            class="btn-secondary btn-sm mt-4 w-full"
            [attr.aria-label]="'Ver ficha de la variedad ' + v.nombre"
          >
            Ver ficha
            <app-icon name="arrow-right" [tamano]="13" />
          </a>
        </div>
      </article>
    }
  `,
})
export class CropCardComponent {
  readonly img = inject(ImagenService);

  readonly variedad = input<VariedadMango | null>(null);
}
