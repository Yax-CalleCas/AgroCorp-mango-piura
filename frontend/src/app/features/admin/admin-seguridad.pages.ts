import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AdminService } from '../../core/services/chat.service';
import { NotificationService } from '../../core/services/notification.service';
import { BloqueoCuenta, DlqMensaje } from '../../core/models/api.models';
import { FechaPipe } from '../../shared/pipes/formato.pipes';
import { EmptyStateComponent } from '../../shared/ui/empty-state.component';
import { IconComponent } from '../../shared/ui/icon.component';
import { ModalComponent } from '../../shared/ui/modal.component';
import { SpinnerComponent } from '../../shared/ui/spinner.component';

/**
 * H12: administración de cuentas bloqueadas (BR-A13).
 *
 * Lista las cuentas con bloqueo activo, muestra su detalle y permite
 * desbloquearlas con un motivo obligatorio. Solo ADMIN (roleGuard + backend).
 */
@Component({
  selector: 'app-admin-bloqueados',
  standalone: true,
  imports: [
    FormsModule,
    FechaPipe,
    EmptyStateComponent,
    IconComponent,
    ModalComponent,
    SpinnerComponent,
  ],
  template: `
    <div class="space-y-5">
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-[11px] font-semibold uppercase tracking-[0.14em] text-brand-700">
            Seguridad
          </p>
          <h1 class="mt-1 font-display text-[26px] font-semibold tracking-tight text-ink-900">
            Cuentas bloqueadas
          </h1>
          <p class="mt-1 text-[13px] text-ink-500">
            Bloqueos progresivos por intentos fallidos de inicio de sesión.
          </p>
        </div>
        <div class="flex items-center gap-2">
          <span class="badge-warn">{{ cuentas().length }} bloqueada(s)</span>
          <button type="button" class="btn-secondary btn-sm" [disabled]="cargando()" (click)="cargar()">
            <app-icon name="refresh" [tamano]="14" />
            Actualizar
          </button>
        </div>
      </div>

      @if (cargando()) {
        <div class="card flex items-center gap-3 p-5 text-sm text-ink-500">
          <app-spinner etiqueta="Cargando..." />
          Cargando cuentas…
        </div>
      } @else if (cuentas().length === 0) {
        <app-empty-state
          titulo="No hay cuentas bloqueadas"
          mensaje="Las cuentas aparecerán aquí cuando acumulen fallos de acceso y activo el bloqueo temporal."
          icono="lock"
        />
      } @else {
        <div class="space-y-3">
          @for (cuenta of cuentas(); track cuenta.usuarioId) {
            <article class="card p-5">
              <div class="flex flex-wrap items-start justify-between gap-4">
                <div class="flex items-start gap-3">
                  <span
                    class="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-danger-50 text-danger-700"
                    aria-hidden="true"
                  >
                    <app-icon name="lock" [tamano]="18" />
                  </span>
                  <div>
                    <p class="text-[14px] font-semibold text-ink-900">{{ cuenta.nombre }}</p>
                    <p class="text-[12px] text-ink-500">{{ cuenta.email }}</p>
                    <div class="mt-2 flex flex-wrap gap-2 text-[11px]">
                      <span class="badge-danger">Nivel {{ cuenta.nivelBloqueo }}</span>
                      <span class="badge-neutral">
                        {{ cuenta.intentosFallidos }} intento(s) fallido(s)
                      </span>
                      @if (cuenta.bloqueadoHasta) {
                        <span class="badge-warn">
                          Hasta {{ cuenta.bloqueadoHasta | fecha }}
                        </span>
                      }
                    </div>
                  </div>
                </div>
                <button
                  type="button"
                  class="btn-primary btn-sm"
                  (click)="abrirDesbloqueo(cuenta)"
                >
                  <app-icon name="shield-check" [tamano]="14" />
                  Desbloquear
                </button>
              </div>
              <dl class="mt-4 grid gap-2 border-t border-ink-100 pt-3 text-[11px] text-ink-500 sm:grid-cols-2">
                <div>
                  <dt class="font-semibold text-ink-600">Último login</dt>
                  <dd>{{ cuenta.ultimoLogin ? (cuenta.ultimoLogin | fecha) : 'Sin registro' }}</dd>
                </div>
                <div>
                  <dt class="font-semibold text-ink-600">Reintentar en</dt>
                  <dd>
                    {{ cuenta.reintentarEnSegundos ? cuenta.reintentarEnSegundos + ' s' : '—' }}
                  </dd>
                </div>
              </dl>
            </article>
          }
        </div>
      }
    </div>

    <app-modal
      [abierto]="modalAbierto()"
      titulo="Desbloquear cuenta"
      [subtitulo]="seleccionada()?.email ?? ''"
      ancho="sm"
      (cerrar)="cerrarModal()"
    >
      <form class="space-y-4" (submit)="$event.preventDefault(); confirmarDesbloqueo()">
        <div>
          <label class="label" for="motivo-desbloqueo">Motivo del desbloqueo</label>
          <textarea
            id="motivo-desbloqueo"
            class="input min-h-24"
            [(ngModel)]="motivo"
            name="motivo"
            maxlength="255"
            required
            placeholder="Ej. El cliente verificó su identidad por teléfono."
          ></textarea>
        </div>
        <div class="flex justify-end gap-2">
          <button type="button" class="btn-secondary" (click)="cerrarModal()">Cancelar</button>
          <button
            type="submit"
            class="btn-primary"
            [disabled]="procesando() || motivo.trim().length < 5"
          >
            @if (procesando()) {
              <span class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"></span>
            }
            Desbloquear
          </button>
        </div>
      </form>
    </app-modal>
  `,
})
export class AdminBloqueadosPage implements OnInit {
  private readonly admin = inject(AdminService);
  private readonly notify = inject(NotificationService);

