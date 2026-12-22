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
 * Tarjeta de insumo reutilizable en home, catálogo y fichas relacionadas.
 *
 * Solo muestra datos del DTO real: composición, presentación, fase ideal,
 * dosis, precio y stock. El badge "Nuevo" es opcional y lo decide el padre.
 */
@Component({
  selector: 'app-product-card',
  standalone: true,
  imports: [RouterLink, SolesPipe, IconComponent, ImagenComponent],
  template: `
    <article class="card card-hover group flex h-full flex-col overflow-hidden ring-1 ring-ink-900/5">
      <div class="relative">
        <a
          [routerLink]="['/insumos', producto().id]"
          class="block"
          [attr.aria-label]="'Ver ficha técnica de ' + producto().nombre"
        >
          <app-imagen
            [src]="img.resolver(producto().imagenUrl)"
            [alt]="producto().nombre"
            [contenedor]="compacto() ? 'h-36 w-full' : 'h-44 w-full'"
            [esqueleto]="!compacto()"
          />
        </a>

        <div
          class="pointer-events-none absolute inset-x-0 bottom-0 h-24 bg-gradient-to-t from-ink-950/45 via-ink-950/10 to-transparent"
          aria-hidden="true"
        ></div>

        @if (!compacto()) {
          <span
            class="badge absolute left-3 top-3 bg-white/85 text-ink-800 ring-1 ring-inset ring-white/60 backdrop-blur-md"
          >
            {{ etiquetaCategoria(producto().categoria) }}
          </span>
        }

        @if (nuevo()) {
          <span
            class="absolute left-3 top-12 inline-flex items-center gap-1 rounded-full bg-gold-400 px-2.5 py-1 text-[10px] font-bold uppercase tracking-wide text-ink-950 shadow-sm"
          >
            <app-icon name="sparkles" [tamano]="10" />
            Nuevo
          </span>
        }

        @if (disponible()) {
          <span
            class="absolute right-3 top-3 inline-flex items-center gap-1 rounded-full bg-ink-950/65 px-2.5 py-1 text-[10px] font-bold text-white ring-1 ring-inset ring-white/20 backdrop-blur-md"
          >
            <app-icon name="check" [tamano]="11" />
            Disponible
          </span>
        } @else {
          <span class="badge-danger absolute right-3 top-3 backdrop-blur">
            <app-icon name="x" [tamano]="10" />
            Agotado
          </span>
        }
      </div>

      <div class="flex flex-1 flex-col" [class.p-5]="!compacto()" [class.p-4]="compacto()">
        @if (compacto()) {
          <h3 class="font-display text-[15px] font-semibold leading-snug text-ink-900">
            <a
              [routerLink]="['/insumos', producto().id]"
              class="transition hover:text-brand-800 focus-visible:underline"
            >
              {{ producto().nombre }}
            </a>
          </h3>

          <p class="mt-1.5 flex items-center gap-1.5 text-[11px] leading-snug text-ink-500">
            <app-icon name="flask" [tamano]="12" class="shrink-0 text-brand-600" />
            <span class="truncate">{{ resumen() }}</span>
          </p>
          <p class="mt-1 flex items-center gap-1.5 text-[10px] leading-snug text-ink-400">
            <app-icon name="package" [tamano]="11" class="shrink-0" />
            <span class="truncate">{{ presentacionResumen() }}</span>
          </p>

          <div class="mt-auto flex items-end justify-between gap-2 border-t border-ink-100 pt-3">
            <div>
              <p class="text-[9px] font-semibold uppercase tracking-wider text-ink-400">
                Desde <span class="normal-case tracking-normal">(+ IGV)</span>
              </p>
              <p class="font-display text-[18px] font-semibold tabular-nums text-ink-900">
                {{ precioDesde() | soles }}
              </p>
              <p class="mt-0.5 flex items-center gap-1 text-[10px] font-medium text-ink-400">
                <app-icon name="package" [tamano]="11" />
                @if (disponible()) {
                  {{ disponibles() }} formatos
                } @else {
                  Sin stock
                }
              </p>
            </div>

            <button
              type="button"
              class="flex h-10 w-10 items-center justify-center rounded-full bg-gradient-to-br from-brand-600 to-brand-900 text-white shadow-[0_12px_24px_-12px_rgba(18,46,34,0.9)] ring-1 ring-inset ring-white/15 transition duration-200 hover:-translate-y-0.5 hover:shadow-[0_16px_28px_-12px_rgba(18,46,34,0.95)] disabled:cursor-not-allowed disabled:opacity-40"
              [disabled]="!disponible()"
              (click)="agregar()"
              [attr.aria-label]="'Agregar ' + producto().nombre + ' al pedido'"
            >
              <app-icon name="cart" [tamano]="16" />
            </button>
          </div>
        } @else {
          <div class="flex items-start justify-between gap-2">
            <h3 class="font-display text-[16px] font-semibold leading-snug text-ink-900">
              <a
                [routerLink]="['/insumos', producto().id]"
                class="transition hover:text-brand-800 focus-visible:underline"
              >
                {{ producto().nombre }}
              </a>
            </h3>
            @if (producto().tipo) {
              <span class="mt-0.5 shrink-0 text-[10px] font-semibold uppercase tracking-wide text-ink-400">
                {{ producto().tipo }}
              </span>
            }
          </div>

          @if (producto().composicion) {
            <p class="mt-1.5 font-mono text-[11px] leading-snug tracking-tight text-brand-800">
              {{ producto().composicion }}
            </p>
          }

          <p class="mt-2 flex items-start gap-1.5 text-[11px] leading-snug text-ink-500">
            <app-icon name="package" [tamano]="12" class="mt-0.5 shrink-0 text-brand-600" />
            <span>{{ presentacionResumen() }}</span>
          </p>

          <p class="mt-2 line-clamp-2 text-[12px] leading-relaxed text-ink-500">
            {{ producto().descripcion ?? 'Ficha técnica disponible en el catálogo.' }}
          </p>

          <ul class="mt-3.5 space-y-1.5 border-t border-ink-100 pt-3 text-[11px] text-ink-500">
            @for (beneficio of beneficios(); track beneficio) {
              <li class="flex items-start gap-1.5">
                <app-icon name="check" [tamano]="11" class="mt-0.5 shrink-0 text-brand-600" />
                <span class="leading-snug">{{ beneficio }}</span>
              </li>
            } @empty {
              <li class="flex items-start gap-1.5">
                <app-icon name="info" [tamano]="11" class="mt-0.5 shrink-0 text-ink-400" />
                <span class="leading-snug">Consulta composición y dosis en la ficha técnica.</span>
              </li>
            }
          </ul>

          @if (producto().dosisRecomendada) {
            <div class="mt-3.5 flex items-start gap-2 rounded-lg bg-brand-50/70 px-3 py-2">
              <app-icon name="droplet" [tamano]="12" class="mt-0.5 shrink-0 text-brand-600" />
              <p class="text-[11px] leading-snug text-brand-900">
                <span class="font-semibold">Dosis:</span> {{ producto().dosisRecomendada }}
              </p>
            </div>
          }

          <div class="mt-auto flex items-end justify-between gap-2 border-t border-ink-100 pt-4">
            <div>
              <p class="text-[10px] font-semibold uppercase tracking-wider text-ink-400">
                Desde <span class="normal-case tracking-normal">(+ IGV)</span>
              </p>
              <p class="mt-0.5 font-display text-[19px] font-semibold tabular-nums text-ink-900">
                {{ precioDesde() | soles }}
              </p>
            </div>
            <p class="pb-1 text-right text-[10px] font-medium leading-tight text-ink-400">
              @if (disponible()) {
                {{ disponibles() }} formatos
              } @else {
                Sin stock
              }
            </p>
          </div>

          <div class="mt-4 grid grid-cols-2 gap-2">
            <a
              [routerLink]="['/insumos', producto().id]"
              class="btn-secondary btn-sm !px-3"
              [attr.aria-label]="'Ver más sobre ' + producto().nombre"
            >
              Ver más
            </a>
            <button
              type="button"
              class="btn-primary btn-sm !px-3"
              [disabled]="!disponible()"
              (click)="agregar()"
              [attr.aria-label]="'Agregar ' + producto().nombre + ' al pedido'"
            >
              <app-icon name="cart" [tamano]="14" />
              {{ disponible() ? 'Agregar' : 'Agotado' }}
            </button>
          </div>
        }
      </div>
    </article>
  `,
})
export class ProductCardComponent {
  private readonly carrito = inject(CarritoService);
  private readonly notification = inject(NotificationService);

