import { Injectable, computed, effect, signal } from '@angular/core';
import { Presentacion, ProductoQuimico } from '../models/api.models';

export interface LineaCarrito {
  productoId: number;
  /** Presentación elegida; null = presentación heredada del producto. */
  presentacionId: number | null;
  nombre: string;
  /** Ej. "Saco 50 kg"; null en líneas antiguas. */
  presentacionNombre: string | null;
  /** Unidades base que contiene la presentación (kg, L...). */
  factorBase: number;
  /** Precio de esa presentación. */
  precio: number;
  cantidad: number;
  /** Presentaciones completas que el stock permite comprar. */
  disponibles: number;
  unidadMedida: string | null;
  imagenUrl: string | null;
}

const STORAGE_KEY = 'agrocorp_carrito';

/**
 * Carrito de compras persistido en localStorage.
 *
 * Cada línea representa una presentación concreta (saco 50 kg, frasco 250 ml),
 * por eso la clave es producto + presentación: el mismo insumo puede convivir
 * en dos formatos distintos.
 */
@Injectable({ providedIn: 'root' })
export class CarritoService {
  private readonly _lineas = signal<LineaCarrito[]>(this.leer());

  readonly lineas = this._lineas.asReadonly();

  readonly totalItems = computed(() =>
    this._lineas().reduce((total, linea) => total + linea.cantidad, 0),
  );

  readonly subtotal = computed(() =>
    this._lineas().reduce((total, linea) => total + linea.precio * linea.cantidad, 0),
  );

  /** IGV peruano del 18 %, coherente con el backend. */
  readonly igv = computed(() => Math.round(this.subtotal() * 0.18 * 100) / 100);

  readonly total = computed(() => Math.round((this.subtotal() + this.igv()) * 100) / 100);

  readonly vacio = computed(() => this._lineas().length === 0);

  constructor() {
    // Persiste automáticamente ante cualquier cambio.
    effect(() => localStorage.setItem(STORAGE_KEY, JSON.stringify(this._lineas())));
  }

  /**
   * Agrega una presentación al carrito. Sin presentación explícita usa la
   * primera disponible del producto (o el comportamiento heredado).
   */
  agregar(producto: ProductoQuimico, cantidad: number, presentacion?: Presentacion | null): void {
    const elegida = presentacion ?? this.presentacionPorDefecto(producto);
    const disponibles = elegida
      ? elegida.disponibles
      : Math.max(0, Math.floor(producto.stock / (producto.unidadesPorPresentacion || 1)));

    if (disponibles <= 0 || cantidad <= 0) {
      return;
    }

    const precio = elegida ? elegida.precio : producto.precio;
    const factorBase = elegida ? elegida.factorBase : (producto.unidadesPorPresentacion || 1);
    const presentacionId = elegida?.id ?? null;

    this._lineas.update((lineas) => {
      const existente = lineas.find(
        (linea) =>
          linea.productoId === producto.id && linea.presentacionId === presentacionId,
      );

      if (existente) {
        return lineas.map((linea) =>
          linea === existente
            ? { ...linea, cantidad: Math.min(linea.cantidad + cantidad, disponibles) }
            : linea,
        );
      }

      return [
        ...lineas,
        {
          productoId: producto.id,
          presentacionId,
          nombre: producto.nombre,
          presentacionNombre: elegida?.nombre ?? producto.presentacion,
          factorBase,
          precio,
          cantidad: Math.min(cantidad, disponibles),
          disponibles,
          unidadMedida: producto.unidadMedida,
          imagenUrl: producto.imagenUrl,
        },
      ];
    });
  }

  actualizarCantidad(
    productoId: number,
    presentacionId: number | null,
    cantidad: number,
  ): void {
    if (cantidad <= 0) {
      this.quitar(productoId, presentacionId);
      return;
    }
    this._lineas.update((lineas) =>
      lineas.map((linea) =>
        linea.productoId === productoId && linea.presentacionId === presentacionId
          ? { ...linea, cantidad: Math.min(cantidad, linea.disponibles) }
          : linea,
      ),
    );
  }

  quitar(productoId: number, presentacionId: number | null): void {
    this._lineas.update((lineas) =>
      lineas.filter(
        (linea) =>
          !(linea.productoId === productoId && linea.presentacionId === presentacionId),
      ),
    );
  }

  vaciar(): void {
    this._lineas.set([]);
  }

  /** Primera presentación con stock; si no hay, la primera registrada. */
  private presentacionPorDefecto(producto: ProductoQuimico): Presentacion | null {
    const presentaciones = producto.presentaciones ?? [];
    return (
      presentaciones.find((presentacion) => presentacion.disponibles > 0) ??
      presentaciones[0] ??
      null
    );
  }

  private leer(): LineaCarrito[] {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return [];
    }
    try {
      const guardadas = JSON.parse(raw) as Array<Partial<LineaCarrito> & { stock?: number }>;
      // Migración de carritos guardados antes de las presentaciones.
      return guardadas.map((linea) => ({
        productoId: linea.productoId ?? 0,
        presentacionId: linea.presentacionId ?? null,
        nombre: linea.nombre ?? '',
        presentacionNombre: linea.presentacionNombre ?? null,
        factorBase: linea.factorBase ?? 1,
        precio: linea.precio ?? 0,
        cantidad: linea.cantidad ?? 1,
        disponibles: linea.disponibles ?? linea.stock ?? 0,
        unidadMedida: linea.unidadMedida ?? null,
        imagenUrl: linea.imagenUrl ?? null,
      }));
    } catch {
      return [];
    }
  }
}
