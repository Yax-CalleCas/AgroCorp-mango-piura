import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CatalogoService } from '../../core/services/producto.service';
import { EtapaService } from '../../core/services/variedad.service';
import { VariedadService } from '../../core/services/variedad.service';
import { NotificationService } from '../../core/services/notification.service';
import {
  EtapaFenologica,
  NivelRiesgo,
  PlagaEnfermedad,
  VariedadMango,
} from '../../core/models/api.models';
import { IconComponent } from '../../shared/ui/icon.component';
import { ModalComponent } from '../../shared/ui/modal.component';
import { ConfirmService } from '../../shared/ui/confirm.service';
import { EmptyStateComponent } from '../../shared/ui/empty-state.component';
import { ImagenComponent } from '../../shared/ui/imagen.component';
import { SubirImagenComponent } from '../../shared/ui/subir-imagen.component';
import { ImagenService } from '../../core/services/imagen.service';

/**
 * CRUD de plagas y enfermedades de la base fitosanitaria.
 */
@Component({
  selector: 'app-admin-plagas',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    IconComponent,
    ModalComponent,
    EmptyStateComponent,
    ImagenComponent,
    SubirImagenComponent,
  ],
  template: `
    <div class="space-y-5">
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-[11px] font-semibold uppercase tracking-[0.14em] text-brand-700">
            Base fitosanitaria
          </p>
          <h1 class="mt-1 font-display text-[26px] font-semibold tracking-tight text-ink-900">
            Plagas y enfermedades
          </h1>
          <p class="mt-1 text-[13px] text-ink-500">
            {{ plagas().length }} registros usados por el chatbot y las recomendaciones.
          </p>
        </div>
        <button type="button" class="btn-primary btn-sm" (click)="abrirCrear()">
          <app-icon name="plus" [tamano]="15" />
          Nuevo registro
        </button>
      </div>

      @if (cargando()) {
        <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          @for (n of [1, 2, 3]; track n) {
            <div class="card p-5">
              <div class="skeleton h-4 w-2/3"></div>
              <div class="skeleton mt-2 h-3 w-1/3"></div>
              <div class="skeleton mt-4 h-3 w-full"></div>
              <div class="skeleton mt-2 h-3 w-4/5"></div>
            </div>
          }
        </div>
      } @else if (plagas().length === 0) {
        <app-empty-state
          titulo="Sin registros fitosanitarios"
          mensaje="Registra plagas y enfermedades para asociarlas a insumos y etapas del cultivo."
          icono="bug"
        >
          <button type="button" class="btn-primary mt-2" (click)="abrirCrear()">
            Crear registro
          </button>
        </app-empty-state>
      } @else {
        <div class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
          @for (plaga of plagas(); track plaga.id) {
            <article class="card group flex flex-col p-5 transition duration-300 hover:shadow-[var(--shadow-lift)]">
              @if (plaga.imagenReferencia) {
                <app-imagen
                  [src]="img.resolver(plaga.imagenReferencia)"
                  [alt]="plaga.nombre"
                  contenedor="mb-3 h-28 w-full rounded-lg"
                  [zoom]="false"
                  [esqueleto]="false"
                />
              }
              <div class="flex items-start justify-between gap-2">
                <div class="min-w-0">
                  <h2 class="truncate text-[13px] font-bold text-ink-900">{{ plaga.nombre }}</h2>
                  <p class="mt-0.5 text-[10px] font-medium uppercase tracking-wider text-ink-400">
                    {{ plaga.tipo }}
                  </p>
                </div>
                <span [class]="claseRiesgo(plaga.nivelRiesgo)">
                  {{ plaga.nivelRiesgo ?? 'SIN NIVEL' }}
                </span>
              </div>

              <p class="mt-3 line-clamp-3 flex-1 text-[12px] leading-relaxed text-ink-500">
                {{ plaga.sintomasDescripcion ?? 'Sin síntomas registrados.' }}
              </p>

              <div class="mt-4 flex items-center justify-end gap-1 border-t border-ink-100 pt-3">
                <button
                  type="button"
                  class="inline-flex items-center gap-1 rounded-lg px-2 py-1.5 text-[11px] font-semibold text-ink-500 transition hover:bg-brand-50 hover:text-brand-700"
                  (click)="abrirEditar(plaga)"
                >
                  <app-icon name="edit" [tamano]="12" />
                  Editar
                </button>
                <button
                  type="button"
                  class="inline-flex items-center gap-1 rounded-lg px-2 py-1.5 text-[11px] font-semibold text-ink-500 transition hover:bg-danger-50 hover:text-danger-700"
                  (click)="eliminar(plaga)"
                >
                  <app-icon name="trash" [tamano]="12" />
                  Eliminar
                </button>
              </div>
            </article>
          }
        </div>
      }
    </div>

    <app-modal
      [abierto]="modalAbierto()"
      [titulo]="editando() ? 'Editar registro' : 'Nuevo registro'"
      subtitulo="Información fitosanitaria visible en el asesoramiento público."
      ancho="md"
      (cerrar)="cerrar()"
    >
      <form class="space-y-4" [formGroup]="form" (ngSubmit)="guardar()" novalidate>
        <div>
          <label for="nombre" class="label">Nombre *</label>
          <input
            id="nombre"
            type="text"
            class="field"
            [class.field-invalid]="invalido('nombre')"
            formControlName="nombre"
            placeholder="Ej. Antracnosis"
          />
          @if (invalido('nombre')) {
            <p class="hint-error">
              <app-icon name="alert" [tamano]="12" />
              El nombre es obligatorio.
            </p>
          }
        </div>

        <div class="grid gap-4 sm:grid-cols-2">
          <div>
            <label for="tipo" class="label">Tipo *</label>
            <select id="tipo" class="field" formControlName="tipo">
              <option value="Plaga">Plaga</option>
              <option value="Enfermedad">Enfermedad</option>
              <option value="Carencia Nutricional">Carencia nutricional</option>
            </select>
          </div>
          <div>
            <label for="nivelRiesgo" class="label">Nivel de riesgo</label>
            <select id="nivelRiesgo" class="field" formControlName="nivelRiesgo">
              <option value="">Sin definir</option>
              <option value="BAJO">Bajo</option>
              <option value="MEDIO">Medio</option>
              <option value="ALTO">Alto</option>
            </select>
          </div>
        </div>

        <div>
          <label for="sintomasDescripcion" class="label">Síntomas y descripción</label>
          <textarea
            id="sintomasDescripcion"
            rows="4"
            class="field resize-none"
            formControlName="sintomasDescripcion"
            placeholder="Describe los síntomas visibles y el contexto de aparición..."
          ></textarea>
        </div>

        <div>
          <span class="label">Imagen de referencia</span>
          <app-subir-imagen
            carpeta="plagas"
            etiqueta="la plaga"
            marcador="/img/plagas/antracnosis.jpg"
            [valor]="form.controls.imagenReferencia.value"
            (valorCambiado)="form.controls.imagenReferencia.setValue($event ?? '')"
          />
        </div>

        <div class="modal-actions">
          <button type="button" class="btn-secondary" (click)="cerrar()">Cancelar</button>
          <button type="submit" class="btn-primary" [disabled]="guardando()">
            @if (guardando()) {
              <span class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"></span>
              Guardando...
            } @else {
              {{ editando() ? 'Actualizar' : 'Crear registro' }}
            }
          </button>
        </div>
      </form>
    </app-modal>
  `,
})
export class AdminPlagasPage implements OnInit {
  private readonly catalogoService = inject(CatalogoService);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);
  private readonly fb = inject(FormBuilder);

  readonly img = inject(ImagenService);

  readonly plagas = signal<PlagaEnfermedad[]>([]);
  readonly cargando = signal(true);
  readonly modalAbierto = signal(false);
  readonly editando = signal<PlagaEnfermedad | null>(null);
  readonly guardando = signal(false);

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    tipo: ['Plaga', Validators.required],
    nivelRiesgo: [''],
    sintomasDescripcion: [''],
    imagenReferencia: [''],
  });

  ngOnInit(): void {
    this.cargar();
  }

  claseRiesgo(nivel: string | null): string {
    if (nivel === 'ALTO') return 'badge-danger';
    if (nivel === 'MEDIO') return 'badge-warn';
    if (nivel === 'BAJO') return 'badge-brand';
    return 'badge-neutral';
  }

  invalido(campo: string): boolean {
    const control = this.form.get(campo);
    return !!control && control.invalid && (control.touched || control.dirty);
  }

  abrirCrear(): void {
    this.editando.set(null);
    this.form.reset({
      nombre: '',
      tipo: 'Plaga',
      nivelRiesgo: '',
      sintomasDescripcion: '',
      imagenReferencia: '',
    });
    this.modalAbierto.set(true);
  }

  abrirEditar(plaga: PlagaEnfermedad): void {
    this.editando.set(plaga);
    this.form.reset({
      nombre: plaga.nombre,
      tipo: plaga.tipo,
      nivelRiesgo: plaga.nivelRiesgo ?? '',
      sintomasDescripcion: plaga.sintomasDescripcion ?? '',
      imagenReferencia: plaga.imagenReferencia ?? '',
    });
    this.modalAbierto.set(true);
  }

  cerrar(): void {
    this.modalAbierto.set(false);
    this.editando.set(null);
  }

  guardar(): void {
    if (this.guardando()) return;

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const v = this.form.getRawValue();
    const request = {
      nombre: v.nombre.trim(),
      tipo: v.tipo,
      nivelRiesgo: (v.nivelRiesgo || undefined) as NivelRiesgo | undefined,
      sintomasDescripcion: v.sintomasDescripcion || undefined,
      imagenReferencia: v.imagenReferencia.trim(),
    };

    this.guardando.set(true);
    const existente = this.editando();

    const peticion$ = existente
      ? this.catalogoService.actualizarPlaga(existente.id, request)
      : this.catalogoService.crearPlaga(request);

    peticion$.subscribe({
      next: () => {
        this.guardando.set(false);
        this.cerrar();
        this.notify.exito(existente ? 'Registro actualizado.' : 'Registro creado.');
        this.cargar();
      },
      error: () => this.guardando.set(false),
    });
  }

  async eliminar(plaga: PlagaEnfermedad): Promise<void> {
    const confirmado = await this.confirm.confirmar({
      titulo: 'Eliminar registro',
      mensaje: `"${plaga.nombre}" se quitará de la base fitosanitaria y de las recomendaciones asociadas.`,
      etiquetaConfirmar: 'Eliminar',
      peligro: true,
    });
    if (!confirmado) return;

    this.catalogoService.eliminarPlaga(plaga.id).subscribe({
      next: () => {
        this.notify.info('Registro eliminado.');
        this.cargar();
      },
    });
  }

  private cargar(): void {
    this.cargando.set(true);
    this.catalogoService.listarPlagas().subscribe({
      next: (data) => {
        this.plagas.set(data);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }
}

/**
 * CRUD de etapas fenológicas por variedad.
 */
@Component({
  selector: 'app-admin-etapas',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    IconComponent,
    ModalComponent,
    EmptyStateComponent,
    ImagenComponent,
    SubirImagenComponent,
  ],
  template: `
    <div class="space-y-5">
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-[11px] font-semibold uppercase tracking-[0.14em] text-brand-700">
            Ciclo de cultivo
          </p>
          <h1 class="mt-1 font-display text-[26px] font-semibold tracking-tight text-ink-900">
            Etapas fenológicas
          </h1>
          <p class="mt-1 text-[13px] text-ink-500">
            {{ etapas().length }} etapas registradas para el filtro actual.
          </p>
        </div>
        <button type="button" class="btn-primary btn-sm" (click)="abrirCrear()">
          <app-icon name="plus" [tamano]="15" />
          Nueva etapa
        </button>
      </div>

      <div class="card flex flex-wrap items-end gap-3 p-4">
        <div class="min-w-52 flex-1">
          <label for="filtroVariedad" class="label">
            <app-icon name="filter" [tamano]="13" class="text-brand-600" />
            Filtrar por variedad
          </label>
          <select
            id="filtroVariedad"
            class="field max-w-sm"
            [value]="filtroVariedad()"
            (change)="cambiarFiltro(+$any($event.target).value)"
          >
            <option value="0">Todas las variedades</option>
            @for (variedad of variedades(); track variedad.id) {
              <option [value]="variedad.id">{{ variedad.nombre }}</option>
            }
          </select>
        </div>
      </div>

      @if (cargando()) {
        <div class="table-wrap p-5">
          <div class="space-y-3">
            @for (n of [1, 2, 3, 4]; track n) {
              <div class="skeleton h-12 w-full"></div>
            }
          </div>
        </div>
      } @else if (etapas().length === 0) {
        <app-empty-state
          titulo="Sin etapas registradas"
          mensaje="Este filtro no tiene etapas. Crea una nueva o cambia la variedad seleccionada."
          icono="sprout"
        >
          <button type="button" class="btn-primary mt-2" (click)="abrirCrear()">Crear etapa</button>
        </app-empty-state>
      } @else {
        <div class="table-wrap">
          <div class="overflow-x-auto">
            <table class="data-table min-w-[820px]">
              <thead>
                <tr>
                  <th class="!w-16">Orden</th>
                  <th>Etapa</th>
                  <th>Variedad</th>
                  <th>Fase</th>
                  <th>Días</th>
                  <th class="!text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                @for (etapa of etapas(); track etapa.id) {
                  <tr>
                    <td>
                      <span
                        class="flex h-7 w-7 items-center justify-center rounded-lg bg-ink-100 text-[11px] font-bold tabular-nums text-ink-600"
                      >
                        {{ etapa.orden ?? '—' }}
                      </span>
                    </td>
                    <td>
                      <div class="flex items-center gap-2.5">
                        <app-imagen
                          [src]="img.resolver(etapa.imagenUrl)"
                          [alt]="'Etapa ' + etapa.nombreEtapa"
                          contenedor="h-9 w-9 shrink-0 rounded-md"
                          [zoom]="false"
                          [esqueleto]="false"
                        />
                        <span class="text-[12px] font-semibold text-ink-900">
                          {{ etapa.nombreEtapa }}
                        </span>
                      </div>
                    </td>
                    <td class="text-[12px] text-ink-600">{{ etapa.nombreVariedad }}</td>
                    <td>
                      <span
                        [class]="etapa.faseFisiologica === 'ESTRES_NECESARIO' ? 'badge-warn' : 'badge-brand'"
                      >
                        {{ etapa.faseFisiologica === 'ESTRES_NECESARIO' ? 'Estrés' : 'Energía' }}
                      </span>
                    </td>
                    <td class="text-[12px] tabular-nums text-ink-600">
                      {{ etapa.diasDuracion ?? '—' }}
                    </td>
                    <td class="text-right">
                      <div class="flex items-center justify-end gap-1">
                        <button
                          type="button"
                          class="rounded-lg p-1.5 text-ink-400 transition hover:bg-brand-50 hover:text-brand-700"
                          (click)="abrirEditar(etapa)"
                          aria-label="Editar etapa"
                        >
                          <app-icon name="edit" [tamano]="14" />
                        </button>
                        <button
                          type="button"
                          class="rounded-lg p-1.5 text-ink-400 transition hover:bg-danger-50 hover:text-danger-700"
                          (click)="eliminar(etapa)"
                          aria-label="Eliminar etapa"
                        >
                          <app-icon name="trash" [tamano]="14" />
                        </button>
                      </div>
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
      [titulo]="editando() ? 'Editar etapa' : 'Nueva etapa'"
      subtitulo="Cada etapa forma parte del ciclo fenológico de una variedad."
      ancho="lg"
      (cerrar)="cerrar()"
    >
      <form class="space-y-4" [formGroup]="form" (ngSubmit)="guardar()" novalidate>
        <div class="grid gap-4 sm:grid-cols-2">
          <div class="sm:col-span-2">
            <label for="variedadId" class="label">Variedad *</label>
            <select id="variedadId" class="field" formControlName="variedadId">
              @for (variedad of variedades(); track variedad.id) {
                <option [value]="variedad.id">{{ variedad.nombre }}</option>
              }
            </select>
          </div>

          <div class="sm:col-span-2">
            <label for="nombreEtapa" class="label">Nombre de la etapa *</label>
            <input
              id="nombreEtapa"
              type="text"
              class="field"
              [class.field-invalid]="invalido('nombreEtapa')"
              formControlName="nombreEtapa"
              placeholder="Ej. Inducción floral"
            />
            @if (invalido('nombreEtapa')) {
              <p class="hint-error">
                <app-icon name="alert" [tamano]="12" />
                El nombre es obligatorio.
              </p>
            }
          </div>

          <div class="sm:col-span-2">
            <span class="label">Imagen de la etapa</span>
            <app-subir-imagen
              carpeta="etapas"
              etiqueta="la etapa"
              marcador="/img/etapas/mi-etapa.jpg"
              [valor]="form.controls.imagenUrl.value"
              (valorCambiado)="form.controls.imagenUrl.setValue($event ?? '')"
            />
          </div>

          <div>
            <label for="faseFisiologica" class="label">Fase fisiológica *</label>
            <select id="faseFisiologica" class="field" formControlName="faseFisiologica">
              <option value="ESTRES_NECESARIO">Estrés necesario</option>
              <option value="ENERGIA_BALANCE">Energía / balance</option>
            </select>
          </div>

          <div>
            <label for="orden" class="label">Orden</label>
            <input id="orden" type="number" min="1" class="field tabular-nums" formControlName="orden" />
          </div>

          <div>
            <label for="diasDuracion" class="label">Duración (días)</label>
            <input
              id="diasDuracion"
              type="number"
              min="1"
              class="field tabular-nums"
              formControlName="diasDuracion"
            />
          </div>

          <div>
            <label for="descripcion" class="label">Descripción</label>
            <textarea
              id="descripcion"
              rows="2"
              class="field resize-none"
              formControlName="descripcion"
              placeholder="Qué ocurre en esta etapa..."
            ></textarea>
          </div>

          <div class="sm:col-span-2">
            <label for="recomendacionesRiego" class="label">Recomendaciones de riego</label>
            <textarea
              id="recomendacionesRiego"
              rows="2"
              class="field resize-none"
              formControlName="recomendacionesRiego"
              placeholder="Frecuencia, volumen o suspensión de riego..."
            ></textarea>
          </div>

          <div class="sm:col-span-2">
            <label for="recomendacionesGenerales" class="label">Recomendaciones generales</label>
            <textarea
              id="recomendacionesGenerales"
              rows="3"
              class="field resize-none"
              formControlName="recomendacionesGenerales"
              placeholder="Manejo agronómico recomendado durante esta etapa..."
            ></textarea>
          </div>

          <div class="sm:col-span-2">
            <label for="erroresComunes" class="label">Errores comunes</label>
            <textarea
              id="erroresComunes"
              rows="3"
              class="field resize-none"
              formControlName="erroresComunes"
              placeholder="Prácticas que conviene evitar en esta etapa..."
            ></textarea>
          </div>
        </div>

        <div class="modal-actions">
          <button type="button" class="btn-secondary" (click)="cerrar()">Cancelar</button>
          <button type="submit" class="btn-primary" [disabled]="guardando()">
            @if (guardando()) {
              <span class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"></span>
              Guardando...
            } @else {
              {{ editando() ? 'Actualizar etapa' : 'Crear etapa' }}
            }
          </button>
        </div>
      </form>
    </app-modal>
  `,
})
export class AdminEtapasPage implements OnInit {
  private readonly etapaService = inject(EtapaService);
  private readonly variedadService = inject(VariedadService);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);
  private readonly fb = inject(FormBuilder);

  readonly img = inject(ImagenService);

  readonly etapas = signal<EtapaFenologica[]>([]);
  readonly variedades = signal<VariedadMango[]>([]);
  readonly cargando = signal(true);
  readonly filtroVariedad = signal(0);
  readonly modalAbierto = signal(false);
  readonly editando = signal<EtapaFenologica | null>(null);
  readonly guardando = signal(false);

  readonly form = this.fb.nonNullable.group({
    variedadId: [0, [Validators.required, Validators.min(1)]],
    nombreEtapa: ['', Validators.required],
    faseFisiologica: ['ENERGIA_BALANCE', Validators.required],
    orden: [1, Validators.min(1)],
    diasDuracion: [30, Validators.min(1)],
    descripcion: [''],
    recomendacionesRiego: [''],
    recomendacionesGenerales: [''],
    erroresComunes: [''],
    imagenUrl: [''],
  });

  ngOnInit(): void {
    this.variedadService.listar().subscribe((data) => {
      this.variedades.set(data);
      if (data.length > 0) {
        this.form.patchValue({ variedadId: data[0].id });
      }
    });
    this.cargar();
  }

  invalido(campo: string): boolean {
    const control = this.form.get(campo);
    return !!control && control.invalid && (control.touched || control.dirty);
  }

  cambiarFiltro(variedadId: number): void {
    this.filtroVariedad.set(variedadId);
    this.cargar();
  }

  abrirCrear(): void {
    this.editando.set(null);
    this.form.reset({
      variedadId: this.variedades()[0]?.id ?? 0,
      nombreEtapa: '',
      faseFisiologica: 'ENERGIA_BALANCE',
      orden: 1,
      diasDuracion: 30,
      descripcion: '',
      recomendacionesRiego: '',
      recomendacionesGenerales: '',
      erroresComunes: '',
      imagenUrl: '',
    });
    this.modalAbierto.set(true);
  }

  abrirEditar(etapa: EtapaFenologica): void {
    this.editando.set(etapa);
    this.form.reset({
      variedadId: etapa.variedadId,
      nombreEtapa: etapa.nombreEtapa,
      faseFisiologica: etapa.faseFisiologica,
      orden: etapa.orden ?? 1,
      diasDuracion: etapa.diasDuracion ?? 30,
      descripcion: etapa.descripcion ?? '',
      recomendacionesRiego: etapa.recomendacionesRiego ?? '',
      recomendacionesGenerales: etapa.recomendacionesGenerales ?? '',
      erroresComunes: etapa.erroresComunes ?? '',
      imagenUrl: etapa.imagenUrl ?? '',
    });
    this.modalAbierto.set(true);
  }

  cerrar(): void {
    this.modalAbierto.set(false);
    this.editando.set(null);
  }

  guardar(): void {
    if (this.guardando()) return;

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const v = this.form.getRawValue();
    const request = {
      variedadId: Number(v.variedadId),
      nombreEtapa: v.nombreEtapa.trim(),
      faseFisiologica: v.faseFisiologica as 'ESTRES_NECESARIO' | 'ENERGIA_BALANCE',
      orden: Number(v.orden),
      diasDuracion: Number(v.diasDuracion),
      descripcion: v.descripcion || undefined,
      recomendacionesRiego: v.recomendacionesRiego || undefined,
      recomendacionesGenerales: v.recomendacionesGenerales || undefined,
      erroresComunes: v.erroresComunes || undefined,
      // Cadena vacía = quitar la imagen (el backend distingue null de "").
      imagenUrl: v.imagenUrl.trim(),
    };

    this.guardando.set(true);
    const existente = this.editando();

    const peticion$ = existente
      ? this.etapaService.actualizar(existente.id, request)
      : this.etapaService.crear(request);

    peticion$.subscribe({
      next: () => {
        this.guardando.set(false);
        this.cerrar();
        this.notify.exito(existente ? 'Etapa actualizada.' : 'Etapa creada.');
        this.cargar();
      },
      error: () => this.guardando.set(false),
    });
  }

  async eliminar(etapa: EtapaFenologica): Promise<void> {
    const confirmado = await this.confirm.confirmar({
      titulo: 'Eliminar etapa',
      mensaje: `La etapa "${etapa.nombreEtapa}" se quitará del ciclo de ${etapa.nombreVariedad}.`,
      etiquetaConfirmar: 'Eliminar',
      peligro: true,
    });
    if (!confirmado) return;

    this.etapaService.eliminar(etapa.id).subscribe({
      next: () => {
        this.notify.info('Etapa eliminada.');
        this.cargar();
      },
    });
  }

  private cargar(): void {
    this.cargando.set(true);
    const variedadId = this.filtroVariedad() || undefined;
    this.etapaService.listar(variedadId).subscribe({
      next: (data) => {
        this.etapas.set(data);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }
}