  readonly cuentas = signal<BloqueoCuenta[]>([]);
  readonly cargando = signal(true);
  readonly modalAbierto = signal(false);
  readonly procesando = signal(false);
  readonly seleccionada = signal<BloqueoCuenta | null>(null);

  motivo = '';

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.admin.cuentasBloqueadas().subscribe({
      next: (cuentas) => {
        this.cuentas.set(cuentas);
        this.cargando.set(false);
      },
      error: () => {
        this.cargando.set(false);
        this.notify.error('No se pudieron cargar las cuentas bloqueadas.');
      },
    });
  }

  abrirDesbloqueo(cuenta: BloqueoCuenta): void {
    this.seleccionada.set(cuenta);
    this.motivo = '';
    this.modalAbierto.set(true);
  }

  cerrarModal(): void {
    this.modalAbierto.set(false);
    this.seleccionada.set(null);
  }

  confirmarDesbloqueo(): void {
    const cuenta = this.seleccionada();
    if (!cuenta || this.motivo.trim().length < 5 || this.procesando()) {
      return;
    }
    this.procesando.set(true);
    this.admin.desbloquear(cuenta.usuarioId, this.motivo.trim()).subscribe({
      next: () => {
        this.procesando.set(false);
        this.cerrarModal();
        this.notify.exito(`Cuenta ${cuenta.email} desbloqueada.`);
        this.cargar();
      },
      error: (err: { error?: { message?: string } }) => {
        this.procesando.set(false);
        this.notify.error(err?.error?.message ?? 'No se pudo desbloquear la cuenta.');
      },
    });
  }
}

/**
 * H12: cola de mensajes muertos (BR-M12).
 *
 * Lista los mensajes de la DLQ y permite reencolarlos; el backend valida que
 * el mensaje exista antes de republicarlo.
 */
