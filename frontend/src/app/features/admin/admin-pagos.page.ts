import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { PedidoService } from '../../core/services/pedido.service';
import { NotificationService } from '../../core/services/notification.service';
import {
  AprobarPagoRequest,
  EstadoPago,
  MotivoRechazoPago,
  Pago,
  PagoCaja,
  RechazarPagoRequest,
} from '../../core/models/api.models';
import {
  EstadoPagoPipe,
  FechaPipe,
  ModalidadPagoPipe,
  MotivoRechazoPipe,
  SolesPipe,
} from '../../shared/pipes/formato.pipes';
import { EmptyStateComponent } from '../../shared/ui/empty-state.component';
import { IconComponent } from '../../shared/ui/icon.component';
import { ModalComponent } from '../../shared/ui/modal.component';

const ETIQUETA_COMPROBANTE: Record<string, string> = {
  BOLETA: 'Boleta',
  FACTURA: 'Factura',
};

/**
 * S4/F1: cola de caja para ADMIN y CAJERO.
 *
 * Lista los pagos PAGO_EN_TIENDA pendientes de cobro y confirma el cobro
 * cuando el cliente paga en la tienda. El backend valida el estado del
 * pedido, mueve el stock y registra el evento en pago_evento.
 */
@Component({
  selector: 'app-admin-caja',
  standalone: true,
  imports: [
    FormsModule,
    SolesPipe,
    FechaPipe,
    EstadoPagoPipe,
    ModalidadPagoPipe,
    EmptyStateComponent,
    IconComponent,
    ModalComponent,
  ],
  template: `
    <div class="space-y-5">
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-[11px] font-semibold uppercase tracking-[0.14em] text-brand-700">
            Caja
          </p>
          <h1 class="mt-1 font-display text-[26px] font-semibold tracking-tight text-ink-900">
            Cobros en tienda
          </h1>
          <p class="mt-1 text-[13px] text-ink-500">
            Pedidos con pago en tienda pendientes de cobro en caja.
          </p>
        </div>
        <div class="flex items-center gap-2">
          <span class="badge-warn">
            {{ pendientes().length }}
            {{ pendientes().length === 1 ? 'cobro pendiente' : 'cobros pendientes' }}
          </span>
          <button
            type="button"
            class="btn-secondary btn-sm"
            [disabled]="cargando()"
            (click)="cargar()"
          >
            <app-icon name="refresh" [tamano]="14" />
            Actualizar
          </button>
        </div>
      </div>

      @if (cargando()) {
        <div class="space-y-3">
          @for (n of [1, 2, 3]; track n) {
            <div class="card p-5">
              <div class="skeleton h-4 w-1/3"></div>
              <div class="skeleton mt-3 h-3 w-2/3"></div>
              <div class="skeleton mt-2 h-3 w-1/2"></div>
            </div>
          }
        </div>
      } @else if (pendientes().length === 0) {
        <app-empty-state
          titulo="No hay cobros pendientes"
          mensaje="Cuando un cliente elija pago en tienda, su pedido aparecerá aquí para confirmar el cobro."
          icono="wallet"
        />
      } @else {
        <div class="space-y-3">
          @for (item of pendientes(); track item.pagoId) {
            <article class="card overflow-hidden">
              <header
                class="flex flex-wrap items-center justify-between gap-3 border-b border-ink-100 bg-ink-50/50 px-5 py-3"
              >
                <div class="flex items-center gap-3">
                  <span
                    class="flex h-9 w-9 items-center justify-center rounded-lg bg-white text-[10px] font-bold text-ink-600 ring-1 ring-inset ring-ink-200"
                  >
                    #{{ item.pedidoId }}
                  </span>
                  <div>
                    <p class="text-[12px] font-bold text-ink-900">
                      {{ item.clienteNombre ?? 'Cliente' }}
                    </p>
                    <p class="text-[10px] text-ink-400">{{ item.clienteEmail ?? '—' }}</p>
                  </div>
                </div>
                <div class="flex items-center gap-3">
                  <span class="badge-warn">{{ item.estadoPago | estadoPago }}</span>
                  <span class="font-display text-[16px] font-semibold tabular-nums text-ink-900">
                    {{ (item.montoEsperado ?? item.total) | soles }}
                  </span>
                </div>
              </header>

              <div class="grid gap-2 p-4 text-[12px] text-ink-600 sm:grid-cols-2 sm:p-5">
                <p class="flex items-center justify-between gap-2">
                  <span class="text-ink-400">Modalidad</span>
                  <span class="font-semibold text-ink-800">{{ item.metodoPago | modalidadPago }}</span>
                </p>
                <p class="flex items-center justify-between gap-2">
                  <span class="text-ink-400">Total del pedido</span>
                  <span class="font-semibold tabular-nums text-ink-800">{{ item.total | soles }}</span>
                </p>
                <p class="flex items-center justify-between gap-2">
                  <span class="text-ink-400">Entrega</span>
                  <span class="text-right font-semibold text-ink-800">
                    {{ etiquetaEntrega(item.modoEntrega) }}
                    @if (item.direccionEntrega) {
                      · {{ item.direccionEntrega }}
                    }
                  </span>
                </p>
                <p class="flex items-center justify-between gap-2">
                  <span class="text-ink-400">Comprobante</span>
                  <span class="text-right font-semibold text-ink-800">
                    {{ etiquetaComprobante(item.tipoComprobante) }}
                    @if (item.documentoReceptor) {
                      · {{ item.documentoReceptor }}
                    }
                    @if (item.razonSocial) {
                      · {{ item.razonSocial }}
                    }
                  </span>
                </p>
                <p class="flex items-center justify-between gap-2">
                  <span class="text-ink-400">Registrado</span>
                  <span class="text-ink-600">{{ item.fechaPago | fecha }}</span>
                </p>
                <p class="flex items-center justify-between gap-2">
                  <span class="text-ink-400">Pago antes de</span>
                  <span class="text-ink-600">{{ item.expiraEn | fecha }}</span>
                </p>
              </div>

              <div class="flex justify-end border-t border-ink-100 px-5 py-3">
                <button type="button" class="btn-primary btn-sm" (click)="abrirConfirmar(item)">
                  <app-icon name="banknote" [tamano]="14" />
                  Confirmar cobro
                </button>
              </div>
            </article>
          }
        </div>
      }
    </div>

    <app-modal
      [abierto]="modalAbierto()"
      titulo="Confirmar cobro en tienda"
      [subtitulo]="
        seleccionado()
          ? 'Pedido #' + seleccionado()!.pedidoId + ' · ' + (seleccionado()!.clienteNombre ?? 'Cliente')
          : ''
      "
      ancho="sm"
      (cerrar)="cerrarModal()"
    >
      @if (seleccionado(); as item) {
        <div class="space-y-4">
          <dl class="space-y-1 rounded-xl bg-ink-50 px-4 py-3 text-[12px]">
            <div class="flex justify-between py-1">
              <dt class="text-ink-500">Monto a cobrar</dt>
              <dd class="font-display text-[18px] font-semibold tabular-nums text-ink-900">
                {{ (item.montoEsperado ?? item.total) | soles }}
              </dd>
            </div>
            <div class="flex justify-between py-1">
              <dt class="text-ink-500">Total del pedido</dt>
              <dd class="font-semibold tabular-nums text-ink-800">{{ item.total | soles }}</dd>
            </div>
          </dl>

          <div>
            <label for="caja-observacion" class="label">Observación (opcional)</label>
            <textarea
              id="caja-observacion"
              class="field min-h-[84px]"
              maxlength="300"
              placeholder="Ej. Cobro en efectivo, ticket 001-123"
              [ngModel]="observacion()"
              (ngModelChange)="observacion.set($event)"
            ></textarea>
          </div>

          <div class="modal-actions">
            <button type="button" class="btn-secondary" (click)="cerrarModal()">Cancelar</button>
            <button
              type="button"
              class="btn-primary"
              [disabled]="guardando()"
              (click)="confirmar()"
            >
              @if (guardando()) {
                <span
                  class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"
                ></span>
                Confirmando...
              } @else {
                <app-icon name="check" [tamano]="15" />
                Confirmar cobro
              }
            </button>
          </div>
        </div>
      }
    </app-modal>
  `,
})
export class AdminCajaPage implements OnInit {
  private readonly pedidoService = inject(PedidoService);
  private readonly notify = inject(NotificationService);

