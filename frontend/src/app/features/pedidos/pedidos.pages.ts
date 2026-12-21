import { Component, OnDestroy, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { PedidoService } from '../../core/services/pedido.service';
import { CarritoService } from '../../core/services/carrito.service';
import { CalificacionService } from '../../core/services/chat.service';
import { NotificationService } from '../../core/services/notification.service';
import {
  ApiError,
  EstadoPago,
  ModalidadPago,
  Pago,
  PagoIntencionResponse,
  Pedido,
  PedidoRequest,
} from '../../core/models/api.models';
import {
  CuentaRegresivaPipe,
  EstadoPagoPipe,
  EstadoPedidoPipe,
  FechaPipe,
  ModalidadPagoPipe,
  MotivoRechazoPipe,
  SolesPipe,
} from '../../shared/pipes/formato.pipes';
import { EmptyStateComponent } from '../../shared/ui/empty-state.component';
import { IconComponent } from '../../shared/ui/icon.component';
import { ModalComponent } from '../../shared/ui/modal.component';
import { AuthService } from '../../core/services/auth.service';
import { ConfirmService } from '../../shared/ui/confirm.service';
import { ImagenComponent } from '../../shared/ui/imagen.component';
import { ImagenService } from '../../core/services/imagen.service';

/**
 * Checkout: revisa el carrito, muestra el resumen y registra el pedido.
 * El recálculo definitivo de importes lo hace el backend.
 *
 * El pago se elige DESPUÉS de crear el pedido, en "Mis pedidos": aquí solo se
 * informa que existen dos modalidades y que el monto lo fija el servidor.
 */
@Component({
  selector: 'app-carrito-page',
  standalone: true,
  imports: [
    RouterLink,
    SolesPipe,
    EstadoPedidoPipe,
    EmptyStateComponent,
    IconComponent,
    ImagenComponent,
  ],
  template: `
    <div class="container-page py-8 sm:py-12">
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <span class="eyebrow">
            <span class="h-1 w-1 rounded-full bg-brand-500"></span>
            Paso 1 de 2
          </span>
          <h1 class="section-title mt-2.5">Confirmar pedido</h1>
          <p class="section-subtitle">
            Revisa los insumos seleccionados. El subtotal, IGV y total se recalculan en el servidor
            al confirmar.
          </p>
        </div>
        <a routerLink="/insumos" class="btn-secondary">
          <app-icon name="plus" [tamano]="16" />
          Agregar insumos
        </a>
      </div>

      @if (pedidoCreado()) {
        <div
          class="mt-8 overflow-hidden rounded-2xl border border-brand-200 bg-gradient-to-br from-brand-50 to-white animate-scale-in"
        >
          <div class="flex flex-col gap-5 p-6 sm:flex-row sm:items-center sm:p-8">
            <span
              class="flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl bg-brand-700 text-white shadow-[0_16px_32px_-16px_rgba(4,120,87,0.8)]"
            >
              <app-icon name="circle-check" [tamano]="28" />
            </span>
            <div class="min-w-0 flex-1">
              <p class="text-[10px] font-bold uppercase tracking-[0.16em] text-brand-700">
                Pedido registrado
              </p>
              <h2 class="mt-1 font-display text-[24px] font-semibold text-ink-900">
                Pedido #{{ pedidoCreado()!.id }}
              </h2>
              <p class="mt-1.5 text-[13px] text-ink-600">
                Total del servidor:
                <strong class="font-semibold text-ink-900">{{ pedidoCreado()!.total | soles }}</strong>
                · Estado actual: {{ pedidoCreado()!.estadoPedido | estadoPedido }}
              </p>
            </div>
            <a routerLink="/pedidos" class="btn-primary shrink-0">
              <app-icon name="wallet" [tamano]="16" />
              Elegir forma de pago
            </a>
          </div>
          <div class="flex items-start gap-2 border-t border-brand-200/60 bg-white/60 px-6 py-3 text-[11px] text-ink-500 sm:px-8">
            <app-icon name="info" [tamano]="13" class="mt-0.5 shrink-0 text-brand-600" />
            El pedido quedó <strong class="font-semibold">NO PAGADO</strong>. Desde "Mis pedidos"
            puedes pagar por transferencia QR o elegir pago en tienda.
          </div>
        </div>
      }

      @if (carrito.vacio() && !pedidoCreado()) {
        <div class="mt-8">
          <app-empty-state
            titulo="Tu carrito está vacío"
            mensaje="Explora el catálogo de insumos y agrega productos para continuar."
            icono="cart"
          >
            <a routerLink="/insumos" class="btn-primary">Ver insumos</a>
            <a routerLink="/asesoramiento" class="btn-secondary">Ver recomendaciones</a>
          </app-empty-state>
        </div>
      } @else if (!carrito.vacio()) {
        <div class="mt-8 grid items-start gap-7 lg:grid-cols-[1fr_360px]">
          <div class="min-w-0">
            <div class="card overflow-hidden">
              <div class="flex items-center justify-between border-b border-ink-100 px-5 py-4">
                <h2 class="flex items-center gap-2 text-[12px] font-bold uppercase tracking-[0.12em] text-ink-900">
                  <app-icon name="cart" [tamano]="15" class="text-brand-600" />
                  Productos
                  <span class="badge-neutral">{{ carrito.lineas().length }}</span>
                </h2>
                <button
                  type="button"
                  class="inline-flex items-center gap-1 text-[11px] font-semibold text-danger-700 transition hover:text-danger-500"
                  (click)="vaciar()"
                >
                  <app-icon name="trash" [tamano]="12" />
                  Vaciar
                </button>
              </div>

              <ul class="divide-y divide-ink-100">
                @for (linea of carrito.lineas(); track linea.productoId + ':' + linea.presentacionId) {
                  <li class="flex flex-col gap-3 p-5 sm:flex-row sm:items-center">
                    <app-imagen
                      [src]="img.resolver(linea.imagenUrl)"
                      [alt]="linea.nombre"
                      contenedor="hidden h-14 w-14 shrink-0 rounded-xl sm:block"
                    />

                    <div class="min-w-0 flex-1">
                      <p class="text-[13px] font-bold leading-snug text-ink-900">{{ linea.nombre }}</p>
                      <p class="mt-0.5 text-[11px] text-ink-500">
                        {{ linea.presentacionNombre ?? 'Presentación' }} ·
                        {{ linea.precio | soles }}
                        @if (linea.unidadMedida) {
                          · {{ linea.factorBase }} {{ linea.unidadMedida }}
                        }
                      </p>
                      <p class="mt-1 flex items-center gap-1 text-[10px] text-ink-400">
                        <app-icon name="package" [tamano]="11" />
                        Presentaciones disponibles: {{ linea.disponibles }}
                      </p>
                    </div>

                    <div class="flex items-center gap-1.5">
                      <button
                        type="button"
                        class="flex h-8 w-8 items-center justify-center rounded-lg border border-ink-200 text-ink-600 transition hover:bg-ink-50 disabled:opacity-40"
                        (click)="carrito.actualizarCantidad(linea.productoId, linea.presentacionId, linea.cantidad - 1)"
                        aria-label="Disminuir cantidad"
                      >
                        <app-icon name="minus" [tamano]="13" />
                      </button>
                      <span class="w-9 text-center text-[13px] font-semibold tabular-nums text-ink-900">
                        {{ linea.cantidad }}
                      </span>
                      <button
                        type="button"
                        class="flex h-8 w-8 items-center justify-center rounded-lg border border-ink-200 text-ink-600 transition hover:bg-ink-50 disabled:opacity-40"
                        [disabled]="linea.cantidad >= linea.disponibles"
                        (click)="carrito.actualizarCantidad(linea.productoId, linea.presentacionId, linea.cantidad + 1)"
                        aria-label="Aumentar cantidad"
                      >
                        <app-icon name="plus" [tamano]="13" />
                      </button>
                    </div>

                    <div class="flex items-center justify-between gap-3 sm:w-28 sm:flex-col sm:items-end sm:gap-1">
                      <p class="text-[14px] font-bold tabular-nums text-ink-900">
                        {{ linea.precio * linea.cantidad | soles }}
                      </p>
                      <button
                        type="button"
                        class="text-[10px] font-semibold text-danger-700 transition hover:underline"
                        (click)="carrito.quitar(linea.productoId, linea.presentacionId)"
                      >
                        Quitar
                      </button>
                    </div>
                  </li>
                }
              </ul>
            </div>

            <div class="mt-4 flex items-start gap-2.5 rounded-xl border border-ink-200/70 bg-white px-4 py-3">
              <app-icon name="info" [tamano]="15" class="mt-0.5 shrink-0 text-brand-600" />
              <p class="text-[11px] leading-relaxed text-ink-500">
                Al confirmar, el servidor valida stock y precios vigentes. Si algún producto cambió,
                el total del pedido registrado será el definitivo.
              </p>
            </div>
          </div>

          <aside class="lg:sticky lg:top-[84px]">
            <div class="card overflow-hidden">
              <div class="border-b border-ink-100 px-6 py-4">
                <h2 class="text-[12px] font-bold uppercase tracking-[0.12em] text-ink-900">
                  Resumen del pedido
                </h2>
              </div>

              <div class="px-6 py-5">
                <dl class="space-y-2.5 text-[13px]">
                  <div class="flex justify-between text-ink-600">
                    <dt>Subtotal</dt>
                    <dd class="tabular-nums">{{ carrito.subtotal() | soles }}</dd>
                  </div>
                  <div class="flex justify-between text-ink-600">
                    <dt>IGV (18 %)</dt>
                    <dd class="tabular-nums">{{ carrito.igv() | soles }}</dd>
                  </div>
                  <div class="flex items-baseline justify-between border-t border-ink-200 pt-3">
                    <dt class="text-[13px] font-bold text-ink-900">Total</dt>
                    <dd class="font-display text-[24px] font-semibold leading-none tabular-nums text-ink-900">
                      {{ carrito.total() | soles }}
                    </dd>
                  </div>
                </dl>

                <button
                  type="button"
                  class="btn-primary mt-5 w-full"
                  [disabled]="enviando()"
                  (click)="confirmar()"
                >
                  @if (enviando()) {
                    <span class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"></span>
                    Registrando pedido...
                  } @else {
                    <app-icon name="shield-check" [tamano]="16" />
                    Confirmar pedido
                  }
                </button>

                <p class="mt-3 text-center text-[10px] leading-relaxed text-ink-400">
                  El total final lo calcula el servidor con los precios vigentes.
                </p>

                <div class="mt-4 space-y-2 border-t border-ink-100 pt-4">
                  <p class="text-[10px] font-bold uppercase tracking-wider text-ink-400">
                    Formas de pago disponibles
                  </p>
                  <div class="flex items-center gap-2 text-[11px] text-ink-600">
                    <app-icon name="qr" [tamano]="13" class="text-brand-700" />
                    Transferencia QR (verificación del abono)
                  </div>
                  <div class="flex items-center gap-2 text-[11px] text-ink-600">
                    <app-icon name="wallet" [tamano]="13" class="text-brand-700" />
                    Pago en tienda (queda NO PAGADO hasta caja)
                  </div>
                </div>
              </div>
            </div>
          </aside>
        </div>
      }
    </div>
  `,
})
export class CarritoPage {
  readonly carrito = inject(CarritoService);
  readonly img = inject(ImagenService);
  private readonly pedidoService = inject(PedidoService);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);

  readonly enviando = signal(false);
  readonly pedidoCreado = signal<Pedido | null>(null);

  async vaciar(): Promise<void> {
    const confirmado = await this.confirm.confirmar({
      titulo: 'Vaciar carrito',
      mensaje: 'Se quitarán todos los productos seleccionados. Esta acción no afecta pedidos ya registrados.',
      etiquetaConfirmar: 'Vaciar carrito',
      peligro: true,
    });
    if (confirmado) {
      this.carrito.vaciar();
      this.notify.info('Carrito vaciado.');
    }
  }

  confirmar(): void {
    if (this.carrito.vacio() || this.enviando()) {
      return;
    }

    const request: PedidoRequest = {
      items: this.carrito.lineas().map((linea) => ({
        productoId: linea.productoId,
        cantidad: linea.cantidad,
        presentacionId: linea.presentacionId,
      })),
    };

    this.enviando.set(true);

    this.pedidoService.registrar(request).subscribe({
      next: (pedido) => {
        this.enviando.set(false);
        this.pedidoCreado.set(pedido);
        this.carrito.vaciar();
        this.notify.exito(`Pedido #${pedido.id} registrado. Ahora elige cómo pagar.`);
      },
      error: () => {
        this.enviando.set(false);
      },
    });
  }
}

