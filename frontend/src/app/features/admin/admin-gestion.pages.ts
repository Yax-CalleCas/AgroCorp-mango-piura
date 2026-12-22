import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { PedidoService } from '../../core/services/pedido.service';
import { CalificacionService } from '../../core/services/chat.service';
import { AdminService } from '../../core/services/chat.service';
import { NotificationService } from '../../core/services/notification.service';
import {
  Calificacion,
  CrearUsuarioRequest,
  EstadoPedido,
  Pedido,
  Rol,
  UsuarioAdmin,
} from '../../core/models/api.models';
import {
  EstadoPagoPipe,
  EstadoPedidoPipe,
  FechaPipe,
  ModalidadPagoPipe,
  SolesPipe,
} from '../../shared/pipes/formato.pipes';
import { EmptyStateComponent } from '../../shared/ui/empty-state.component';
import { IconComponent } from '../../shared/ui/icon.component';
import { ConfirmService } from '../../shared/ui/confirm.service';
import { ModalComponent } from '../../shared/ui/modal.component';

/**
 * Gestión de pedidos: ciclo completo de estados y confirmación de pagos.
 */
@Component({
  selector: 'app-admin-pedidos',
  standalone: true,
  imports: [
    RouterLink,
    SolesPipe,
    FechaPipe,
    EstadoPedidoPipe,
    EstadoPagoPipe,
    ModalidadPagoPipe,
    EmptyStateComponent,
    IconComponent,
  ],
  template: `
    <div class="space-y-5">
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-[11px] font-semibold uppercase tracking-[0.14em] text-brand-700">
            Operación
          </p>
          <h1 class="mt-1 font-display text-[26px] font-semibold tracking-tight text-ink-900">
            Pedidos
          </h1>
          <p class="mt-1 text-[13px] text-ink-500">
            Gestiona el ciclo completo: pago, preparación, envío y entrega.
          </p>
        </div>
        <span class="badge-warn">
          {{ contar('PENDIENTE') }}
          {{ contar('PENDIENTE') === 1 ? 'pendiente de pago' : 'pendientes de pago' }}
        </span>
      </div>

      <!-- Filtros -->
      <div class="flex flex-wrap gap-1.5">
        <button
          type="button"
          class="rounded-lg px-3 py-1.5 text-[11px] font-semibold transition"
          [class]="
            filtro() === null
              ? 'bg-ink-900 text-white shadow-sm'
              : 'bg-white text-ink-600 ring-1 ring-inset ring-ink-200 hover:bg-ink-50'
          "
          (click)="filtro.set(null)"
        >
          Todos ({{ pedidos().length }})
        </button>
        @for (estado of estados; track estado) {
          <button
            type="button"
            class="rounded-lg px-3 py-1.5 text-[11px] font-semibold transition"
            [class]="
              filtro() === estado
                ? 'bg-ink-900 text-white shadow-sm'
                : 'bg-white text-ink-600 ring-1 ring-inset ring-ink-200 hover:bg-ink-50'
            "
            (click)="filtro.set(estado)"
          >
            {{ estado | estadoPedido }} ({{ contar(estado) }})
          </button>
        }
        <a routerLink="/admin/caja" class="btn-ghost btn-sm ml-auto hidden sm:inline-flex">
          Caja de tienda
          <app-icon name="chevron-right" [tamano]="13" />
        </a>
        <a routerLink="/admin/pagos" class="btn-ghost btn-sm hidden sm:inline-flex">
          Conciliación de pagos
          <app-icon name="chevron-right" [tamano]="13" />
        </a>
      </div>

      @if (cargando()) {
        <div class="space-y-3">
          @for (n of [1, 2, 3]; track n) {
            <div class="card overflow-hidden">
              <div class="skeleton h-16 w-full"></div>
              <div class="space-y-2 p-5">
                <div class="skeleton h-3 w-2/3"></div>
                <div class="skeleton h-3 w-1/2"></div>
              </div>
            </div>
          }
        </div>
      } @else if (filtrados().length === 0) {
        <app-empty-state
          titulo="Sin pedidos en este estado"
          mensaje="Prueba con otro filtro o espera nuevas órdenes de clientes."
          icono="package"
        />
      } @else {
        <div class="space-y-3">
          @for (pedido of filtrados(); track pedido.id) {
            <article class="card overflow-hidden transition duration-300 hover:border-ink-300">
              <header
                class="flex flex-wrap items-center justify-between gap-3 border-b border-ink-100 bg-ink-50/50 px-5 py-3"
              >
                <div class="flex items-center gap-3">
                  <span
                    class="flex h-9 w-9 items-center justify-center rounded-lg bg-white text-[10px] font-bold text-ink-600 ring-1 ring-inset ring-ink-200"
                  >
                    #{{ pedido.id }}
                  </span>
                  <div>
                    <p class="text-[12px] font-bold text-ink-900">{{ pedido.nombreCliente }}</p>
                    <p class="flex items-center gap-1 text-[10px] text-ink-400">
                      <app-icon name="clock" [tamano]="10" />
                      {{ pedido.fechaCreacion | fecha }}
                    </p>
                  </div>
                </div>
                <div class="flex items-center gap-3">
                  <span [class]="claseEstado(pedido.estadoPedido)">
                    {{ pedido.estadoPedido | estadoPedido }}
                  </span>
                  <span class="font-display text-[16px] font-semibold tabular-nums text-ink-900">
                    {{ pedido.total | soles }}
                  </span>
                </div>
              </header>

              <div class="p-4 sm:p-5">
                <div class="mb-3 flex flex-wrap items-center gap-2 text-[11px] text-ink-500">
                  <span class="inline-flex items-center gap-1 rounded-lg bg-ink-50 px-2 py-1">
                    <app-icon name="wallet" [tamano]="11" />
                    {{ pedido.modalidadPago ? (pedido.modalidadPago | modalidadPago) : 'Pago sin elegir' }}
                  </span>
                  @if (pedido.pago; as pago) {
                    <span [class]="clasePago(pago.estadoPago)">
                      {{ pago.estadoPago | estadoPago }}
                    </span>
                  }
                  @if (pedido.modoEntrega) {
                    <span class="inline-flex items-center gap-1 rounded-lg bg-ink-50 px-2 py-1">
                      <app-icon name="truck" [tamano]="11" />
                      {{ pedido.modoEntrega === 'ENVIO' ? 'Envío' : 'Recojo en tienda' }}
                      @if (pedido.costoEnvio) {
                        · envío {{ pedido.costoEnvio | soles }}
                      }
                    </span>
                  }
                  @if (pedido.tipoComprobante) {
                    <span class="inline-flex items-center gap-1 rounded-lg bg-ink-50 px-2 py-1">
                      <app-icon name="file-text" [tamano]="11" />
                      {{ pedido.tipoComprobante === 'FACTURA' ? 'Factura' : 'Boleta' }}
                      @if (pedido.documentoReceptor) {
                        · {{ pedido.documentoReceptor }}
                      }
                    </span>
                  }
                  @if (pedido.direccionEntrega) {
                    <span class="truncate">Entrega: {{ pedido.direccionEntrega }}</span>
                  }
                </div>

                <ul class="grid gap-1 text-[11px] text-ink-600 sm:grid-cols-2 lg:grid-cols-3">
                  @for (detalle of pedido.detalles; track detalle.id) {
                    <li class="flex justify-between gap-2 rounded-lg bg-ink-50/60 px-2.5 py-1.5">
                      <span class="truncate">
                        <strong class="text-ink-800">{{ detalle.cantidad }}×</strong>
                        {{ detalle.nombreProducto }}
                      </span>
                      <span class="shrink-0 tabular-nums text-ink-500">
                        {{ detalle.subtotal | soles }}
                      </span>
                    </li>
                  }
                </ul>

                <div class="mt-3 flex flex-wrap gap-1.5 border-t border-ink-100 pt-3">
                  @if (pedido.estadoPedido === 'PENDIENTE') {
                    @if (pedido.pago?.estadoPago === 'EN_VERIFICACION') {
                      <a routerLink="/admin/pagos" class="btn-primary btn-sm">
                        <app-icon name="shield-check" [tamano]="13" />
                        Revisar pago
                      </a>
                      <span class="inline-flex items-center gap-1 px-1 text-[10px] text-ink-400">
                        El cliente declaró una transferencia; concíliala en Pagos.
                      </span>
                    } @else if (
                      pedido.modalidadPago === 'PAGO_EN_TIENDA' ||
                      pedido.pago?.metodoPago === 'PAGO_EN_TIENDA'
                    ) {
                      <a routerLink="/admin/caja" class="btn-primary btn-sm">
                        <app-icon name="banknote" [tamano]="13" />
                        Cobrar en caja
                      </a>
                    } @else if (pedido.pago; as pagoPendiente) {
                      <a routerLink="/admin/pagos" class="btn-secondary btn-sm">
                        <app-icon name="shield-check" [tamano]="13" />
                        Ver pago ({{ pagoPendiente.estadoPago | estadoPago }})
                      </a>
                    } @else {
                      <span class="inline-flex items-center gap-1 px-1 text-[10px] text-ink-400">
                        <app-icon name="clock" [tamano]="11" />
                        Esperando que el cliente elija forma de pago.
                      </span>
                    }
                  }
                  @if (siguiente(pedido.estadoPedido); as siguienteEstado) {
                    <button
                      type="button"
                      class="btn-secondary btn-sm"
                      (click)="avanzar(pedido, siguienteEstado)"
                    >
                      <app-icon name="arrow-right" [tamano]="13" />
                      Pasar a {{ siguienteEstado | estadoPedido }}
                    </button>
                  }
                  @if (puedeCancelar(pedido.estadoPedido)) {
                    <button type="button" class="btn-ghost btn-sm !text-danger-700 hover:!bg-danger-50" (click)="cancelar(pedido)">
                      <app-icon name="x" [tamano]="13" />
                      Cancelar
                    </button>
                  }
                  @if (pedido.estadoPedido === 'ENTREGADO' || pedido.estadoPedido === 'CANCELADO') {
                    <span class="inline-flex items-center gap-1 px-1 text-[10px] font-medium text-ink-400">
                      <app-icon name="check" [tamano]="11" />
                      Ciclo finalizado
                    </span>
                  }
                </div>
              </div>
            </article>
          }
        </div>
      }
    </div>
  `,
})
export class AdminPedidosPage implements OnInit {
  private readonly pedidoService = inject(PedidoService);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);

  readonly pedidos = signal<Pedido[]>([]);
  readonly cargando = signal(true);
  readonly filtro = signal<EstadoPedido | null>(null);

  readonly estados: EstadoPedido[] = [
    'PENDIENTE',
    'PAGADO',
    'EN_PROCESO',
    'ENVIADO',
    'ENTREGADO',
    'CANCELADO',
  ];

  readonly filtrados = computed(() => {
    const estado = this.filtro();
    return estado ? this.pedidos().filter((p) => p.estadoPedido === estado) : this.pedidos();
  });

  ngOnInit(): void {
    this.cargar();
  }

  contar(estado: EstadoPedido): number {
    return this.pedidos().filter((p) => p.estadoPedido === estado).length;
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

  /** Siguiente estado válido del ciclo, o null si es final. */
  siguiente(estado: EstadoPedido): EstadoPedido | null {
    const mapa: Partial<Record<EstadoPedido, EstadoPedido>> = {
      PAGADO: 'EN_PROCESO',
      EN_PROCESO: 'ENVIADO',
      ENVIADO: 'ENTREGADO',
    };
    return mapa[estado] ?? null;
  }

  /**
   * H27: el backend solo permite cancelar desde PENDIENTE, PAGADO o
   * EN_PROCESO. Un pedido ENVIADO ya salió del almacén.
   */
  puedeCancelar(estado: EstadoPedido): boolean {
    return estado === 'PENDIENTE' || estado === 'PAGADO' || estado === 'EN_PROCESO';
  }

  /** S4: los pagos ya no se confirman por el flujo legacy; se derivan a Caja o Pagos. */
  clasePago(estado: string): string {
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

  avanzar(pedido: Pedido, estado: EstadoPedido): void {
    this.pedidoService.cambiarEstado(pedido.id, estado).subscribe({
      next: () => {
        this.notify.exito(`Pedido #${pedido.id} actualizado.`);
        this.cargar();
      },
    });
  }

  async cancelar(pedido: Pedido): Promise<void> {
    const confirmado = await this.confirm.confirmar({
      titulo: `Cancelar pedido #${pedido.id}`,
      mensaje: 'Se devolverá el stock de los productos y el pedido quedará en estado cancelado.',
      etiquetaConfirmar: 'Cancelar pedido',
      etiquetaCancelar: 'Volver',
      peligro: true,
    });
    if (!confirmado) return;

    this.pedidoService.cambiarEstado(pedido.id, 'CANCELADO').subscribe({
      next: () => {
        this.notify.info(`Pedido #${pedido.id} cancelado y stock devuelto.`);
        this.cargar();
      },
    });
  }

  private cargar(): void {
    this.cargando.set(true);
    this.pedidoService.listar().subscribe({
      next: (data) => {
        this.pedidos.set(data);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }
}

/**
 * Gestión de usuarios: roles y activación de cuentas.
 */
@Component({
  selector: 'app-admin-usuarios',
  standalone: true,
  imports: [ReactiveFormsModule, FechaPipe, EmptyStateComponent, IconComponent, ModalComponent],
  template: `
    <div class="space-y-5">
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-[11px] font-semibold uppercase tracking-[0.14em] text-brand-700">
            Accesos
          </p>
          <h1 class="mt-1 font-display text-[26px] font-semibold tracking-tight text-ink-900">
            Usuarios
          </h1>
          <p class="mt-1 text-[13px] text-ink-500">
            {{ usuarios().length }} cuentas · crea usuarios, asigna roles y controla el acceso.
          </p>
        </div>

        <div class="flex flex-wrap items-center gap-2">
          <select
            class="field !w-auto !min-h-0 !py-2 text-[12px]"
            [value]="filtroRol()"
            (change)="cambiarFiltro($any($event.target).value)"
            aria-label="Filtrar por rol"
          >
            <option value="">Todos los roles</option>
            <option value="CLIENTE">Clientes</option>
            <option value="AGRONOMO">Agrónomos</option>
            <option value="CAJERO">Cajeros</option>
            <option value="ADMIN">Administradores</option>
          </select>

          <button type="button" class="btn-primary btn-sm" (click)="abrirCrear()">
            <app-icon name="plus" [tamano]="14" />
            Nuevo usuario
          </button>
        </div>
      </div>

      @if (cargando()) {
        <div class="table-wrap p-5">
          <div class="space-y-3">
            @for (n of [1, 2, 3, 4, 5]; track n) {
              <div class="skeleton h-12 w-full"></div>
            }
          </div>
        </div>
      } @else if (usuarios().length === 0) {
        <app-empty-state
          titulo="Sin usuarios"
          mensaje="No hay cuentas que coincidan con el filtro seleccionado."
          icono="users"
        />
      } @else {
        <div class="table-wrap">
          <div class="overflow-x-auto">
            <table class="data-table min-w-[900px]">
              <thead>
                <tr>
                  <th>Usuario</th>
                  <th>Teléfono</th>
                  <th>Rol</th>
                  <th>Estado</th>
                  <th>Registro</th>
                  <th class="!text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                @for (usuario of usuarios(); track usuario.id) {
                  <tr>
                    <td>
                      <div class="flex items-center gap-3">
                        <span
                          class="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-brand-100 to-brand-200 text-[11px] font-bold text-brand-900"
                        >
                          {{ usuario.nombre.charAt(0).toUpperCase() }}
                        </span>
                        <div class="min-w-0">
                          <p class="truncate text-[12px] font-semibold text-ink-900">
                            {{ usuario.nombre }}
                          </p>
                          <p class="truncate text-[11px] text-ink-400">{{ usuario.email }}</p>
                        </div>
                      </div>
                    </td>
                    <td class="whitespace-nowrap text-[12px] text-ink-600">
                      {{ usuario.telefono ?? '—' }}
                    </td>
                    <td>
                      <select
                        class="field !min-h-0 !w-auto !rounded-lg !py-1 !text-[11px]"
                        [value]="usuario.rol"
                        (change)="cambiarRol(usuario, $any($event.target).value)"
                        [attr.aria-label]="'Rol de ' + usuario.nombre"
                      >
                        @for (rol of roles; track rol) {
                          <option [value]="rol">{{ etiquetaRol(rol) }}</option>
                        }
                      </select>
                    </td>
                    <td>
                      <span [class]="usuario.activo ? 'badge-brand' : 'badge-danger'">
                        {{ usuario.activo ? 'Activo' : 'Inactivo' }}
                      </span>
                    </td>
                    <td class="whitespace-nowrap text-[11px] text-ink-500">
                      {{ usuario.fechaRegistro | fecha }}
                    </td>
                    <td class="text-right">
                      <button
                        type="button"
                        class="inline-flex items-center gap-1 rounded-lg px-2 py-1 text-[11px] font-semibold transition"
                        [class]="
                          usuario.activo
                            ? 'text-danger-700 hover:bg-danger-50'
                            : 'text-brand-700 hover:bg-brand-50'
                        "
                        (click)="alternarEstado(usuario)"
                      >
                        <app-icon [name]="usuario.activo ? 'x' : 'check'" [tamano]="12" />
                        {{ usuario.activo ? 'Desactivar' : 'Activar' }}
                      </button>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }
    </div>

    <app-modal
      [abierto]="modalAbierto()"
      titulo="Nuevo usuario"
      subtitulo="Crea una cuenta y asígnale el rol con el que accederá al sistema."
      ancho="md"
      (cerrar)="cerrarModal()"
    >
      <form class="space-y-4" [formGroup]="form" (ngSubmit)="guardar()" novalidate>
        <div class="grid gap-4 sm:grid-cols-2">
          <div class="sm:col-span-2">
            <label for="nuevo-nombre" class="label">Nombre completo *</label>
            <input
              id="nuevo-nombre"
              type="text"
              class="field"
              [class.field-invalid]="invalido('nombre')"
              formControlName="nombre"
              placeholder="Ej. María Torres"
              autocomplete="off"
            />
            @if (invalido('nombre')) {
              <p class="hint-error">
                <app-icon name="alert" [tamano]="12" />
                El nombre es obligatorio (máximo 100 caracteres).
              </p>
            }
          </div>

          <div>
            <label for="nuevo-email" class="label">Correo electrónico *</label>
            <input
              id="nuevo-email"
              type="email"
              class="field"
              [class.field-invalid]="invalido('email')"
              formControlName="email"
              placeholder="usuario@agrocorp.com"
              autocomplete="off"
            />
            @if (invalido('email')) {
              <p class="hint-error">
                <app-icon name="alert" [tamano]="12" />
                Ingresa un correo electrónico válido.
              </p>
            }
          </div>

          <div>
            <label for="nuevo-telefono" class="label">Teléfono</label>
            <input
              id="nuevo-telefono"
              type="tel"
              class="field"
              [class.field-invalid]="invalido('telefono')"
              formControlName="telefono"
              placeholder="999 000 000"
              maxlength="20"
            />
            @if (invalido('telefono')) {
              <p class="hint-error">
                <app-icon name="alert" [tamano]="12" />
                El teléfono no puede superar los 20 caracteres.
              </p>
            }
          </div>

          <div>
            <label for="nuevo-password" class="label">Contraseña *</label>
            <input
              id="nuevo-password"
              type="password"
              class="field"
              [class.field-invalid]="invalido('password')"
              formControlName="password"
              placeholder="Mínimo 6 caracteres"
              autocomplete="new-password"
            />
            @if (invalido('password')) {
              <p class="hint-error">
                <app-icon name="alert" [tamano]="12" />
                La contraseña debe tener al menos 6 caracteres.
              </p>
            }
          </div>

          <div>
            <label for="nuevo-rol" class="label">Rol *</label>
            <select id="nuevo-rol" class="field" formControlName="rol">
              @for (rol of roles; track rol) {
                <option [value]="rol">{{ etiquetaRol(rol) }}</option>
              }
            </select>
          </div>

          <label
            class="flex cursor-pointer items-center gap-2.5 rounded-xl border border-ink-200/70 px-3.5 py-3 sm:col-span-2"
          >
            <input
              type="checkbox"
              formControlName="activo"
              class="h-4 w-4 rounded accent-brand-700"
            />
            <span class="text-[12px] font-medium text-ink-700">
              Cuenta activa desde el primer momento
            </span>
          </label>
        </div>

        <div class="modal-actions">
          <button type="button" class="btn-secondary" (click)="cerrarModal()">Cancelar</button>
          <button type="submit" class="btn-primary" [disabled]="guardando()">
            @if (guardando()) {
              <span
                class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"
              ></span>
              Creando...
            } @else {
              Crear usuario
            }
          </button>
        </div>
      </form>
    </app-modal>
  `,
})
export class AdminUsuariosPage implements OnInit {
  private readonly adminService = inject(AdminService);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);
  private readonly fb = inject(FormBuilder);

  readonly usuarios = signal<UsuarioAdmin[]>([]);
  readonly cargando = signal(true);
  readonly filtroRol = signal('');
  readonly modalAbierto = signal(false);
  readonly guardando = signal(false);

  readonly roles: Rol[] = ['CLIENTE', 'AGRONOMO', 'CAJERO', 'ADMIN', 'VISITANTE'];

  readonly form = this.fb.nonNullable.group({
    nombre: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    telefono: ['', [Validators.maxLength(20)]],
    password: ['', [Validators.required, Validators.minLength(6), Validators.maxLength(100)]],
    rol: ['CLIENTE' as Rol, [Validators.required]],
    activo: [true],
  });

  ngOnInit(): void {
    this.cargar();
  }

  etiquetaRol(rol: string): string {
    const etiquetas: Record<string, string> = {
      VISITANTE: 'Visitante',
      CLIENTE: 'Cliente',
      AGRONOMO: 'Agrónomo',
      CAJERO: 'Cajero',
      ADMIN: 'Administrador',
    };
    return etiquetas[rol] ?? rol;
  }

  invalido(campo: string): boolean {
    const control = this.form.get(campo);
    return !!control && control.invalid && (control.touched || control.dirty);
  }

  abrirCrear(): void {
    this.form.reset({
      nombre: '',
      email: '',
      telefono: '',
      password: '',
      rol: 'CLIENTE',
      activo: true,
    });
    this.modalAbierto.set(true);
  }

  cerrarModal(): void {
    if (this.guardando()) return;
    this.modalAbierto.set(false);
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const valores = this.form.getRawValue();
    const request: CrearUsuarioRequest = {
      nombre: valores.nombre.trim(),
      email: valores.email.trim(),
      telefono: valores.telefono.trim() || null,
      password: valores.password,
      rol: valores.rol,
      activo: valores.activo,
    };

    this.guardando.set(true);
    this.adminService.crearUsuario(request).subscribe({
      next: (usuario) => {
        this.guardando.set(false);
        this.modalAbierto.set(false);
        this.notify.exito(
          `Usuario ${usuario.nombre} creado con rol ${this.etiquetaRol(usuario.rol)}.`,
        );
        if (this.filtroRol() && this.filtroRol() !== usuario.rol) {
          this.filtroRol.set('');
        }
        this.cargar();
      },
      error: () => this.guardando.set(false),
    });
  }

  cambiarFiltro(rol: string): void {
    this.filtroRol.set(rol);
    this.cargar();
  }

  cambiarRol(usuario: UsuarioAdmin, rol: string): void {
    this.adminService.cambiarRol(usuario.id, rol).subscribe({
      next: () => {
        this.notify.exito(`Rol de ${usuario.nombre} actualizado a ${this.etiquetaRol(rol)}.`);
        this.cargar();
      },
    });
  }

  async alternarEstado(usuario: UsuarioAdmin): Promise<void> {
    const confirmado = await this.confirm.confirmar({
      titulo: usuario.activo ? 'Desactivar cuenta' : 'Activar cuenta',
      mensaje: usuario.activo
        ? `${usuario.nombre} no podrá iniciar sesión mientras la cuenta esté desactivada.`
        : `${usuario.nombre} podrá iniciar sesión nuevamente.`,
      etiquetaConfirmar: usuario.activo ? 'Desactivar' : 'Activar',
      peligro: usuario.activo,
    });
    if (!confirmado) return;

    this.adminService.cambiarEstado(usuario.id, !usuario.activo).subscribe({
      next: () => {
        this.notify.info(`Cuenta ${usuario.activo ? 'desactivada' : 'activada'}.`);
        this.cargar();
      },
    });
  }

  private cargar(): void {
    this.cargando.set(true);
    this.adminService.usuarios(this.filtroRol() || undefined).subscribe({
      next: (data) => {
        this.usuarios.set(data);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }
}

/**
 * Moderación de calificaciones.
 */
@Component({
  selector: 'app-admin-calificaciones',
  standalone: true,
  imports: [FechaPipe, EmptyStateComponent, IconComponent],
  template: `
    <div class="space-y-5">
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-[11px] font-semibold uppercase tracking-[0.14em] text-brand-700">
            Reputación
          </p>
          <h1 class="mt-1 font-display text-[26px] font-semibold tracking-tight text-ink-900">
            Calificaciones
          </h1>
          <p class="mt-1 text-[13px] text-ink-500">
            {{ calificaciones().length }} reseñas de pedidos entregados. Puedes retirar contenido
            inapropiado.
          </p>
        </div>
      </div>

      @if (cargando()) {
        <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          @for (n of [1, 2, 3]; track n) {
            <div class="card p-5">
              <div class="skeleton h-4 w-1/2"></div>
              <div class="skeleton mt-3 h-3 w-full"></div>
              <div class="skeleton mt-2 h-3 w-4/5"></div>
            </div>
          }
        </div>
      } @else if (calificaciones().length === 0) {
        <app-empty-state
          titulo="Aún no hay calificaciones"
          mensaje="Las reseñas de pedidos entregados aparecerán aquí para su moderación."
          icono="star"
        />
      } @else {
        <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          @for (calificacion of calificaciones(); track calificacion.id) {
            <article class="card flex flex-col p-5">
              <div class="flex items-start justify-between gap-2">
                <div class="flex min-w-0 items-center gap-2.5">
                  <span
                    class="flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-brand-50 text-[11px] font-bold text-brand-800"
                  >
                    {{ calificacion.nombreCliente.charAt(0).toUpperCase() }}
                  </span>
                  <div class="min-w-0">
                    <p class="truncate text-[12px] font-bold text-ink-900">
                      {{ calificacion.nombreCliente }}
                    </p>
                    <p class="text-[10px] text-ink-400">
                      Pedido #{{ calificacion.pedidoId }} · {{ calificacion.fechaCalificacion | fecha }}
                    </p>
                  </div>
                </div>
                <div class="flex shrink-0 gap-0.5 text-gold-400" aria-hidden="true">
                  @for (n of [1, 2, 3, 4, 5]; track n) {
                    <app-icon
                      [name]="n <= calificacion.puntuacion ? 'star-filled' : 'star'"
                      [tamano]="11"
                    />
                  }
                </div>
              </div>

              <p class="mt-3 flex-1 rounded-lg bg-ink-50/60 px-3 py-2.5 text-[12px] leading-relaxed text-ink-600">
                {{ calificacion.comentario ?? 'Sin comentario.' }}
              </p>

              <button
                type="button"
                class="mt-3 inline-flex items-center gap-1 self-end rounded-lg px-2 py-1.5 text-[11px] font-semibold text-danger-700 transition hover:bg-danger-50"
                (click)="eliminar(calificacion)"
              >
                <app-icon name="trash" [tamano]="12" />
                Eliminar reseña
              </button>
            </article>
          }
        </div>
      }
    </div>
  `,
})
export class AdminCalificacionesPage implements OnInit {
  private readonly calificacionService = inject(CalificacionService);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);

  readonly calificaciones = signal<Calificacion[]>([]);
  readonly cargando = signal(true);

  ngOnInit(): void {
    this.cargar();
  }

  async eliminar(calificacion: Calificacion): Promise<void> {
    const confirmado = await this.confirm.confirmar({
      titulo: 'Eliminar reseña',
      mensaje: `Se eliminará la reseña de ${calificacion.nombreCliente}. Esta acción no se puede deshacer.`,
      etiquetaConfirmar: 'Eliminar',
      peligro: true,
    });
    if (!confirmado) return;

    this.calificacionService.eliminar(calificacion.id).subscribe({
      next: () => {
        this.notify.info('Reseña eliminada.');
        this.cargar();
      },
    });
  }

  private cargar(): void {
    this.cargando.set(true);
    this.calificacionService.listar().subscribe({
      next: (data) => {
        this.calificaciones.set(data);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }
}
