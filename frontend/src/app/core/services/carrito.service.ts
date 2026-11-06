import { Injectable, computed, effect, signal } from '@angular/core';
import { ProductoQuimico } from '../models/api.models';

export interface LineaCarrito {
  productoId: number;
  nombre: string;
  precio: number;
  cantidad: number;
  stock: number;
  unidadMedida: string | null;
  imagenUrl: string | null;
}

const STORAGE_KEY = 'agrocorp_carrito';

/**
 * Carrito de compras persistido en localStorage.
 * Se modela con signals para que navbar, detalle y checkout reaccionen juntos.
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

  agregar(producto: ProductoQuimico, cantidad: number): void {
    if (producto.stock <= 0 || cantidad <= 0) {
      return;
    }

    this._lineas.update((lineas) => {
      const existente = lineas.find((linea) => linea.productoId === producto.id);

      if (existente) {
        return lineas.map((linea) =>
          linea.productoId === producto.id
            ? { ...linea, cantidad: Math.min(linea.cantidad + cantidad, producto.stock) }
            : linea,
        );
      }

      return [
        ...lineas,
        {
          productoId: producto.id,
          nombre: producto.nombre,
          precio: producto.precio,
          cantidad: Math.min(cantidad, producto.stock),
          stock: producto.stock,
          unidadMedida: producto.unidadMedida,
          imagenUrl: producto.imagenUrl,
        },
      ];
    });
  }

  actualizarCantidad(productoId: number, cantidad: number): void {
    if (cantidad <= 0) {
      this.quitar(productoId);
      return;
    }
    this._lineas.update((lineas) =>
      lineas.map((linea) =>
        linea.productoId === productoId
          ? { ...linea, cantidad: Math.min(cantidad, linea.stock) }
          : linea,
      ),
    );
  }

  quitar(productoId: number): void {
    this._lineas.update((lineas) => lineas.filter((linea) => linea.productoId !== productoId));
  }

  vaciar(): void {
    this._lineas.set([]);
  }

  private leer(): LineaCarrito[] {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return [];
    }
    try {
      return JSON.parse(raw) as LineaCarrito[];
    } catch {
      return [];
    }
  }
}
