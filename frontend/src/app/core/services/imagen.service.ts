import { Injectable, inject } from '@angular/core';
import { environment } from '../config/environment';

/**
 * Resuelve rutas de imágenes que llegan relativas desde el backend
 * ("/img/productos/x.jpg") a una URL absoluta utilizable en <img src>.
 *
 * El backend sirve las imágenes en el mismo host que la API, así que se
 * deriva del apiUrl para no duplicar configuración.
 */
@Injectable({ providedIn: 'root' })
export class ImagenService {
  /** Host del backend sin el sufijo /api. */
  private readonly origen = environment.apiUrl.replace(/\/api\/?$/, '');

  /**
   * Devuelve la URL completa de la imagen.
   * Acepta rutas relativas del backend o URLs absolutas (http...).
   */
  resolver(ruta: string | null | undefined, respaldo = 'assets/img/placeholder.svg'): string {
    if (!ruta || ruta.trim() === '') {
      return respaldo;
    }
    if (ruta.startsWith('http://') || ruta.startsWith('https://') || ruta.startsWith('data:')) {
      return ruta;
    }
    return `${this.origen}${ruta.startsWith('/') ? '' : '/'}${ruta}`;
  }
}
