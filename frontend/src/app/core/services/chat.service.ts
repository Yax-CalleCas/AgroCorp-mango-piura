import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../config/environment';
import {
  BloqueoCuenta,
  Calificacion,
  ChatRequest,
  ChatResponse,
  CrearUsuarioRequest,
  Dashboard,
  DlqMensaje,
  HistorialChat,
  UsuarioAdmin,
} from '../models/api.models';

/**
 * Chatbot agronómico híbrido.
 */
@Injectable({ providedIn: 'root' })
export class ChatService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/chat`;

  enviar(request: ChatRequest): Observable<ChatResponse> {
    return this.http.post<ChatResponse>(this.base, request);
  }

  historial(): Observable<HistorialChat[]> {
    return this.http.get<HistorialChat[]>(`${this.base}/historial`);
  }
}

/**
 * Calificaciones de pedidos entregados.
 */
@Injectable({ providedIn: 'root' })
export class CalificacionService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/calificaciones`;

  registrar(pedidoId: number, puntuacion: number, comentario?: string): Observable<Calificacion> {
    return this.http.post<Calificacion>(`${this.base}/pedido/${pedidoId}`, {
      puntuacion,
      comentario,
    });
  }

  listar(puntuacion?: number): Observable<Calificacion[]> {
    const url = puntuacion ? `${this.base}?puntuacion=${puntuacion}` : this.base;
    return this.http.get<Calificacion[]>(url);
  }

  promedio(): Observable<number> {
    return this.http.get<number>(`${this.base}/promedio`);
  }

  mias(): Observable<Calificacion[]> {
    return this.http.get<Calificacion[]>(`${this.base}/mias`);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.base}/${id}`);
  }
}

/**
 * Panel de administración: usuarios, bloqueos y mensajería.
 */
@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/admin`;

  dashboard(): Observable<Dashboard> {
    return this.http.get<Dashboard>(`${this.base}/dashboard`);
  }

  usuarios(rol?: string, activo?: boolean): Observable<UsuarioAdmin[]> {
    const query = new URLSearchParams();
    if (rol) {
      query.set('rol', rol);
    }
    if (activo !== undefined) {
      query.set('activo', String(activo));
    }
    const suffix = query.toString() ? `?${query.toString()}` : '';
    return this.http.get<UsuarioAdmin[]>(`${this.base}/usuarios${suffix}`);
  }

  crearUsuario(request: CrearUsuarioRequest): Observable<UsuarioAdmin> {
    return this.http.post<UsuarioAdmin>(`${this.base}/usuarios`, request);
  }

  cambiarRol(id: number, rol: string): Observable<UsuarioAdmin> {
    return this.http.patch<UsuarioAdmin>(`${this.base}/usuarios/${id}/rol?rol=${rol}`, null);
  }

  cambiarEstado(id: number, activo: boolean): Observable<UsuarioAdmin> {
    return this.http.patch<UsuarioAdmin>(
      `${this.base}/usuarios/${id}/estado?activo=${activo}`,
      null,
    );
  }

  // ------------------------------------------------------------------
  // Bloqueo progresivo de cuentas (BR-A13)
  // ------------------------------------------------------------------

  estadoBloqueo(usuarioId: number): Observable<BloqueoCuenta> {
    return this.http.get<BloqueoCuenta>(`${this.base}/usuarios/${usuarioId}/bloqueo`);
  }

  cuentasBloqueadas(): Observable<BloqueoCuenta[]> {
    return this.http.get<BloqueoCuenta[]>(`${this.base}/usuarios/bloqueados`);
  }

  desbloquear(usuarioId: number, motivo: string): Observable<BloqueoCuenta> {
    return this.http.post<BloqueoCuenta>(`${this.base}/usuarios/${usuarioId}/desbloquear`, {
      motivo,
    });
  }

  // ------------------------------------------------------------------
  // DLQ (BR-M12)
  // ------------------------------------------------------------------

  mensajesDlq(): Observable<DlqMensaje[]> {
    return this.http.get<DlqMensaje[]>(`${this.base}/mensajes/dlq`);
  }

  reprocesarDlq(id: string): Observable<DlqMensaje> {
    return this.http.post<DlqMensaje>(`${this.base}/mensajes/dlq/${id}/reprocesar`, null);
  }
}