  readonly img = inject(ImagenService);
  readonly etiquetaCategoria = etiquetaCategoria;

  readonly producto = input.required<ProductoQuimico>();
  readonly nuevo = input(false);
  /** Variante compacta para el home: resumen e iconos, sin bloques técnicos. */
  readonly compacto = input(false);

  readonly resumen = computed(
    () =>
      this.producto().composicion ??
      this.producto().descripcion ??
      'Ficha técnica disponible en el catálogo.',
  );

  /**
   * Presentación legible: prioriza empaque y tamaño registrados y, si faltan,
   * cae al texto comercial; sin ningún dato muestra un marcador honesto.
   */
  readonly presentacionResumen = computed(() => {
    const producto = this.producto();
    const presentaciones = producto.presentaciones ?? [];
    if (presentaciones.length > 0) {
      const nombres = presentaciones.slice(0, 2).map((item) => item.nombre);
      return presentaciones.length > 2
        ? `${nombres.join(' · ')} +${presentaciones.length - 2} formatos`
        : nombres.join(' · ');
    }
    const partes = [producto.presentacionPrincipal, producto.tamanioPresentacion].filter(
      (parte): parte is string => !!parte?.trim(),
    );
    if (partes.length > 0) {
      return partes.join(' · ');
    }
    return producto.presentacion?.trim() || 'Presentación no registrada';
  });

