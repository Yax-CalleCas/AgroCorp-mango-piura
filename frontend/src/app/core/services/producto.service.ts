import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../config/environment';
import {
  PlagaEnfermedad,
  PlagaRequest,
  Presentacion,
  ProductoFiltros,
  ProductoQuimico,
  ProductoRequest,
} from '../models/api.models';

/**
 * Catálogo de insumos agrícolas (fichas técnicas y filtros).
 */
@Injectable({ providedIn: 'root' })
export class ProductoService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/productos`;

  listar(filtros: ProductoFiltros = {}): Observable<ProductoQuimico[]> {
    let params = new HttpParams();

    if (filtros.nombre?.trim()) {
      params = params.set('nombre', filtros.nombre.trim());
    }
    if (filtros.tipo) {
      params = params.set('tipo', filtros.tipo);
    }
    if (filtros.categoria) {
      params = params.set('categoria', filtros.categoria);
    }
    if (filtros.plagaId) {
      params = params.set('plagaId', filtros.plagaId);
    }
    if (filtros.etapaId) {
      params = params.set('etapaId', filtros.etapaId);
    }
    if (filtros.faseFisiologica) {
      params = params.set('faseFisiologica', filtros.faseFisiologica);
    }
    if (filtros.tipoAplicacion) {
      params = params.set('tipoAplicacion', filtros.tipoAplicacion);
    }
    if (filtros.soloConStock) {
      params = params.set('soloConStock', 'true');
    }

    return this.http.get<ProductoQuimico[]>(this.base, { params });
  }

  obtener(id: number): Observable<ProductoQuimico> {
    return this.http.get<ProductoQuimico>(`${this.base}/${id}`);
  }

  categorias(): Observable<string[]> {
    return this.http.get<string[]>(`${this.base}/categorias`);
  }

  porPlaga(plagaId: number): Observable<ProductoQuimico[]> {
    return this.http.get<ProductoQuimico[]>(`${this.base}/plaga/${plagaId}`);
  }

  porEtapa(etapaId: number): Observable<ProductoQuimico[]> {
    return this.http.get<ProductoQuimico[]>(`${this.base}/etapa/${etapaId}`);
  }

  /** Formatos sugeridos (sacos, frascos, sobres) con precio proporcional. */
  presentacionesSugeridas(id: number): Observable<Presentacion[]> {
    return this.http.get<Presentacion[]>(`${this.base}/${id}/presentaciones-sugeridas`);
  }

  crear(request: ProductoRequest): Observable<ProductoQuimico> {
    return this.http.post<ProductoQuimico>(this.base, request);
  }

  actualizar(id: number, request: ProductoRequest): Observable<ProductoQuimico> {
    return this.http.put<ProductoQuimico>(`${this.base}/${id}`, request);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }
}

/**
 * Catálogos agronómicos: variedades, plagas y etapas fenológicas.
 */
@Injectable({ providedIn: 'root' })
export class CatalogoService {
  private readonly http = inject(HttpClient);
  private readonly base = environment.apiUrl;

  listarPlagas(tipo?: string): Observable<PlagaEnfermedad[]> {
    let params = new HttpParams();
    if (tipo) {
      params = params.set('tipo', tipo);
    }
    return this.http.get<PlagaEnfermedad[]>(`${this.base}/plagas`, { params });
  }

  obtenerPlaga(id: number): Observable<PlagaEnfermedad> {
    return this.http.get<PlagaEnfermedad>(`${this.base}/plagas/${id}`);
  }

  crearPlaga(request: PlagaRequest): Observable<PlagaEnfermedad> {
    return this.http.post<PlagaEnfermedad>(`${this.base}/plagas`, request);
  }

  actualizarPlaga(id: number, request: PlagaRequest): Observable<PlagaEnfermedad> {
    return this.http.put<PlagaEnfermedad>(`${this.base}/plagas/${id}`, request);
  }

  eliminarPlaga(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/plagas/${id}`);
  }
}