  readonly pendientes = signal<PagoCaja[]>([]);
  readonly cargando = signal(true);
  readonly modalAbierto = signal(false);
  readonly seleccionado = signal<PagoCaja | null>(null);
  readonly observacion = signal('');
  readonly guardando = signal(false);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.pedidoService.cajaPendientes().subscribe({
      next: (data) => {
        this.pendientes.set(data);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }

  abrirConfirmar(item: PagoCaja): void {
    this.seleccionado.set(item);
    this.observacion.set('');
    this.modalAbierto.set(true);
  }

  cerrarModal(): void {
    if (this.guardando()) return;
    this.modalAbierto.set(false);
    this.seleccionado.set(null);
  }

  confirmar(): void {
    const item = this.seleccionado();
    if (!item) return;

    this.guardando.set(true);
    const observacion = this.observacion().trim() || undefined;
    this.pedidoService.confirmarCobroTienda(item.pedidoId, observacion).subscribe({
      next: () => {
        this.guardando.set(false);
        this.modalAbierto.set(false);
        this.seleccionado.set(null);
        this.notify.exito(`Cobro del pedido #${item.pedidoId} confirmado.`);
        this.cargar();
      },
      error: () => this.guardando.set(false),
    });
  }

  etiquetaEntrega(modo: string | null | undefined): string {
    if (modo === 'ENVIO') return 'Envío';
    if (modo === 'RECOJO') return 'Recojo en tienda';
    return '—';
  }

  etiquetaComprobante(tipo: string | null | undefined): string {
    return tipo ? (ETIQUETA_COMPROBANTE[tipo] ?? tipo) : '—';
  }
}

const MOTIVOS_RECHAZO: Array<{ valor: MotivoRechazoPago | 'OTRO'; etiqueta: string }> = [
  { valor: 'MONTO_NO_COINCIDE', etiqueta: 'El monto no coincide' },
  { valor: 'NO_VERIFICABLE', etiqueta: 'Pago no verificable' },
  { valor: 'CODIGO_DUPLICADO', etiqueta: 'Código de operación duplicado' },
  { valor: 'REFERENCIA_INVALIDA', etiqueta: 'Referencia de QR inválida' },
  { valor: 'QR_EXPIRADO', etiqueta: 'El QR expiró' },
  { valor: 'PEDIDO_CANCELADO', etiqueta: 'Pedido cancelado' },
  { valor: 'OTRO', etiqueta: 'Otro motivo (detallar en observación)' },
];

/**
 * N7/S4: conciliación de pagos para ADMIN.
 *
 * Revisa las transferencias declaradas por los clientes (estado
 * EN_VERIFICACION) y permite aprobarlas contra el abono real o rechazarlas
 * con un motivo normalizado. Toda acción queda registrada en pago_evento.
 */
@Component({
  selector: 'app-admin-pagos',
  standalone: true,
  imports: [
    FormsModule,
    SolesPipe,
    FechaPipe,
    EstadoPagoPipe,
    ModalidadPagoPipe,
    MotivoRechazoPipe,
    EmptyStateComponent,
    IconComponent,
    ModalComponent,
  ],
  template: `
    <div class="space-y-5">
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-[11px] font-semibold uppercase tracking-[0.14em] text-brand-700">
            Finanzas
          </p>
          <h1 class="mt-1 font-display text-[26px] font-semibold tracking-tight text-ink-900">
            Conciliación de pagos
          </h1>
          <p class="mt-1 text-[13px] text-ink-500">
            Verifica transferencias por QR y aprueba o rechaza cada pago declarado.
          </p>
        </div>
        <div class="flex items-center gap-2">
          <select
            class="field !w-auto !min-h-0 !py-2 text-[12px]"
            [ngModel]="filtro()"
            (ngModelChange)="cambiarFiltro($event)"
            aria-label="Filtrar pagos por estado"
          >
            @for (opcion of filtros; track opcion.valor) {
              <option [value]="opcion.valor">{{ opcion.etiqueta }}</option>
            }
          </select>
          <button
            type="button"
            class="btn-secondary btn-sm"
            [disabled]="cargando()"
            (click)="cargar()"
          >
            <app-icon name="refresh" [tamano]="14" />
            Actualizar
          </button>
        </div>
      </div>

      @if (cargando()) {
        <div class="space-y-3">
          @for (n of [1, 2, 3]; track n) {
            <div class="card p-5">
              <div class="skeleton h-4 w-1/3"></div>
              <div class="skeleton mt-3 h-3 w-2/3"></div>
              <div class="skeleton mt-2 h-3 w-1/2"></div>
            </div>
          }
        </div>
      } @else if (pagos().length === 0) {
        <app-empty-state
          titulo="Sin pagos en este estado"
          mensaje="Prueba con otro filtro o espera nuevas declaraciones de pago de los clientes."
          icono="shield-check"
        />
      } @else {
        <div class="space-y-3">
          @for (pago of pagos(); track pago.id) {
            <article class="card overflow-hidden">
              <header
                class="flex flex-wrap items-center justify-between gap-3 border-b border-ink-100 bg-ink-50/50 px-5 py-3"
              >
                <div class="flex items-center gap-3">
                  <span
                    class="flex h-9 w-9 items-center justify-center rounded-lg bg-white text-[10px] font-bold text-ink-600 ring-1 ring-inset ring-ink-200"
                  >
                    P{{ pago.id }}
                  </span>
                  <div>
                    <p class="text-[12px] font-bold text-ink-900">
                      Pedido #{{ pago.pedidoId }} · {{ pago.metodoPago | modalidadPago }}
                    </p>
                    <p class="flex items-center gap-1 text-[10px] text-ink-400">
                      <app-icon name="clock" [tamano]="10" />
                      {{ pago.fechaPago | fecha }}
                    </p>
                  </div>
                </div>
                <div class="flex flex-wrap items-center gap-3">
                  <span [class]="claseEstado(pago.estadoPago)">
                    {{ pago.estadoPago | estadoPago }}
                  </span>
                  <div class="text-right">
                    <p class="font-display text-[16px] font-semibold tabular-nums text-ink-900">
                      {{ (pago.montoRecibido ?? pago.monto) | soles }}
                    </p>
                    @if (pago.montoEsperado != null) {
                      <p class="text-[10px] text-ink-400">
                        Esperado: {{ pago.montoEsperado | soles }}
                      </p>
                    }
                  </div>
                </div>
              </header>

              <div class="grid gap-2 p-4 text-[12px] text-ink-600 sm:grid-cols-2 lg:grid-cols-3 sm:p-5">
                <p class="flex items-center justify-between gap-2">
                  <span class="text-ink-400">Código de operación</span>
                  <span class="font-mono text-[11px] font-semibold text-ink-800">
                    {{ pago.codigoOperacion ?? '—' }}
                  </span>
                </p>
                <p class="flex items-center justify-between gap-2">
                  <span class="text-ink-400">Referencia QR</span>
                  <span class="truncate font-mono text-[11px] text-ink-700">
                    {{ pago.referenciaQr ?? '—' }}
                  </span>
                </p>
                <p class="flex items-center justify-between gap-2">
                  <span class="text-ink-400">Proveedor</span>
                  <span class="font-semibold text-ink-800">{{ pago.proveedor ?? '—' }}</span>
                </p>
                @if (pago.motivoRechazo) {
                  <p class="flex items-center justify-between gap-2">
                    <span class="text-ink-400">Motivo de rechazo</span>
                    <span class="text-right font-semibold text-danger-700">
                      {{ pago.motivoRechazo | motivoRechazo }}
                    </span>
                  </p>
                }
                @if (pago.observacion) {
                  <p class="flex items-center justify-between gap-2 lg:col-span-2">
                    <span class="text-ink-400">Observación</span>
                    <span class="text-right text-ink-700">{{ pago.observacion }}</span>
                  </p>
                }
              </div>

              <div class="flex flex-wrap justify-end gap-2 border-t border-ink-100 px-5 py-3">
                <button
                  type="button"
                  class="btn-ghost btn-sm"
                  (click)="abrirDetalle(pago)"
                >
                  <app-icon name="history" [tamano]="13" />
                  Ver historial
                </button>
                @if (pago.estadoPago === 'EN_VERIFICACION') {
                  <button
                    type="button"
                    class="btn-ghost btn-sm !text-danger-700 hover:!bg-danger-50"
                    (click)="abrirRechazar(pago)"
                  >
                    <app-icon name="x" [tamano]="13" />
                    Rechazar
                  </button>
                  <button
                    type="button"
                    class="btn-primary btn-sm"
                    (click)="abrirAprobar(pago)"
                  >
                    <app-icon name="check" [tamano]="13" />
                    Aprobar pago
                  </button>
                }
              </div>
            </article>
          }
        </div>
      }
    </div>

    <!-- Detalle e historial -->
    <app-modal
      [abierto]="detalleAbierto()"
      [titulo]="'Historial del pago #' + (detalle()?.id ?? '')"
      [subtitulo]="detalle() ? 'Pedido #' + detalle()!.pedidoId : ''"
      ancho="lg"
      (cerrar)="cerrarDetalle()"
    >
      @if (cargandoDetalle()) {
        <div class="space-y-3">
          <div class="skeleton h-4 w-1/2"></div>
          <div class="skeleton h-3 w-2/3"></div>
          <div class="skeleton h-3 w-1/2"></div>
        </div>
      } @else if (detalle(); as pago) {
        <div class="space-y-4">
          <dl class="grid gap-2 text-[12px] sm:grid-cols-2">
            <div class="flex justify-between rounded-lg bg-ink-50 px-3 py-2">
              <dt class="text-ink-500">Estado</dt>
              <dd class="font-semibold text-ink-900">{{ pago.estadoPago | estadoPago }}</dd>
            </div>
            <div class="flex justify-between rounded-lg bg-ink-50 px-3 py-2">
              <dt class="text-ink-500">Modalidad</dt>
              <dd class="font-semibold text-ink-900">{{ pago.metodoPago | modalidadPago }}</dd>
            </div>
            <div class="flex justify-between rounded-lg bg-ink-50 px-3 py-2">
              <dt class="text-ink-500">Monto esperado</dt>
              <dd class="font-semibold tabular-nums text-ink-900">{{ pago.montoEsperado | soles }}</dd>
            </div>
            <div class="flex justify-between rounded-lg bg-ink-50 px-3 py-2">
              <dt class="text-ink-500">Monto recibido</dt>
              <dd class="font-semibold tabular-nums text-ink-900">{{ pago.montoRecibido | soles }}</dd>
            </div>
            <div class="flex justify-between rounded-lg bg-ink-50 px-3 py-2">
              <dt class="text-ink-500">Código de operación</dt>
              <dd class="font-mono text-[11px] font-semibold text-ink-900">
                {{ pago.codigoOperacion ?? '—' }}
              </dd>
            </div>
            <div class="flex justify-between rounded-lg bg-ink-50 px-3 py-2">
              <dt class="text-ink-500">Verificado en</dt>
              <dd class="text-ink-900">{{ pago.verificadoEn | fecha }}</dd>
            </div>
          </dl>

          <div>
            <h3 class="mb-2 text-[12px] font-bold text-ink-900">Eventos del pago</h3>
            @if ((pago.eventos ?? []).length === 0) {
              <p class="text-[12px] text-ink-500">Sin eventos registrados.</p>
            } @else {
              <ol class="space-y-2">
                @for (evento of pago.eventos ?? []; track evento.id) {
                  <li class="rounded-xl border border-ink-200/70 px-4 py-3 text-[12px]">
                    <div class="flex flex-wrap items-center justify-between gap-2">
                      <span class="font-semibold text-ink-900">
                        {{ evento.estadoAnterior || '—' }} → {{ evento.estadoNuevo }}
                      </span>
                      <span class="text-[10px] text-ink-400">{{ evento.creadoEn | fecha }}</span>
                    </div>
                    <p class="mt-1 text-[11px] text-ink-500">
                      @if (evento.actorRol) {
                        Actor: {{ evento.actorRol }}
                      }
                      @if (evento.monto != null) {
                        · Monto: {{ evento.monto | soles }}
                      }
                      @if (evento.motivo) {
                        · Motivo: {{ evento.motivo | motivoRechazo }}
                      }
                    </p>
                  </li>
                }
              </ol>
            }
          </div>
        </div>
      }
    </app-modal>

    <!-- Aprobar -->
    <app-modal
      [abierto]="aprobarAbierto()"
      titulo="Aprobar pago"
      [subtitulo]="pagoSeleccionado() ? 'Pago #' + pagoSeleccionado()!.id + ' · Pedido #' + pagoSeleccionado()!.pedidoId : ''"
      ancho="sm"
      (cerrar)="cerrarAccion()"
    >
      @if (pagoSeleccionado(); as pago) {
        <div class="space-y-4">
          <div class="rounded-xl border border-brand-200 bg-brand-50/60 px-4 py-3 text-[12px] text-brand-900">
            <p>
              Esperado: <strong>{{ (pago.montoEsperado ?? pago.monto) | soles }}</strong>
            </p>
            <p class="mt-1 text-[11px] text-brand-800">
              Confirma solo si el abono real coincide con el monto esperado.
            </p>
          </div>

          <div>
            <label for="pago-codigo" class="label">Código de operación</label>
            <input
              id="pago-codigo"
              type="text"
              class="field"
              maxlength="60"
              placeholder="Nro. de operación del banco / Yape / Plin"
              [ngModel]="codigoOperacion()"
              (ngModelChange)="codigoOperacion.set($event)"
            />
          </div>

          <div>
            <label for="pago-monto" class="label">Monto recibido (S/) *</label>
            <input
              id="pago-monto"
              type="number"
              class="field"
              min="0.01"
              step="0.01"
              [ngModel]="montoRecibido()"
              (ngModelChange)="montoRecibido.set($event)"
            />
            @if (errorMonto()) {
              <p class="hint-error">
                <app-icon name="alert" [tamano]="12" />
                {{ errorMonto() }}
              </p>
            }
          </div>

          <div>
            <label for="pago-obs-aprobar" class="label">Observación (opcional)</label>
            <textarea
              id="pago-obs-aprobar"
              class="field min-h-[72px]"
              maxlength="300"
              [ngModel]="observacion()"
              (ngModelChange)="observacion.set($event)"
            ></textarea>
          </div>

          <div class="modal-actions">
            <button type="button" class="btn-secondary" (click)="cerrarAccion()">Cancelar</button>
            <button
              type="button"
              class="btn-primary"
              [disabled]="guardando()"
              (click)="aprobar()"
            >
              @if (guardando()) {
                <span
                  class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"
                ></span>
                Aprobando...
              } @else {
                <app-icon name="check" [tamano]="15" />
                Aprobar pago
              }
            </button>
          </div>
        </div>
      }
    </app-modal>

    <!-- Rechazar -->
    <app-modal
      [abierto]="rechazarAbierto()"
      titulo="Rechazar pago"
      [subtitulo]="pagoSeleccionado() ? 'Pago #' + pagoSeleccionado()!.id + ' · Pedido #' + pagoSeleccionado()!.pedidoId : ''"
      ancho="sm"
      (cerrar)="cerrarAccion()"
    >
      <div class="space-y-4">
        <div>
          <label for="pago-motivo" class="label">Motivo del rechazo *</label>
          <select
            id="pago-motivo"
            class="field"
            [ngModel]="motivo()"
            (ngModelChange)="motivo.set($event)"
          >
            @for (opcion of motivos; track opcion.valor) {
              <option [value]="opcion.valor">{{ opcion.etiqueta }}</option>
            }
          </select>
        </div>

        <div>
          <label for="pago-obs-rechazo" class="label">Observación (opcional)</label>
          <textarea
            id="pago-obs-rechazo"
            class="field min-h-[72px]"
            maxlength="300"
            placeholder="Detalle para el cliente y la auditoría"
            [ngModel]="observacion()"
            (ngModelChange)="observacion.set($event)"
          ></textarea>
        </div>

        <p class="rounded-lg bg-warn-50 px-3 py-2 text-[11px] text-warn-800">
          El cliente deberá declarar un nuevo pago si desea volver a intentarlo.
        </p>

        <div class="modal-actions">
          <button type="button" class="btn-secondary" (click)="cerrarAccion()">Cancelar</button>
          <button
            type="button"
            class="btn-primary !bg-danger-700 hover:!bg-danger-800"
            [disabled]="guardando()"
            (click)="rechazar()"
          >
            @if (guardando()) {
              <span
                class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"
              ></span>
              Rechazando...
            } @else {
              <app-icon name="x" [tamano]="15" />
              Rechazar pago
            }
          </button>
        </div>
      </div>
    </app-modal>
  `,
})
export class AdminPagosPage implements OnInit {
  private readonly pedidoService = inject(PedidoService);
  private readonly notify = inject(NotificationService);

  readonly filtros: Array<{ valor: string; etiqueta: string }> = [
    { valor: 'EN_VERIFICACION', etiqueta: 'En verificación' },
    { valor: 'PENDIENTE', etiqueta: 'Pendientes' },
    { valor: 'COMPLETADO', etiqueta: 'Confirmados' },
    { valor: 'RECHAZADO', etiqueta: 'Rechazados' },
    { valor: 'EXPIRADO', etiqueta: 'Expirados' },
    { valor: 'REEMBOLSADO', etiqueta: 'Reembolsados' },
    { valor: 'TODOS', etiqueta: 'Todos' },
  ];

  readonly motivos = MOTIVOS_RECHAZO;

  readonly pagos = signal<Pago[]>([]);
  readonly cargando = signal(true);
  readonly filtro = signal('EN_VERIFICACION');

  readonly detalleAbierto = signal(false);
  readonly cargandoDetalle = signal(false);
  readonly detalle = signal<Pago | null>(null);

  readonly aprobarAbierto = signal(false);
  readonly rechazarAbierto = signal(false);
  readonly pagoSeleccionado = signal<Pago | null>(null);
  readonly codigoOperacion = signal('');
  readonly montoRecibido = signal<number | null>(null);
  readonly motivo = signal<MotivoRechazoPago | 'OTRO'>('MONTO_NO_COINCIDE');
  readonly observacion = signal('');
  readonly errorMonto = signal<string | null>(null);
  readonly guardando = signal(false);

  ngOnInit(): void {
    this.cargar();
  }

  cambiarFiltro(estado: string): void {
    this.filtro.set(estado);
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.pedidoService.pagosAdmin(this.filtro()).subscribe({
      next: (data) => {
        this.pagos.set(data);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }

  abrirDetalle(pago: Pago): void {
    this.detalle.set(null);
    this.detalleAbierto.set(true);
    this.cargandoDetalle.set(true);
    this.pedidoService.pagoAdmin(pago.id).subscribe({
      next: (detalle) => {
        this.detalle.set(detalle);
        this.cargandoDetalle.set(false);
      },
      error: () => {
        this.cargandoDetalle.set(false);
        this.detalleAbierto.set(false);
      },
    });
  }

  cerrarDetalle(): void {
    this.detalleAbierto.set(false);
    this.cargandoDetalle.set(false);
    this.detalle.set(null);
  }

  abrirAprobar(pago: Pago): void {
    this.pagoSeleccionado.set(pago);
    this.codigoOperacion.set(pago.codigoOperacion ?? '');
    this.montoRecibido.set(pago.montoEsperado ?? pago.monto);
    this.observacion.set('');
    this.errorMonto.set(null);
    this.aprobarAbierto.set(true);
  }

  abrirRechazar(pago: Pago): void {
    this.pagoSeleccionado.set(pago);
    this.motivo.set('MONTO_NO_COINCIDE');
    this.observacion.set('');
    this.rechazarAbierto.set(true);
  }

  cerrarAccion(): void {
    if (this.guardando()) return;
    this.aprobarAbierto.set(false);
    this.rechazarAbierto.set(false);
    this.pagoSeleccionado.set(null);
    this.errorMonto.set(null);
  }

  aprobar(): void {
    const pago = this.pagoSeleccionado();
    if (!pago) return;

    const monto = Number(this.montoRecibido());
    if (!Number.isFinite(monto) || monto <= 0) {
      this.errorMonto.set('Ingresa un monto recibido mayor a cero.');
      return;
    }
    this.errorMonto.set(null);

    const request: AprobarPagoRequest = {
      montoRecibido: Math.round(monto * 100) / 100,
      codigoOperacion: this.codigoOperacion().trim() || undefined,
      observacion: this.observacion().trim() || undefined,
    };

    this.guardando.set(true);
    this.pedidoService.aprobarPago(pago.id, request).subscribe({
      next: () => {
        this.guardando.set(false);
        this.aprobarAbierto.set(false);
        this.pagoSeleccionado.set(null);
        this.notify.exito(`Pago #${pago.id} aprobado y pedido #${pago.pedidoId} confirmado.`);
        this.cargar();
      },
      error: () => this.guardando.set(false),
    });
  }

  rechazar(): void {
    const pago = this.pagoSeleccionado();
    if (!pago) return;

    const motivo = this.motivo();
    const observacion = this.observacion().trim();
    if (motivo === 'OTRO' && !observacion) {
      this.notify.error('Detalla el motivo del rechazo en la observación.');
      return;
    }

    const request: RechazarPagoRequest = {
      motivo: motivo === 'OTRO' ? 'NO_VERIFICABLE' : motivo,
      observacion: observacion || undefined,
    };

    this.guardando.set(true);
    this.pedidoService.rechazarPago(pago.id, request).subscribe({
      next: () => {
        this.guardando.set(false);
        this.rechazarAbierto.set(false);
        this.pagoSeleccionado.set(null);
        this.notify.info(`Pago #${pago.id} rechazado.`);
        this.cargar();
      },
      error: () => this.guardando.set(false),
    });
  }

  claseEstado(estado: EstadoPago): string {
    const mapa: Record<string, string> = {
      PENDIENTE: 'badge-warn',
      EN_VERIFICACION: 'badge-warn',
      COMPLETADO: 'badge-brand',
      RECHAZADO: 'badge-danger',
      EXPIRADO: 'badge-neutral',
      REEMBOLSADO: 'badge-neutral',
    };
    return mapa[estado] ?? 'badge-neutral';
  }
}