  /** Precio más bajo entre presentaciones (o el heredado). */
  readonly precioDesde = computed(() => {
    const presentaciones = this.producto().presentaciones ?? [];
    if (presentaciones.length === 0) {
      return this.producto().precio;
    }
    return Math.min(...presentaciones.map((presentacion) => presentacion.precio));
  });

  /** Formatos con stock disponible. */
  readonly disponibles = computed(() => {
    const presentaciones = this.producto().presentaciones ?? [];
    if (presentaciones.length === 0) {
      return this.producto().stock > 0 ? 1 : 0;
    }
    return presentaciones.filter((presentacion) => presentacion.disponibles > 0).length;
  });

  readonly disponible = computed(() => this.disponibles() > 0);

  readonly beneficios = computed(() => {
    const producto = this.producto();
    const items: string[] = [];

    if (producto.composicion) {
      items.push(`Composición: ${producto.composicion}`);
    }
    items.push(`Presentación: ${this.presentacionResumen()}`);
    if (producto.etapaFisiologicaIdeal) {
      items.push(
        `Fase ideal: ${
          producto.etapaFisiologicaIdeal === 'ESTRES_NECESARIO'
            ? 'estrés necesario'
            : 'energía / balance'
        }`,
      );
    }

    return items.slice(0, 3);
  });

  agregar(): void {
    const producto = this.producto();
    if (!this.disponible()) {
      return;
    }
    const presentaciones = producto.presentaciones ?? [];
    const elegida =
      presentaciones.find((presentacion) => presentacion.disponibles > 0) ??
      presentaciones[0] ??
      null;

    this.carrito.agregar(producto, 1, elegida);
    const formato = elegida ? ` · ${elegida.nombre}` : '';
    this.notification.exito(`${producto.nombre}${formato} agregado al pedido.`);
  }
}
