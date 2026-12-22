import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { environment } from '../config/environment';
import { CarritoService } from './carrito.service';
import {
  AuthResponse,
  LoginRequest,
  RegisterRequest,
  RegistroResponse,
  Rol,
  UsuarioResponse,
} from '../models/api.models';

/**
 * Estado de sesión basado en Signals.
 *
 * Guarda token y usuario en localStorage para sobrevivir recargas, y expone
 * `usuario`, `autenticado` y `esAdmin` como signals derivados para que la
 * plantilla reaccione sin suscripciones manuales.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly carrito = inject(CarritoService);

  private readonly _usuario = signal<UsuarioResponse | null>(this.leerUsuarioGuardado());
  private readonly _token = signal<string | null>(localStorage.getItem(environment.tokenKey));

  /** Usuario actual (null si no hay sesión). */
  readonly usuario = this._usuario.asReadonly();

  /** true cuando existe un usuario con token. */
  readonly autenticado = computed(() => this._usuario() !== null && this._token() !== null);

  /** Rol activo, útil para mostrar u ocultar acciones. */
  readonly rol = computed<Rol | null>(() => this._usuario()?.rol?.nombre ?? null);

  readonly esAdmin = computed(() => this.rol() === 'ADMIN');
  readonly esAgronomo = computed(() => this.rol() === 'AGRONOMO' || this.esAdmin());
  readonly esCajero = computed(() => this.rol() === 'CAJERO');
  readonly esCliente = computed(() => this.rol() === 'CLIENTE');

  /** F4: ADMIN, AGRONOMO y CAJERO acceden al panel con menú según su rol. */
  readonly puedePanel = computed(() => {
    const rol = this.rol();
    return rol === 'ADMIN' || rol === 'AGRONOMO' || rol === 'CAJERO';
  });

  /** Ruta inicial del panel según el rol (null para clientes/visitantes). */
  readonly rutaPanel = computed<string | null>(() => {
    switch (this.rol()) {
      case 'ADMIN':
        return '/admin';
      case 'AGRONOMO':
        return '/admin/insumos';
      case 'CAJERO':
        return '/admin/caja';
      default:
        return null;
    }
  });

  readonly etiquetaPanel = computed(() => {
    switch (this.rol()) {
      case 'ADMIN':
        return 'Panel de administración';
      case 'AGRONOMO':
        return 'Panel agronómico';
      case 'CAJERO':
        return 'Caja de tienda';
      default:
        return 'Panel';
    }
  });

  /** Nombre para mostrar en la barra de navegación. */
  readonly nombreCorto = computed(() => {
    const nombre = this._usuario()?.nombre ?? '';
    return nombre.split(' ')[0] || '';
  });

  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${environment.apiUrl}/auth/login`, request)
      .pipe(tap((respuesta) => this.guardarSesion(respuesta)));
  }

  /** H15: el backend responde igual exista o no el correo; no se inicia sesión. */
  registrar(request: RegisterRequest): Observable<RegistroResponse> {
    return this.http.post<RegistroResponse>(`${environment.apiUrl}/auth/register`, request);
  }

  /** Revalida el perfil con el token actual (útil al recargar la app). */
  refrescarPerfil(): Observable<UsuarioResponse> {
    return this.http
      .get<UsuarioResponse>(`${environment.apiUrl}/auth/me`)
      .pipe(tap((usuario) => this.actualizarUsuario(usuario)));
  }

  token(): string | null {
    return this._token();
  }

  cerrarSesion(): void {
    // F3: limpia el carrito del usuario que sale antes de borrar su sesión.
    this.carrito.limpiarSesion();
    localStorage.removeItem(environment.tokenKey);
    localStorage.removeItem(environment.userKey);
    this._token.set(null);
    this._usuario.set(null);
    void this.router.navigate(['/']);
  }

  private guardarSesion(respuesta: AuthResponse): void {
    localStorage.setItem(environment.tokenKey, respuesta.accessToken);
    this._token.set(respuesta.accessToken);
    this.actualizarUsuario(respuesta.usuario);
    // F3: carga el carrito propio del usuario que acaba de iniciar sesión.
    this.carrito.recargarParaUsuario();
  }

  private actualizarUsuario(usuario: UsuarioResponse): void {
    localStorage.setItem(environment.userKey, JSON.stringify(usuario));
    this._usuario.set(usuario);
  }

  private leerUsuarioGuardado(): UsuarioResponse | null {
    const raw = localStorage.getItem(environment.userKey);
    if (!raw) {
      return null;
    }
    try {
      return JSON.parse(raw) as UsuarioResponse;
    } catch {
      localStorage.removeItem(environment.userKey);
      return null;
    }
  }
}
