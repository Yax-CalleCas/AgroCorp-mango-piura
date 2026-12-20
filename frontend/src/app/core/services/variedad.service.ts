import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../config/environment';
import {
  CampanaMangoResponse,
  EtapaFenologica,
  EtapaRequest,
  VariedadMango,
  VariedadRequest,
} from '../models/api.models';

/**
 * Variedades de mango y etapas fenológicas.
 */
@Injectable({ providedIn: 'root' })
export class VariedadService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/variedades`;

  listar(): Observable<VariedadMango[]> {
    return this.http.get<VariedadMango[]>(this.base);
  }

  obtener(id: number): Observable<VariedadMango> {
    return this.http.get<VariedadMango>(`${this.base}/${id}`);
  }

  crear(request: VariedadRequest): Observable<VariedadMango> {
    return this.http.post<VariedadMango>(this.base, request);
  }

  actualizar(id: number, request: VariedadRequest): Observable<VariedadMango> {
    return this.http.put<VariedadMango>(`${this.base}/${id}`, request);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }
}

/**
 * Etapas fenológicas por variedad y fase fisiológica.
 */
@Injectable({ providedIn: 'root' })
export class EtapaService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/etapas`;

  listar(variedadId?: number, faseFisiologica?: string): Observable<EtapaFenologica[]> {
    let params = new HttpParams();
    if (variedadId) {
      params = params.set('variedadId', variedadId);
    }
    if (faseFisiologica) {
      params = params.set('faseFisiologica', faseFisiologica);
    }
    return this.http.get<EtapaFenologica[]>(this.base, { params });
  }

  /**
   * Etapas de la campaña de mango (ciclo Kent) enriquecidas con imagen,
   * recomendaciones generales, errores comunes e insumos recomendados.
   */
  campanaMango(): Observable<CampanaMangoResponse> {
    return this.http.get<CampanaMangoResponse>(`${this.base}/campana-mango`);
  }

  obtener(id: number): Observable<EtapaFenologica> {
    return this.http.get<EtapaFenologica>(`${this.base}/${id}`);
  }

  crear(request: EtapaRequest): Observable<EtapaFenologica> {
    return this.http.post<EtapaFenologica>(this.base, request);
  }

  actualizar(id: number, request: EtapaRequest): Observable<EtapaFenologica> {
    return this.http.put<EtapaFenologica>(`${this.base}/${id}`, request);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }
}
