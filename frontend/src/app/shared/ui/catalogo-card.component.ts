import { Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ProductoQuimico } from '../../core/models/api.models';
import { etiquetaCategoria } from '../../core/config/catalogo.config';
import { CarritoService } from '../../core/services/carrito.service';
import { ImagenService } from '../../core/services/imagen.service';
import { NotificationService } from '../../core/services/notification.service';
import { SolesPipe } from '../pipes/formato.pipes';
import { IconComponent } from './icon.component';
import { ImagenComponent } from './imagen.component';

/**
 * Tarjeta de catálogo estilo tienda agroquímica:
 * foto sobre fondo neutro, composición, nombre, formatos disponibles
 * (ml / L / g / kg), precio "desde", estado de stock y acción de compra.
 */
@Component({
  selector: 'app-catalogo-card',
  standalone: true,
  imports: [RouterLink, SolesPipe, IconComponent, ImagenComponent],
  template: `
    <article
      class="group relative flex h-full flex-col overflow-hidden rounded-2xl border border-ink-200/70 bg-white transition duration-300 hover:-translate-y-1 hover:border-brand-200 hover:shadow-[var(--shadow-lift)]"
    >
      <span
        class="absolute inset-y-0 left-0 z-10 w-1 bg-gradient-to-b from-brand-500 via-brand-600 to-gold-400 opacity-0 transition duration-300 group-hover:opacity-100"
        aria-hidden="true"
      ></span>

      <a
        [routerLink]="['/insumos', producto().id]"
        class="relative block bg-[radial-gradient(28rem_18rem_at_50%_-20%,rgb(43_85_65/0.07),transparent_70%)] px-4 pb-3 pt-5"
        [attr.aria-label]="'Ver ficha técnica de ' + producto().nombre"
      >
        <span class="absolute left-3 top-3 z-10 badge-neutral bg-white/90 backdrop-blur">
          {{ etiquetaCategoria(producto().categoria) }}
        </span>

        @if (!disponible()) {
          <span class="absolute right-3 top-3 z-10 badge-danger">Agotado</span>
        } @else if (stockBajo()) {
          <span class="absolute right-3 top-3 z-10 badge-warn">Últimas unidades</span>
        }

        <app-imagen
          [src]="img.resolver(producto().imagenUrl)"
          [alt]="producto().nombre"
          contenedor="h-44 w-full"
          ajuste="object-contain"
          [zoom]="false"
          [esqueleto]="false"
        />
      </a>

      <div class="flex flex-1 flex-col border-t border-ink-100 p-4">
        <p class="truncate text-[11px] font-medium text-ink-400">
          {{ producto().composicion ?? producto().tipo ?? 'Ficha técnica' }}
        </p>

        <h3
          class="mt-1 line-clamp-2 font-display text-[14px] font-semibold uppercase leading-snug tracking-tight text-brand-800"
        >
          <a
            [routerLink]="['/insumos', producto().id]"
            class="transition hover:text-brand-600 focus-visible:underline"
          >
            {{ producto().nombre }}
          </a>
        </h3>

        <div class="mt-2 flex flex-wrap gap-1">
          @for (formato of formatosVisibles(); track formato) {
            <span
              class="rounded-md bg-ink-50 px-1.5 py-0.5 text-[10px] font-semibold text-ink-600 ring-1 ring-inset ring-ink-200/70"
            >
              {{ formato }}
            </span>
          }
          @if (formatosRestantes() > 0) {
            <span class="rounded-md bg-ink-50 px-1.5 py-0.5 text-[10px] font-semibold text-ink-500">
              +{{ formatosRestantes() }}
            </span>
          }
        </div>

        <div class="mt-3">
          <p class="font-display text-[21px] font-bold leading-none tabular-nums text-ink-900">
            {{ precioDesde() | soles }}
            <span class="align-baseline text-[10px] font-semibold tracking-normal text-ink-400">
              + IGV
            </span>
          </p>
          <p class="mt-1 truncate text-[10px] uppercase tracking-wider text-ink-400">
            Desde · {{ formatoPrincipal() }}
          </p>
        </div>

        <p [class]="claseEstado()">
          <app-icon [name]="iconoEstado()" [tamano]="13" />
          {{ textoEstado() }}
        </p>
        <p class="mt-0.5 text-[10px] leading-snug text-ink-400">{{ textoEntrega() }}</p>

        <div class="mt-auto grid grid-cols-2 gap-2 pt-4">
          <a [routerLink]="['/insumos', producto().id]" class="btn-secondary btn-sm !px-2">
            Ver ficha
          </a>
          <button
            type="button"
            class="btn-primary btn-sm !px-2"
            [disabled]="!disponible()"
            (click)="agregar($event)"
            [attr.aria-label]="'Agregar ' + producto().nombre + ' al pedido'"
          >
            <app-icon name="cart" [tamano]="14" />
            {{ disponible() ? 'Agregar' : 'Agotado' }}
          </button>
        </div>
      </div>
    </article>
  `,
})
export class CatalogoCardComponent {
  private readonly carrito = inject(CarritoService);
  private readonly notify = inject(NotificationService);