/**
 * Historial de pedidos con el flujo de pago por QR o en tienda.
 *
 * Reglas de UI:
 *  - Nunca se muestra "Pagado" hasta que el backend devuelva COMPLETADO.
 *  - PAGO_EN_TIENDA siempre se presenta como NO PAGADO hasta caja.
 *  - Los montos vienen del servidor; el formulario solo declara el comprobante.
 */
@Component({
  selector: 'app-pedidos-page',
  standalone: true,
  imports: [
    RouterLink,
    FormsModule,
    SolesPipe,
    FechaPipe,
    EstadoPedidoPipe,
    EstadoPagoPipe,
    ModalidadPagoPipe,
    MotivoRechazoPipe,
    CuentaRegresivaPipe,
    EmptyStateComponent,
    IconComponent,
    ModalComponent,
  ],
  template: `
    <div class="container-page py-8 sm:py-12">
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <span class="eyebrow">
            <span class="h-1 w-1 rounded-full bg-brand-500"></span>
            {{ auth.esAdmin() ? 'Operación' : 'Mi cuenta' }}
          </span>
          <h1 class="section-title mt-2.5">
            {{ auth.esAdmin() ? 'Todos los pedidos' : 'Mis pedidos' }}
          </h1>
          <p class="section-subtitle">
            Historial completo con estado del pedido, estado del pago y opción de calificar entregas.
          </p>
        </div>
        <a routerLink="/insumos" class="btn-secondary">
          <app-icon name="cart" [tamano]="16" />
          Seguir comprando
        </a>
      </div>

      @if (cargando()) {
        <div class="mt-8 space-y-4">
          @for (n of [1, 2, 3]; track n) {
            <div class="card overflow-hidden">
              <div class="flex items-center justify-between border-b border-ink-100 bg-ink-50/60 px-5 py-4">
                <div class="space-y-2">
                  <div class="skeleton h-4 w-32"></div>
                  <div class="skeleton h-3 w-40"></div>
                </div>
                <div class="skeleton h-6 w-24"></div>
              </div>
              <div class="space-y-2 p-5">
                <div class="skeleton h-3 w-2/3"></div>
                <div class="skeleton h-3 w-1/2"></div>
              </div>
            </div>
          }
        </div>
      } @else if (pedidos().length === 0) {
        <div class="mt-8">
          <app-empty-state
            titulo="No hay pedidos todavía"
            mensaje="Cuando realices tu primera compra aparecerá aquí con su trazabilidad completa."
            icono="package"
          >
            <a routerLink="/insumos" class="btn-primary">Explorar insumos</a>
          </app-empty-state>
        </div>
      } @else {
        <div class="mt-8 space-y-4">
          @for (pedido of pedidos(); track pedido.id) {
            <article class="card overflow-hidden transition duration-300 hover:border-ink-300">
              <header
                class="flex flex-wrap items-center justify-between gap-3 border-b border-ink-100 bg-ink-50/50 px-5 py-4"
              >
                <div class="flex items-center gap-3">
                  <span
                    class="flex h-10 w-10 items-center justify-center rounded-xl bg-white text-[11px] font-bold text-ink-700 ring-1 ring-inset ring-ink-200"
                  >
                    #{{ pedido.id }}
                  </span>
                  <div>
                    <p class="text-[13px] font-bold text-ink-900">
                      Pedido #{{ pedido.id }}
                      @if (auth.esAdmin()) {
                        <span class="font-normal text-ink-400"> · {{ pedido.nombreCliente }}</span>
                      }
                    </p>
                    <p class="mt-0.5 flex items-center gap-1 text-[11px] text-ink-500">
                      <app-icon name="clock" [tamano]="11" />
                      {{ pedido.fechaCreacion | fecha }}
                    </p>
                  </div>
                </div>
                <div class="flex flex-wrap items-center justify-end gap-2">
                  <span [class]="clasePago(pedido.pago?.estadoPago)">
                    {{ pedido.pago?.estadoPago | estadoPago }}
                  </span>
                  <span [class]="claseEstado(pedido.estadoPedido)">
                    {{ pedido.estadoPedido | estadoPedido }}
                  </span>
                  <span class="font-display text-[17px] font-semibold tabular-nums text-ink-900">
                    {{ pedido.total | soles }}
                  </span>
                </div>
              </header>

              <div class="p-5">
                <ul class="grid gap-1.5 text-[12px] text-ink-600 sm:grid-cols-2">
                  @for (detalle of pedido.detalles; track detalle.id) {
                    <li class="flex justify-between gap-4 rounded-lg bg-ink-50/60 px-3 py-1.5">
                      <span class="truncate">
                        <span class="font-semibold text-ink-700">{{ detalle.cantidad }}×</span>
                        {{ detalle.nombreProducto }}
                        @if (detalle.presentacionSnapshot) {
                          <span class="text-[10px] text-ink-400">· {{ detalle.presentacionSnapshot }}</span>
                        }
                      </span>
                      <span class="shrink-0 font-semibold tabular-nums text-ink-800">
                        {{ detalle.subtotal | soles }}
                      </span>
                    </li>
                  }
                </ul>

                <div
                  class="mt-4 flex flex-wrap items-center gap-x-5 gap-y-1 border-t border-ink-100 pt-3 text-[11px] text-ink-500"
                >
                  <span>Subtotal: <strong class="font-semibold tabular-nums text-ink-700">{{ pedido.subtotal | soles }}</strong></span>
                  <span>IGV: <strong class="font-semibold tabular-nums text-ink-700">{{ pedido.igv | soles }}</strong></span>
                  <span>Total: <strong class="font-semibold tabular-nums text-ink-900">{{ pedido.total | soles }}</strong></span>
                  @if (pedido.modalidadPago) {
                    <span>Modalidad: <strong class="font-semibold text-ink-700">{{ pedido.modalidadPago | modalidadPago }}</strong></span>
                  }
                </div>

                <!-- Aviso de pago en tienda: nunca "Pagado" -->
                @if (pedido.modalidadPago === 'PAGO_EN_TIENDA' && pedido.estadoPedido === 'PENDIENTE') {
                  <div class="mt-3 flex items-start gap-2 rounded-xl border border-warn-200 bg-warn-50/70 px-3.5 py-2.5">
                    <app-icon name="wallet" [tamano]="14" class="mt-0.5 shrink-0 text-warn-700" />
                    <p class="text-[11px] leading-relaxed text-warn-800">
                      Elegiste <strong>pago en tienda</strong>. Tu pedido está
                      <strong>NO PAGADO</strong> hasta que caja confirme el cobro.
                    </p>
                  </div>
                }

                @if (pedido.pago?.estadoPago === 'RECHAZADO') {
                  <div class="mt-3 rounded-xl border border-danger-200 bg-danger-50/70 px-3.5 py-3">
                    <div class="flex items-start gap-2">
                      <app-icon name="alert" [tamano]="14" class="mt-0.5 shrink-0 text-danger-700" />
                      <div class="min-w-0 flex-1">
                        <p class="text-[12px] font-semibold text-danger-800">
                          {{ pedido.pago?.motivoRechazo | motivoRechazo }}
                        </p>
                        <p class="mt-1 text-[11px] text-danger-700">
                          Esperado: <strong class="tabular-nums">{{ pedido.pago?.montoEsperado | soles }}</strong>
                          @if (pedido.pago?.montoRecibido != null) {
                            · Declarado: <strong class="tabular-nums">{{ pedido.pago?.montoRecibido | soles }}</strong>
                          }
                        </p>
                        <p class="mt-1 text-[11px] text-danger-700">
                          Transfiere exactamente {{ pedido.pago?.montoEsperado | soles }} y vuelve a declarar el pago.
                        </p>
                      </div>
                    </div>
                  </div>
                }

                @if (pedido.pago?.estadoPago === 'EN_VERIFICACION') {
                  <div class="mt-3 flex items-start gap-2 rounded-xl border border-brand-200 bg-brand-50/70 px-3.5 py-2.5">
                    <app-icon name="clock" [tamano]="14" class="mt-0.5 shrink-0 text-brand-700" />
                    <p class="text-[11px] leading-relaxed text-brand-800">
                      Estamos verificando tu pago. Un administrador revisará el abono y confirmará
                      el pedido. Esta pantalla se actualiza automáticamente.
                    </p>
                  </div>
                }

                <!-- Acciones -->
                @if (pedido.estadoPedido === 'PENDIENTE' || (auth.esAdmin() && (pedido.estadoPedido === 'PAGADO' || pedido.estadoPedido === 'EN_PROCESO' || pedido.estadoPedido === 'ENVIADO')) || (pedido.estadoPedido === 'ENTREGADO' && !pedido.calificado)) {
                  <div class="mt-4 flex flex-wrap gap-2">
                    @if (pedido.estadoPedido === 'PENDIENTE' && puedePagar(pedido)) {
                      <button type="button" class="btn-primary btn-sm" (click)="abrirPago(pedido)">
                        <app-icon name="wallet" [tamano]="14" />
                        @if (pedido.pago?.estadoPago === 'RECHAZADO' || pedido.pago?.estadoPago === 'EXPIRADO') {
                          Pagar el monto exacto
                        } @else if (pedido.pago?.estadoPago === 'PENDIENTE') {
                          Ver QR de pago
                        } @else {
                          Pagar pedido
                        }
                      </button>
                      <button type="button" class="btn-secondary btn-sm" (click)="cancelar(pedido)">
                        <app-icon name="x" [tamano]="14" />
                        Cancelar pedido
                      </button>
                    }

                    @if (auth.esAdmin() && (pedido.estadoPedido === 'PAGADO' || pedido.estadoPedido === 'EN_PROCESO')) {
                      <button type="button" class="btn-secondary btn-sm" (click)="avanzar(pedido)">
                        <app-icon name="truck" [tamano]="14" />
                        Pasar a {{ siguienteEstadoTexto(pedido.estadoPedido) }}
                      </button>
                    }

                    @if (auth.esAdmin() && pedido.estadoPedido === 'ENVIADO') {
                      <button type="button" class="btn-secondary btn-sm" (click)="avanzar(pedido)">
                        <app-icon name="circle-check" [tamano]="14" />
                        Marcar entregado
                      </button>
                    }

                    @if (pedido.estadoPedido === 'ENTREGADO' && !pedido.calificado) {
                      <button type="button" class="btn-secondary btn-sm" (click)="abrirCalificacion(pedido)">
                        <app-icon name="star" [tamano]="14" />
                        Calificar pedido
                      </button>
                    }
                  </div>
                }
              </div>
            </article>
          }
        </div>
      }

      <!-- ============ Modal de pago ============ -->
      <app-modal
        [abierto]="pedidoPago() !== null"
        [titulo]="intencion() ? 'Pagar pedido #' + pedidoPago()!.id : 'Elegir forma de pago'"
        [subtitulo]="pedidoPago() ? 'Total a pagar: ' + (pedidoPago()!.total | soles) : ''"
        ancho="md"
        (cerrar)="cerrarPago()"
      >
        @if (pedidoPago(); as pedido) {
          <!-- Paso 1: elegir modalidad -->
          @if (!intencion()) {
            <div class="space-y-4">
              <div class="grid gap-2.5">
                <button
                  type="button"
                  class="flex items-start gap-3 rounded-xl border px-4 py-3.5 text-left transition"
                  [class]="modalidad() === 'TRANSFERENCIA_QR'
                    ? 'border-brand-600 bg-brand-50/70 ring-1 ring-brand-600/20'
                    : 'border-ink-200 hover:border-ink-300 hover:bg-ink-50'"
                  (click)="modalidad.set('TRANSFERENCIA_QR')"
                >
                  <span class="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-brand-700 text-white">
                    <app-icon name="qr" [tamano]="17" />
                  </span>
                  <span class="min-w-0">
                    <span class="block text-[13px] font-semibold text-ink-900">Transferencia QR</span>
                    <span class="mt-0.5 block text-[11px] leading-relaxed text-ink-500">
                      El sistema genera un QR único con el monto exacto. Escanéalo, transfiere y
                      declara el número de operación.
                    </span>
                  </span>
                </button>

                <button
                  type="button"
                  class="flex items-start gap-3 rounded-xl border px-4 py-3.5 text-left transition"
                  [class]="modalidad() === 'PAGO_EN_TIENDA'
                    ? 'border-brand-600 bg-brand-50/70 ring-1 ring-brand-600/20'
                    : 'border-ink-200 hover:border-ink-300 hover:bg-ink-50'"
                  (click)="modalidad.set('PAGO_EN_TIENDA')"
                >
                  <span class="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-ink-700 text-white">
                    <app-icon name="wallet" [tamano]="17" />
                  </span>
                  <span class="min-w-0">
                    <span class="block text-[13px] font-semibold text-ink-900">Pagar en tienda</span>
                    <span class="mt-0.5 block text-[11px] leading-relaxed text-ink-500">
                      Pagas en caja. Tu pedido quedará como <strong>NO PAGADO</strong> hasta que el
                      cajero confirme el cobro.
                    </span>
                  </span>
                </button>
              </div>

              <div class="flex items-start gap-2 rounded-xl bg-ink-50 px-3.5 py-3">
                <app-icon name="shield-check" [tamano]="15" class="mt-0.5 shrink-0 text-brand-700" />
                <p class="text-[11px] leading-relaxed text-ink-500">
                  El monto lo calcula el servidor desde tu pedido. No se aceptan pagos parciales
                  ni montos distintos: si transfieres otro importe, el pago se rechaza y deberás
                  pagar el monto exacto.
                </p>
              </div>

              <div class="flex flex-col-reverse gap-2 pt-1 sm:flex-row sm:justify-end">
                <button type="button" class="btn-secondary" (click)="cerrarPago()">Cancelar</button>
                <button
                  type="button"
                  class="btn-primary"
                  [disabled]="procesandoPago()"
                  (click)="crearIntencion()"
                >
                  @if (procesandoPago()) {
                    <span class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"></span>
                    Generando...
                  } @else if (modalidad() === 'PAGO_EN_TIENDA') {
                    Confirmar pago en tienda
                  } @else {
                    Generar QR
                  }
                </button>
              </div>
            </div>
          }

          <!-- Paso 2a: PAGO_EN_TIENDA -->
          @else if (intencion()!.modalidadPago === 'PAGO_EN_TIENDA') {
            <div class="space-y-4">
              <div class="rounded-xl border border-warn-200 bg-warn-50/70 p-4">
                <div class="flex items-start gap-2.5">
                  <app-icon name="wallet" [tamano]="18" class="mt-0.5 shrink-0 text-warn-700" />
                  <div>
                    <p class="text-[13px] font-semibold text-warn-900">Pedido NO PAGADO</p>
                    <p class="mt-1 text-[11px] leading-relaxed text-warn-800">
                      {{ intencion()!.instrucciones }}
                    </p>
                  </div>
                </div>
              </div>

              <dl class="rounded-xl bg-ink-50 px-4 py-3 text-[12px]">
                <div class="flex justify-between py-1">
                  <dt class="text-ink-500">Monto a pagar en caja</dt>
                  <dd class="font-display text-[18px] font-semibold tabular-nums text-ink-900">
                    {{ intencion()!.montoEsperado | soles }}
                  </dd>
                </div>
                <div class="flex justify-between py-1">
                  <dt class="text-ink-500">Pedido</dt>
                  <dd class="font-semibold text-ink-800">#{{ intencion()!.pedido.id }}</dd>
                </div>
              </dl>

              <div class="flex justify-end">
                <button type="button" class="btn-secondary" (click)="cerrarPago()">Entendido</button>
              </div>
            </div>
          }

          <!-- Paso 2b: TRANSFERENCIA_QR -->
          @else {
            <div class="space-y-4">
              <div class="rounded-2xl border border-ink-200 bg-white p-4">
                <div class="flex flex-col items-center gap-3 sm:flex-row sm:items-start">
                  @if (qrImagen()) {
                    <img
                      [src]="qrImagen()!"
                      alt="Código QR para transferir"
                      class="h-[190px] w-[190px] shrink-0 rounded-xl border border-ink-100 bg-white p-2"
                    />
                  } @else {
                    <div class="flex h-[190px] w-[190px] shrink-0 items-center justify-center rounded-xl bg-ink-50">
                      <span class="h-6 w-6 animate-spin rounded-full border-2 border-ink-200 border-t-ink-600"></span>
                    </div>
                  }

                  <div class="min-w-0 flex-1 text-center sm:text-left">
                    <p class="text-[10px] font-bold uppercase tracking-wider text-ink-400">
                      Monto exacto a transferir
                    </p>
                    <p class="mt-1 font-display text-[30px] font-semibold leading-none tabular-nums text-ink-900">
                      {{ intencion()!.montoEsperado | soles }}
                    </p>
                    <p class="mt-2 text-[11px] text-ink-500">
                      Referencia: <strong class="font-mono text-ink-800">{{ intencion()!.qr?.referencia }}</strong>
                    </p>
                    <p class="mt-1 flex items-center justify-center gap-1.5 text-[11px] sm:justify-start"
                       [class]="qrVencido() ? 'text-danger-700' : 'text-ink-500'">
                      <app-icon name="clock" [tamano]="12" />
                      @if (qrVencido()) {
                        El QR expiró
                      } @else {
                        Expira en <strong class="tabular-nums">{{ segundosQr() | cuentaRegresiva }}</strong>
                      }
                    </p>
                  </div>
                </div>
              </div>

              @if (qrVencido()) {
                <div class="rounded-xl border border-danger-200 bg-danger-50/70 px-3.5 py-3">
                  <p class="text-[11px] text-danger-800">
                    Por seguridad, el QR tiene vigencia limitada. Genera uno nuevo para continuar.
                  </p>
                  <button type="button" class="btn-secondary btn-sm mt-2" (click)="regenerarQr()">
                    <app-icon name="refresh" [tamano]="13" />
                    Regenerar QR
                  </button>
                </div>
              } @else {
                <div class="rounded-xl border border-ink-200 p-4">
                  <p class="text-[12px] font-semibold text-ink-900">Ya realicé el pago</p>
                  <p class="mt-0.5 text-[11px] text-ink-500">
                    Declara el número de operación y el monto que transferiste. El servidor
                    verificará que coincida exactamente.
                  </p>

                  <div class="mt-3 grid gap-3 sm:grid-cols-2">
                    <div>
                      <label for="codigoOperacion" class="label">N° de operación</label>
                      <input
                        id="codigoOperacion"
                        type="text"
                        class="field"
                        maxlength="100"
                        placeholder="Ej. 123456789"
                        [ngModel]="codigoOperacion()"
                        (ngModelChange)="codigoOperacion.set($event)"
                      />
                    </div>
                    <div>
                      <label for="montoDeclarado" class="label">Monto transferido (S/)</label>
                      <input
                        id="montoDeclarado"
                        type="number"
                        step="0.01"
                        min="0.01"
                        class="field tabular-nums"
                        [ngModel]="montoDeclarado()"
                        (ngModelChange)="montoDeclarado.set($event === '' ? null : +$event)"
                      />
                    </div>
                  </div>

                  @if (errorPago()) {
                    <div class="mt-3 rounded-lg border border-danger-200 bg-danger-50 px-3 py-2.5">
                      <p class="text-[11px] font-semibold text-danger-800">{{ errorPago() }}</p>
                      @if (errorDetalle()?.accionSugerida) {
                        <p class="mt-0.5 text-[11px] text-danger-700">{{ errorDetalle()?.accionSugerida }}</p>
                      }
                    </div>
                  }

                  <button
                    type="button"
                    class="btn-primary mt-3 w-full"
                    [disabled]="declarando() || !codigoOperacion().trim() || !montoDeclarado()"
                    (click)="declararPago()"
                  >
                    @if (declarando()) {
                      <span class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"></span>
                      Enviando comprobante...
                    } @else {
                      <app-icon name="check" [tamano]="15" />
                      Declarar pago
                    }
                  </button>
                </div>
              }
            </div>
          }
        }
      </app-modal>

      <!-- Modal de calificación -->
      <app-modal
        [abierto]="pedidoCalificar() !== null"
        titulo="Calificar pedido"
        [subtitulo]="pedidoCalificar() ? 'Pedido #' + pedidoCalificar()!.id : ''"
        ancho="sm"
        (cerrar)="pedidoCalificar.set(null)"
      >
        <div class="space-y-5">
          <div>
            <p class="label">Tu valoración</p>
            <div class="flex justify-center gap-1.5 rounded-xl bg-ink-50 py-5">
              @for (estrella of [1, 2, 3, 4, 5]; track estrella) {
                <button
                  type="button"
                  class="transition duration-200 hover:scale-110"
                  (click)="puntuacion.set(estrella)"
                  [attr.aria-label]="estrella + ' estrellas'"
                >
                  <app-icon
                    [name]="estrella <= puntuacion() ? 'star-filled' : 'star'"
                    [tamano]="30"
                    [class]="estrella <= puntuacion() ? 'text-gold-400' : 'text-ink-300'"
                  />
                </button>
              }
            </div>
            <p class="mt-2 text-center text-[11px] font-medium text-ink-500">
              {{ textoPuntuacion() }}
            </p>
          </div>

          <div>
            <label for="comentario" class="label">
              Comentario <span class="font-normal text-ink-400">(opcional)</span>
            </label>
            <textarea
              id="comentario"
              class="field resize-none"
              rows="3"
              maxlength="500"
              [value]="comentario()"
              (input)="comentario.set($any($event.target).value)"
              placeholder="Cuéntanos sobre tu experiencia con el pedido..."
            ></textarea>
            <p class="hint text-right">{{ comentario().length }}/500</p>
          </div>

          <div class="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
            <button type="button" class="btn-secondary" (click)="pedidoCalificar.set(null)">
              Cancelar
            </button>
            <button
              type="button"
              class="btn-primary"
              [disabled]="puntuacion() === 0 || enviandoCalificacion()"
              (click)="enviarCalificacion()"
            >
              @if (enviandoCalificacion()) {
                <span class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"></span>
                Enviando...
              } @else {
                Enviar valoración
              }
            </button>
          </div>
        </div>
      </app-modal>
    </div>
  `,
})
export class PedidosPage implements OnInit, OnDestroy {
  readonly auth = inject(AuthService);
  private readonly pedidoService = inject(PedidoService);
  private readonly calificacionService = inject(CalificacionService);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);

  readonly pedidos = signal<(Pedido & { calificado?: boolean })[]>([]);
  readonly cargando = signal(true);

  // Estado del modal de pago
  readonly pedidoPago = signal<Pedido | null>(null);
  readonly modalidad = signal<ModalidadPago>('TRANSFERENCIA_QR');
  readonly intencion = signal<PagoIntencionResponse | null>(null);
  readonly qrImagen = signal<string | null>(null);
  readonly procesandoPago = signal(false);
  readonly declarando = signal(false);
  readonly codigoOperacion = signal('');
  readonly montoDeclarado = signal<number | null>(null);
  readonly errorPago = signal('');
  readonly errorDetalle = signal<ApiError | null>(null);
  readonly segundosQr = signal(0);
  readonly qrVencido = computed(() => this.segundosQr() <= 0);

  private intervaloQr?: ReturnType<typeof setInterval>;
  private pollingPago?: ReturnType<typeof setInterval>;
  private objectUrlActual?: string;

  // Calificación
  readonly pedidoCalificar = signal<Pedido | null>(null);
  readonly puntuacion = signal(0);
  readonly comentario = signal('');
  readonly enviandoCalificacion = signal(false);

  ngOnInit(): void {
    this.cargar();
  }

  ngOnDestroy(): void {
    this.detenerTemporizadores();
    this.liberarObjectUrl();
  }

  claseEstado(estado: string): string {
    const mapa: Record<string, string> = {
      PENDIENTE: 'badge-warn',
      PAGADO: 'badge-brand',
      EN_PROCESO: 'badge-brand',
      ENVIADO: 'badge-brand',
      ENTREGADO: 'badge-neutral',
      CANCELADO: 'badge-danger',
    };
    return mapa[estado] ?? 'badge-neutral';
  }

  /** Estados del pago: verde solo cuando el backend confirmó COMPLETADO. */
  clasePago(estado: string | null | undefined): string {
    const mapa: Record<string, string> = {
      PENDIENTE: 'badge-warn',
      EN_VERIFICACION: 'badge-info',
      COMPLETADO: 'badge-brand',
      RECHAZADO: 'badge-danger',
      EXPIRADO: 'badge-neutral',
      REEMBOLSADO: 'badge-neutral',
    };
    return estado ? (mapa[estado] ?? 'badge-neutral') : 'badge-neutral';
  }

  puedePagar(pedido: Pedido): boolean {
    const estado = pedido.pago?.estadoPago;
    return (
      !estado ||
      estado === 'PENDIENTE' ||
      estado === 'RECHAZADO' ||
      estado === 'EXPIRADO'
    );
  }

  siguienteEstado(estado: string): string {
    const mapa: Record<string, string> = {
      PAGADO: 'EN_PROCESO',
      EN_PROCESO: 'ENVIADO',
      ENVIADO: 'ENTREGADO',
    };
    return mapa[estado] ?? '';
  }

  siguienteEstadoTexto(estado: string): string {
    const mapa: Record<string, string> = {
      PAGADO: 'en proceso',
      EN_PROCESO: 'enviado',
      ENVIADO: 'entregado',
    };
    return mapa[estado] ?? '';
  }

  textoPuntuacion(): string {
    const textos = [
      'Selecciona una puntuación',
      'Muy deficiente',
      'Deficiente',
      'Aceptable',
      'Muy bueno',
      'Excelente',
    ];
    return textos[this.puntuacion()] ?? '';
  }

  abrirPago(pedido: Pedido): void {
    this.pedidoPago.set(pedido);
    this.intencion.set(null);
    this.qrImagen.set(null);
    this.errorPago.set('');
    this.errorDetalle.set(null);
    this.codigoOperacion.set('');
    this.montoDeclarado.set(null);

    // Si ya existe un pago PENDIENTE con QR vigente, se retoma.
    const pago = pedido.pago;
    if (pago && pago.estadoPago === 'PENDIENTE' && pago.referenciaQr) {
      this.modalidad.set((pago.metodoPago as ModalidadPago) ?? 'TRANSFERENCIA_QR');
      this.cargarQrExistente(pedido.id, pago);
      return;
    }

    this.modalidad.set('TRANSFERENCIA_QR');
  }

  private cargarQrExistente(pedidoId: number, pago: Pago): void {
    this.pedidoService.qrBlob(pedidoId).subscribe({
      next: (blob) => {
        this.mostrarQr(blob);
        this.intencion.set({
          pagoId: pago.id,
          modalidadPago: (pago.metodoPago as ModalidadPago) ?? 'TRANSFERENCIA_QR',
          estadoPago: pago.estadoPago,
          montoEsperado: pago.montoEsperado ?? pago.monto,
          moneda: pago.moneda ?? 'PEN',
          qr: {
            imagenBase64: '',
            payload: '',
            referencia: pago.referenciaQr ?? '',
            expiraEn: pago.qrExpiraEn ?? '',
          },
          pedido: {
            id: pedidoId,
            estadoPedido: 'PENDIENTE',
            subtotal: null,
            igv: null,
            total: pago.montoEsperado ?? pago.monto,
          },
        });
        this.iniciarCuentaRegresiva(pago.qrExpiraEn ?? null);
        this.iniciarPolling(pedidoId);
      },
      error: () => {
        // Si el QR venció, se ofrece regenerarlo.
        this.intencion.set(null);
        this.modalidad.set('TRANSFERENCIA_QR');
      },
    });
  }

  crearIntencion(): void {
    const pedido = this.pedidoPago();
    if (!pedido || this.procesandoPago()) {
      return;
    }

    this.procesandoPago.set(true);
    this.errorPago.set('');
    this.errorDetalle.set(null);

    this.pedidoService
      .crearIntencion(pedido.id, {
        modalidadPago: this.modalidad(),
        proveedor: this.modalidad() === 'TRANSFERENCIA_QR' ? 'BANCO' : 'CAJA',
      })
      .subscribe({
        next: (respuesta) => {
          this.procesandoPago.set(false);
          this.intencion.set(respuesta);

          if (respuesta.modalidadPago === 'TRANSFERENCIA_QR' && respuesta.qr) {
            this.qrImagen.set(`data:image/png;base64,${respuesta.qr.imagenBase64}`);
            this.iniciarCuentaRegresiva(respuesta.qr.expiraEn);
            this.iniciarPolling(pedido.id);
          }

          this.cargar();
        },
        error: (err: { error?: ApiError }) => {
          this.procesandoPago.set(false);
          this.errorPago.set(err?.error?.message ?? 'No se pudo iniciar el pago.');
          this.errorDetalle.set(err?.error ?? null);
        },
      });
  }

  regenerarQr(): void {
    const pedido = this.pedidoPago();
    if (!pedido) {
      return;
    }
    this.intencion.set(null);
    this.qrImagen.set(null);
    this.crearIntencion();
  }

  declararPago(): void {
    const pedido = this.pedidoPago();
    const intencion = this.intencion();
    const codigo = this.codigoOperacion().trim();
    const monto = this.montoDeclarado();

    if (!pedido || !intencion || this.declarando() || !codigo || !monto) {
      return;
    }

    this.declarando.set(true);
    this.errorPago.set('');
    this.errorDetalle.set(null);

    this.pedidoService
      .confirmarDeclaracion(pedido.id, {
        codigoOperacion: codigo,
        montoDeclarado: monto,
        referenciaQr: intencion.qr?.referencia ?? '',
      })
      .subscribe({
        next: (pago) => {
          this.declarando.set(false);
          this.detenerTemporizadores();

          if (pago.estadoPago === 'COMPLETADO') {
            this.notify.exito('Pago verificado. Tu pedido está pagado.');
            this.cerrarPago();
          } else {
            this.notify.info('Comprobante recibido. Estamos verificando tu pago.');
            this.intencion.set(null);
            this.pedidoPago.set(null);
          }
          this.cargar();
        },
        error: (err: { error?: ApiError }) => {
          this.declarando.set(false);
          const detalle = err?.error ?? null;
          this.errorDetalle.set(detalle);

          if (detalle?.motivo === 'MONTO_NO_COINCIDE') {
            this.errorPago.set(
              `El monto no coincide. Debes transferir exactamente ${
                detalle.montoEsperado ?? intencion.montoEsperado
              } ${detalle.moneda ?? 'PEN'}.`,
            );
          } else if (detalle?.motivo === 'QR_EXPIRADO') {
            this.errorPago.set('El QR expiró. Regenera uno nuevo para continuar.');
          } else if (detalle?.motivo === 'CODIGO_DUPLICADO') {
            this.errorPago.set('Ese número de operación ya fue registrado.');
          } else {
            this.errorPago.set(detalle?.message ?? 'No se pudo declarar el pago.');
          }

          this.cargar();
        },
      });
  }

  cerrarPago(): void {
    this.detenerTemporizadores();
    this.liberarObjectUrl();
    this.pedidoPago.set(null);
    this.intencion.set(null);
    this.qrImagen.set(null);
    this.errorPago.set('');
    this.errorDetalle.set(null);
  }

  async cancelar(pedido: Pedido): Promise<void> {
    const confirmado = await this.confirm.confirmar({
      titulo: `Cancelar pedido #${pedido.id}`,
      mensaje:
        'El pedido pasará a estado cancelado y el stock será devuelto por el servidor. Si ya pagaste, se registrará el reembolso.',
      etiquetaConfirmar: 'Cancelar pedido',
      etiquetaCancelar: 'Volver',
      peligro: true,
    });
    if (!confirmado) return;

    this.pedidoService.cambiarEstado(pedido.id, 'CANCELADO').subscribe({
      next: () => {
        this.notify.info(`Pedido #${pedido.id} cancelado.`);
        this.cargar();
      },
    });
  }

  avanzar(pedido: Pedido): void {
    const siguiente = this.siguienteEstado(pedido.estadoPedido);
    if (!siguiente) {
      return;
    }
    this.pedidoService.cambiarEstado(pedido.id, siguiente as never).subscribe({
      next: () => {
        this.notify.exito(
          `Pedido #${pedido.id} ahora está ${this.siguienteEstadoTexto(pedido.estadoPedido)}.`,
        );
        this.cargar();
      },
    });
  }

  abrirCalificacion(pedido: Pedido): void {
    this.puntuacion.set(0);
    this.comentario.set('');
    this.pedidoCalificar.set(pedido);
  }

  enviarCalificacion(): void {
    const pedido = this.pedidoCalificar();
    if (!pedido || this.puntuacion() === 0 || this.enviandoCalificacion()) {
      return;
    }

    this.enviandoCalificacion.set(true);
    this.calificacionService
      .registrar(pedido.id, this.puntuacion(), this.comentario().trim() || undefined)
      .subscribe({
        next: () => {
          this.enviandoCalificacion.set(false);
          this.pedidoCalificar.set(null);
          this.notify.exito('¡Gracias por tu calificación!');
          this.cargar();
        },
        error: () => this.enviandoCalificacion.set(false),
      });
  }

  // ------------------------------------------------------------------
  // Temporizadores
  // ------------------------------------------------------------------

  private iniciarCuentaRegresiva(expiraEn: string | null): void {
    if (this.intervaloQr) {
      clearInterval(this.intervaloQr);
    }
    if (!expiraEn) {
      this.segundosQr.set(0);
      return;
    }

    const calcular = () => {
      const restantes = Math.floor((new Date(expiraEn).getTime() - Date.now()) / 1000);
      this.segundosQr.set(Math.max(0, restantes));
      if (restantes <= 0 && this.intervaloQr) {
        clearInterval(this.intervaloQr);
        this.intervaloQr = undefined;
      }
    };

    calcular();
    this.intervaloQr = setInterval(calcular, 1000);
  }

  /** Polling cada 5 s del estado real del pago (BR-P14). */
  private iniciarPolling(pedidoId: number): void {
    if (this.pollingPago) {
      clearInterval(this.pollingPago);
    }

    this.pollingPago = setInterval(() => {
      this.pedidoService.estadoPago(pedidoId).subscribe({
        next: (pago) => {
          if (pago.estadoPago === 'COMPLETADO') {
            this.detenerTemporizadores();
            this.notify.exito('Pago verificado. Tu pedido está pagado.');
            this.cerrarPago();
            this.cargar();
          } else if (pago.estadoPago === 'RECHAZADO' || pago.estadoPago === 'EXPIRADO') {
            this.detenerTemporizadores();
            if (pago.estadoPago === 'RECHAZADO') {
              this.errorPago.set(
                `El pago fue rechazado: ${pago.motivoRechazo ?? 'monto no coincide'}.`,
              );
            }
            this.cargar();
          }
        },
        error: () => {
          // Un fallo transitorio de polling no debe romper la UI.
        },
      });
    }, 5000);
  }

  private detenerTemporizadores(): void {
    if (this.intervaloQr) {
      clearInterval(this.intervaloQr);
      this.intervaloQr = undefined;
    }
    if (this.pollingPago) {
      clearInterval(this.pollingPago);
      this.pollingPago = undefined;
    }
  }

  private mostrarQr(blob: Blob): void {
    this.liberarObjectUrl();
    const url = URL.createObjectURL(blob);
    this.objectUrlActual = url;
    this.qrImagen.set(url);
  }

  private liberarObjectUrl(): void {
    if (this.objectUrlActual) {
      URL.revokeObjectURL(this.objectUrlActual);
      this.objectUrlActual = undefined;
    }
  }

  private cargar(): void {
    this.cargando.set(true);
    this.pedidoService.listar().subscribe({
      next: (pedidos) => {
        this.pedidos.set(pedidos);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }
}
