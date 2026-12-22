import { Injectable, computed, effect, signal } from '@angular/core';
import { environment } from '../config/environment';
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
  /** Precio de esa presentación (sin IGV). */
  precio: number;
  cantidad: number;
  /** Presentaciones completas que el stock permite comprar. */
  disponibles: number;
  unidadMedida: string | null;
  imagenUrl: string | null;
}

const STORAGE_KEY = 'agrocorp_carrito';

/**
 * Carrito de compras persistido en localStorage, aislado por usuario (F3).
 *
 * Cada línea representa una presentación concreta (saco 50 kg, frasco 250 ml),
 * por eso la clave es producto + presentación: el mismo insumo puede convivir
 * en dos formatos distintos.
 *
 * La clave de almacenamiento incluye el id del usuario guardado en
 * `environment.userKey`; así dos cuentas en el mismo navegador no comparten
 * pedido y al cerrar sesión se limpia el carrito del usuario que sale.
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
    // Persiste automáticamente ante cualquier cambio en la clave del usuario.
    effect(() => {
      const lineas = this._lineas();
      const clave = this.claveStorage();
      if (lineas.length === 0) {
        localStorage.removeItem(clave);
      } else {
        localStorage.setItem(clave, JSON.stringify(lineas));
      }
    });
  }

  /**
   * Recarga el carrito del usuario autenticado actual. Se llama desde
   * AuthService después de guardar la sesión (login/registro).
   */
  recargarParaUsuario(): void {
    this._lineas.set(this.leer());
  }

  /**
   * Cierra la sesión del carrito: borra la clave del usuario actual y deja
   * las líneas vacías. Debe llamarse antes de eliminar la sesión de
   * localStorage.
   */
  limpiarSesion(): void {
    const clave = this.claveStorage();
    this._lineas.set([]);
    localStorage.removeItem(clave);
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

  /**
   * F2/F3: refresca el carrito contra el catálogo vigente antes de confirmar.
   *
   * - Actualiza precio, stock disponible (usando `disponibles` que calcula el
   *   servidor por presentación), factor y nombre.
   * - Ajusta cantidades al stock real y retira líneas agotadas o inexistentes.
   */
  reconciliarConCatalogo(productos: ProductoQuimico[]): {
    actualizadas: number;
    retiradas: number;
  } {
    const porId = new Map(productos.map((producto) => [producto.id, producto]));
    let actualizadas = 0;
    let retiradas = 0;

    this._lineas.update((lineas) => {
      const resultado: LineaCarrito[] = [];

      for (const linea of lineas) {
        const producto = porId.get(linea.productoId);
        if (!producto) {
          retiradas++;
          continue;
        }

        let precio = producto.precio;
        let disponibles: number;
        let factorBase = producto.unidadesPorPresentacion || 1;
        let presentacionNombre = producto.presentacion;

        // H01: toda línea debe llevar una presentación real. Las líneas
        // antiguas sin presentación se migran a la presentación por defecto.
        let presentacion =
          linea.presentacionId != null
            ? (producto.presentaciones ?? []).find((item) => item.id === linea.presentacionId)
            : undefined;

        if (linea.presentacionId != null && !presentacion) {
          retiradas++;
          continue;
        }

        if (!presentacion) {
          presentacion = this.presentacionPorDefecto(producto) ?? undefined;
          if (!presentacion) {
            // El producto no tiene formatos vendibles.
            retiradas++;
            continue;
          }
        }

        precio = presentacion.precio;
        disponibles = presentacion.disponibles;
        factorBase = presentacion.factorBase;
        presentacionNombre = presentacion.nombre;
        const presentacionId = presentacion.id;

        if (disponibles <= 0) {
          retiradas++;
          continue;
        }

        const cantidad = Math.min(linea.cantidad, disponibles);
        if (
          precio !== linea.precio ||
          cantidad !== linea.cantidad ||
          disponibles !== linea.disponibles ||
          lineasCambioDeNombre(linea, producto.nombre, presentacionNombre)
        ) {
          actualizadas++;
        }

        resultado.push({
          ...linea,
          presentacionId,
          nombre: producto.nombre,
          presentacionNombre,
          factorBase,
          precio,
          cantidad,
          disponibles,
          unidadMedida: producto.unidadMedida,
          imagenUrl: producto.imagenUrl,
        });
      }

      return resultado;
    });

    return { actualizadas, retiradas };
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

  private claveStorage(): string {
    const usuarioId = this.usuarioIdGuardado();
    return usuarioId ? `${STORAGE_KEY}_${usuarioId}` : `${STORAGE_KEY}_anon`;
  }

  private usuarioIdGuardado(): string | null {
    try {
      const raw = localStorage.getItem(environment.userKey);
      if (!raw) {
        return null;
      }
      const usuario = JSON.parse(raw) as { id?: number | string };
      return usuario?.id != null ? String(usuario.id) : null;
    } catch {
      return null;
    }
  }

  private leer(): LineaCarrito[] {
    const raw = localStorage.getItem(this.claveStorage());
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

function lineasCambioDeNombre(
  linea: LineaCarrito,
  nombre: string,
  presentacionNombre: string | null,
): boolean {
  return linea.nombre !== nombre || linea.presentacionNombre !== presentacionNombre;
}