  readonly img = inject(ImagenService);
  readonly etiquetaCategoria = etiquetaCategoria;

  readonly producto = input.required<ProductoQuimico>();

  /** Presentaciones con stock, ordenadas de menor a mayor contenido. */
  private readonly formatos = computed(() => {
    const presentaciones = this.producto().presentaciones ?? [];
    const nombres = presentaciones.map((presentacion) => presentacion.nombre);
    if (nombres.length > 0) {
      return nombres;
    }
    return this.producto().presentacion ? [this.producto().presentacion] : [];
  });

  readonly formatosVisibles = computed(() => this.formatos().slice(0, 3));
  readonly formatosRestantes = computed(() => Math.max(0, this.formatos().length - 3));

  readonly precioDesde = computed(() => {
    const presentaciones = this.producto().presentaciones ?? [];
    if (presentaciones.length === 0) {
      return this.producto().precio;
    }
    return Math.min(...presentaciones.map((presentacion) => presentacion.precio));
  });

  readonly formatoPrincipal = computed(
    () =>
      this.producto().presentaciones?.[0]?.nombre ??
      this.producto().presentacion ??
      this.producto().unidadMedida ??
      'presentación',
  );

  /** Total de presentaciones comprables ahora mismo. */
  private readonly disponibles = computed(() => {
    const presentaciones = this.producto().presentaciones ?? [];
    if (presentaciones.length === 0) {
      return Math.max(0, Math.floor(this.producto().stock / (this.producto().unidadesPorPresentacion || 1)));
    }
    return presentaciones.reduce((total, presentacion) => total + presentacion.disponibles, 0);
  });

  readonly disponible = computed(() => this.disponibles() > 0);
  readonly stockBajo = computed(() => this.disponible() && this.disponibles() <= 5);

  readonly textoEstado = computed(() => {
    if (!this.disponible()) return 'No disponible';
    return this.stockBajo() ? 'Stock limitado' : 'Disponible en tienda';
  });

  readonly iconoEstado = computed(() => {
    if (!this.disponible()) return 'x';
    return this.stockBajo() ? 'alert' : 'circle-check';
  });

  readonly claseEstado = computed(() => {
    const base = 'mt-2.5 flex items-center gap-1.5 text-[11px] font-semibold';
    if (!this.disponible()) return `${base} text-danger-700`;
    return this.stockBajo() ? `${base} text-warn-700` : `${base} text-brand-700`;
  });

  readonly textoEntrega = computed(() =>
    this.disponible() ? 'Entrega 1 a 2 días · stock validado al confirmar' : 'Consulta reposición con tu asesor',
  );

  agregar(event: Event): void {
    event.preventDefault();
    event.stopPropagation();
    if (!this.disponible()) {
      return;
    }
    const producto = this.producto();
    const presentaciones = producto.presentaciones ?? [];
    const elegida =
      presentaciones.find((presentacion) => presentacion.disponibles > 0) ??
      presentaciones[0] ??
      null;

    this.carrito.agregar(producto, 1, elegida);
    const formato = elegida ? ` · ${elegida.nombre}` : '';
    this.notify.exito(`${producto.nombre}${formato} agregado al pedido.`);
  }
}
