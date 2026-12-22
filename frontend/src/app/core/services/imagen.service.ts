import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../config/environment';
import { ImagenSubida } from '../models/api.models';

/**
 * Resuelve rutas de imágenes que llegan relativas desde el backend
 * ("/img/productos/x.jpg") a una URL absoluta utilizable en <img src>,
 * y sube nuevas imágenes desde el equipo del administrador.
 *
 * El backend sirve las imágenes en el mismo host que la API, así que se
 * deriva de apiUrl para no duplicar configuración.
 */
@Injectable({ providedIn: 'root' })
export class ImagenService {
  private readonly http = inject(HttpClient);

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

  /**
   * Sube un archivo al backend y devuelve la ruta pública para guardarla en
   * el registro correspondiente.
   *
   * @param carpeta Subcarpeta permitida: etapas, productos, variedades o plagas.
   */
  subir(
    archivo: File,
    carpeta: 'etapas' | 'productos' | 'variedades' | 'plagas' | 'documentos',
  ): Observable<ImagenSubida> {
    const datos = new FormData();
    datos.append('archivo', archivo, archivo.name);
    return this.http.post<ImagenSubida>(`${environment.apiUrl}/imagenes/${carpeta}`, datos);
  }
}
