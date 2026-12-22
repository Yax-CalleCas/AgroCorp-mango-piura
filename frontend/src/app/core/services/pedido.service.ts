import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../config/environment';
import {
  AprobarPagoRequest,
  EstadoPedido,
  MetodosPagoResponse,
  Pago,
  PagoCaja,
  PagoConfirmarRequest,
  PagoIntencionRequest,
  PagoIntencionResponse,
  PagoRequest,
  Pedido,
  PedidoRequest,
  RechazarPagoRequest,
} from '../models/api.models';

/**
 * Pedidos y pagos del cliente autenticado.
 *
 * El cliente nunca calcula montos: envía la modalidad y el backend responde
 * con montoEsperado. Las acciones de pago devuelven el estado real, no
 * suposiciones locales.
 */
@Injectable({ providedIn: 'root' })
export class PedidoService {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/pedidos`;

  registrar(request: PedidoRequest): Observable<Pedido> {
    return this.http.post<Pedido>(this.base, request);
  }

  listar(): Observable<Pedido[]> {
    return this.http.get<Pedido[]>(this.base);
  }

  obtener(id: number): Observable<Pedido> {
    return this.http.get<Pedido>(`${this.base}/${id}`);
  }

  cambiarEstado(id: number, estado: EstadoPedido): Observable<Pedido> {
    const params = new HttpParams().set('estado', estado);
    return this.http.patch<Pedido>(`${this.base}/${id}/estado`, null, { params });
  }

  // ------------------------------------------------------------------
  // Nuevo flujo de pago con QR
  // ------------------------------------------------------------------

  /** Crea o reutiliza la intención de pago. Sin monto: lo calcula el servidor. */
  crearIntencion(id: number, request: PagoIntencionRequest): Observable<PagoIntencionResponse> {
    return this.http.post<PagoIntencionResponse>(`${this.base}/${id}/pago/intencion`, request);
  }

  /** Estado del pago con su historial de eventos. */
  estadoPago(id: number): Observable<Pago> {
    return this.http.get<Pago>(`${this.base}/${id}/pago`);
  }

  /** PNG del QR vigente como blob (para <img> con object URL). */
  qrBlob(id: number): Observable<Blob> {
    return this.http.get(`${this.base}/${id}/pago/qr`, { responseType: 'blob' });
  }

  /** Declara el pago. El backend decide: EN_VERIFICACION, COMPLETADO o 409. */
  confirmarDeclaracion(id: number, request: PagoConfirmarRequest): Observable<Pago> {
    return this.http.post<Pago>(`${this.base}/${id}/pago/confirmar`, request);
  }

  // ------------------------------------------------------------------
  // Wrappers legacy (@Deprecated en backend)
  // ------------------------------------------------------------------

  /** @deprecated usar crearIntencion. */
  registrarPago(id: number, request: PagoRequest): Observable<Pago> {
    return this.http.post<Pago>(`${this.base}/${id}/pago`, request);
  }

  /** @deprecated usar confirmarDeclaracion. */
  confirmarPago(id: number, codigoOperacion?: string): Observable<Pago> {
    let params = new HttpParams();
    if (codigoOperacion) {
      params = params.set('codigoOperacion', codigoOperacion);
    }
    return this.http.patch<Pago>(`${this.base}/${id}/pago/confirmar`, null, { params });
  }

  // ------------------------------------------------------------------
  // Administración de pagos (conciliación, solo ADMIN)
  // ------------------------------------------------------------------

  /** Cola de conciliación. estado='TODOS' para ver todo. */
  pagosAdmin(estado = 'EN_VERIFICACION'): Observable<Pago[]> {
    const params = new HttpParams().set('estado', estado);
    return this.http.get<Pago[]>(`${environment.apiUrl}/admin/pagos/pendientes`, { params });
  }

  pagoAdmin(pagoId: number): Observable<Pago> {
    return this.http.get<Pago>(`${environment.apiUrl}/admin/pagos/${pagoId}`);
  }

  aprobarPago(pagoId: number, request: AprobarPagoRequest): Observable<Pago> {
    return this.http.post<Pago>(`${environment.apiUrl}/admin/pagos/${pagoId}/aprobar`, request);
  }

  rechazarPago(pagoId: number, request: RechazarPagoRequest): Observable<Pago> {
    return this.http.post<Pago>(`${environment.apiUrl}/admin/pagos/${pagoId}/rechazar`, request);
  }

  // ------------------------------------------------------------------
  // Métodos de pago disponibles (público)
  // ------------------------------------------------------------------

  /** S1/C4: métodos de pago habilitados realmente por el servidor. */
  metodosPago(): Observable<MetodosPagoResponse> {
    return this.http.get<MetodosPagoResponse>(`${environment.apiUrl}/pagos/metodos`);
  }

  // ------------------------------------------------------------------
  // Caja (S4/F1): ADMIN o CAJERO confirman el cobro en tienda
  // ------------------------------------------------------------------

  /** Cola de pagos en tienda pendientes de cobro. */
  cajaPendientes(): Observable<PagoCaja[]> {
    return this.http.get<PagoCaja[]>(`${environment.apiUrl}/admin/pagos/caja/pendientes`);
  }

  confirmarCobroTienda(pedidoId: number, observacion?: string): Observable<Pago> {
    return this.http.post<Pago>(
      `${environment.apiUrl}/admin/pagos/pedidos/${pedidoId}/tienda/confirmar`,
      { observacion },
    );
  }
}