@Component({
  selector: 'app-admin-dlq',
  standalone: true,
  imports: [FechaPipe, EmptyStateComponent, IconComponent, SpinnerComponent],
  template: `
    <div class="space-y-5">
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-[11px] font-semibold uppercase tracking-[0.14em] text-brand-700">
            Mensajería
          </p>
          <h1 class="mt-1 font-display text-[26px] font-semibold tracking-tight text-ink-900">
            Mensajes en DLQ
          </h1>
          <p class="mt-1 text-[13px] text-ink-500">
            Eventos rechazados que requieren revisión y reproceso manual.
          </p>
        </div>
        <div class="flex items-center gap-2">
          <span class="badge-neutral">{{ mensajes().length }} mensaje(s)</span>
          <button type="button" class="btn-secondary btn-sm" [disabled]="cargando()" (click)="cargar()">
            <app-icon name="refresh" [tamano]="14" />
            Actualizar
          </button>
        </div>
      </div>

      @if (cargando()) {
        <div class="card flex items-center gap-3 p-5 text-sm text-ink-500">
          <app-spinner etiqueta="Cargando..." />
          Consultando la cola…
        </div>
      } @else if (mensajes().length === 0) {
        <app-empty-state
          titulo="La DLQ está vacía"
          mensaje="No hay mensajes rechazados pendientes de reprocesar."
          icono="message"
        />
      } @else {
        <div class="space-y-3">
          @for (mensaje of mensajes(); track mensaje.id) {
            <article class="card p-5">
              <div class="flex flex-wrap items-start justify-between gap-4">
                <div class="min-w-0">
                  <p class="text-[13px] font-semibold text-ink-900">
                    {{ mensaje.eventType ?? 'Evento sin tipo' }}
                  </p>
                  <p class="mt-1 break-all text-[11px] text-ink-500">
                    ID: {{ mensaje.id }}
                  </p>
                  <div class="mt-2 flex flex-wrap gap-2 text-[11px]">
                    <span class="badge-neutral">{{ mensaje.cola }}</span>
                    @if (mensaje.routingKey) {
                      <span class="badge-neutral">{{ mensaje.routingKey }}</span>
                    }
                    @if (mensaje.recibidoEn) {
                      <span class="badge-warn">{{ mensaje.recibidoEn | fecha }}</span>
                    }
                  </div>
                  @if (mensaje.motivo) {
                    <p class="mt-2 text-[12px] text-danger-700">{{ mensaje.motivo }}</p>
                  }
                  @if (mensaje.payload) {
                    <pre class="mt-3 max-h-40 overflow-auto rounded-lg bg-ink-50 p-3 text-[10px] text-ink-600">{{ mensaje.payload }}</pre>
                  }
                </div>
                <button
                  type="button"
                  class="btn-secondary btn-sm"
                  [disabled]="reprocesando() === mensaje.id"
                  (click)="reprocesar(mensaje)"
                >
                  @if (reprocesando() === mensaje.id) {
                    <span class="h-3.5 w-3.5 animate-spin rounded-full border-2 border-ink-300 border-t-ink-700"></span>
                  } @else {
                    <app-icon name="refresh" [tamano]="14" />
                  }
                  Reprocesar
                </button>
              </div>
            </article>
          }
        </div>
      }
    </div>
  `,
})
export class AdminDlqPage implements OnInit {
  private readonly admin = inject(AdminService);
  private readonly notify = inject(NotificationService);

  readonly mensajes = signal<DlqMensaje[]>([]);
  readonly cargando = signal(true);
  readonly reprocesando = signal<string | null>(null);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.admin.mensajesDlq().subscribe({
      next: (mensajes) => {
        this.mensajes.set(mensajes);
        this.cargando.set(false);
      },
      error: () => {
        this.cargando.set(false);
        this.notify.error('No se pudo consultar la cola de mensajes.');
      },
    });
  }

  reprocesar(mensaje: DlqMensaje): void {
    if (this.reprocesando()) {
      return;
    }
    this.reprocesando.set(mensaje.id);
    this.admin.reprocesarDlq(mensaje.id).subscribe({
      next: () => {
        this.reprocesando.set(null);
        this.notify.exito('Mensaje reencolado para su reproceso.');
        this.cargar();
      },
      error: (err: { error?: { message?: string } }) => {
        this.reprocesando.set(null);
        this.notify.error(err?.error?.message ?? 'No se pudo reprocesar el mensaje.');
      },
    });
  }
}
