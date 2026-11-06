import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { VariedadService } from '../../core/services/variedad.service';
import { ImagenService } from '../../core/services/imagen.service';
import { NotificationService } from '../../core/services/notification.service';
import { VariedadMango, VariedadRequest } from '../../core/models/api.models';
import { ImagenComponent } from '../../shared/ui/imagen.component';
import { RatingBarComponent } from '../../shared/ui/rating-bar.component';
import { IconComponent } from '../../shared/ui/icon.component';
import { ModalComponent } from '../../shared/ui/modal.component';
import { ConfirmService } from '../../shared/ui/confirm.service';
import { EmptyStateComponent } from '../../shared/ui/empty-state.component';

/**
 * CRUD de variedades de mango con imagen, datos climáticos y perfil sensorial.
 */
@Component({
  selector: 'app-admin-variedades',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    ImagenComponent,
    RatingBarComponent,
    IconComponent,
    ModalComponent,
    EmptyStateComponent,
  ],
  template: `
    <div class="space-y-5">
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-[11px] font-semibold uppercase tracking-[0.14em] text-brand-700">
            Catálogo botánico
          </p>
          <h1 class="mt-1 font-display text-[26px] font-semibold tracking-tight text-ink-900">
            Variedades
          </h1>
          <p class="mt-1 text-[13px] text-ink-500">
            {{ variedades().length }} variedades con ficha técnica y perfil sensorial.
          </p>
        </div>
        <button type="button" class="btn-primary btn-sm" (click)="abrirCrear()">
          <app-icon name="plus" [tamano]="15" />
          Nueva variedad
        </button>
      </div>

      @if (cargando()) {
        <div class="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
          @for (n of [1, 2, 3]; track n) {
            <div class="card overflow-hidden">
              <div class="skeleton h-40 w-full"></div>
              <div class="space-y-3 p-5">
                <div class="skeleton h-4 w-1/3"></div>
                <div class="skeleton h-3 w-full"></div>
                <div class="skeleton h-3 w-4/5"></div>
              </div>
            </div>
          }
        </div>
      } @else if (variedades().length === 0) {
        <app-empty-state
          titulo="Sin variedades registradas"
          mensaje="Crea la primera variedad para habilitar el catálogo público y las etapas fenológicas."
          icono="mango"
        >
          <button type="button" class="btn-primary mt-2" (click)="abrirCrear()">
            Crear variedad
          </button>
        </app-empty-state>
      } @else {
        <div class="grid gap-5 md:grid-cols-2 xl:grid-cols-3">
          @for (variedad of variedades(); track variedad.id) {
            <article class="card overflow-hidden transition duration-300 hover:shadow-[var(--shadow-lift)]">
              <div class="relative">
                <app-imagen
                  [src]="img.resolver(variedad.imagenPerfil)"
                  [alt]="variedad.nombre"
                  contenedor="h-40 w-full"
                />
                <span
                  class="absolute left-3 top-3 rounded-full bg-white/92 px-2.5 py-1 text-[10px] font-bold uppercase tracking-wider text-brand-800 shadow-sm backdrop-blur"
                >
                  {{ variedad.nombre }}
                </span>
                <span
                  class="absolute right-3 top-3 rounded-full bg-ink-900/70 px-2 py-1 text-[10px] font-semibold text-white backdrop-blur"
                >
                  {{ variedad.totalEtapas }} etapas
                </span>
              </div>

              <div class="p-5">
                <p class="flex items-center gap-1 text-[10px] font-semibold uppercase tracking-wider text-ink-400">
                  <app-icon name="map-pin" [tamano]="10" />
                  {{ variedad.origen ?? 'Origen no registrado' }}
                </p>
                <p class="mt-2 line-clamp-2 min-h-[2.4rem] text-[12px] leading-relaxed text-ink-500">
                  {{ variedad.descripcion ?? 'Sin descripción.' }}
                </p>

                <div class="mt-4 space-y-1.5 border-t border-ink-100 pt-3">
                  <app-rating-bar etiqueta="Dulzor" [valor]="variedad.dulzor" />
                  <app-rating-bar etiqueta="Acidez" [valor]="variedad.acidez" color="amber" />
                  <app-rating-bar etiqueta="Fibra" [valor]="variedad.fibra" />
                  <app-rating-bar etiqueta="Aroma" [valor]="variedad.aroma" color="amber" />
                </div>

                <div class="mt-3 flex items-center justify-end gap-1 border-t border-ink-100 pt-3">
                  <button
                    type="button"
                    class="inline-flex items-center gap-1 rounded-lg px-2 py-1.5 text-[11px] font-semibold text-ink-500 transition hover:bg-brand-50 hover:text-brand-700"
                    (click)="abrirEditar(variedad)"
                  >
                    <app-icon name="edit" [tamano]="12" />
                    Editar
                  </button>
                  <button
                    type="button"
                    class="inline-flex items-center gap-1 rounded-lg px-2 py-1.5 text-[11px] font-semibold text-ink-500 transition hover:bg-danger-50 hover:text-danger-700"
                    (click)="eliminar(variedad)"
                  >
                    <app-icon name="trash" [tamano]="12" />
                    Eliminar
                  </button>
                </div>
              </div>
            </article>
          }
        </div>
      }
    </div>

    <!-- Modal -->
    <app-modal
      [abierto]="modalAbierto()"
      [titulo]="editando() ? 'Editar variedad' : 'Nueva variedad'"
      subtitulo="Ficha técnica, origen y perfil sensorial de la variedad."
      ancho="lg"
      (cerrar)="cerrarModal()"
    >
      <form class="space-y-5" [formGroup]="form" (ngSubmit)="guardar()" novalidate>
        <div class="flex items-center gap-4 rounded-xl border border-ink-200/70 bg-ink-50/50 p-4">
          <app-imagen
            [src]="img.resolver(form.controls.imagenPerfil.value)"
            alt="Vista previa"
            contenedor="h-20 w-20 shrink-0 rounded-lg"
            [zoom]="false"
          />
          <div class="min-w-0 flex-1">
            <label for="imagenPerfil" class="label">URL de la imagen</label>
            <input
              id="imagenPerfil"
              type="text"
              class="field"
              formControlName="imagenPerfil"
              placeholder="/img/variedades/kent.jpg"
            />
          </div>
        </div>

        <div class="grid gap-4 sm:grid-cols-2">
          <div>
            <label for="nombre" class="label">Nombre *</label>
            <input
              id="nombre"
              type="text"
              class="field"
              [class.field-invalid]="invalido('nombre')"
              formControlName="nombre"
              placeholder="Ej. Kent"
            />
            @if (invalido('nombre')) {
              <p class="hint-error">
                <app-icon name="alert" [tamano]="12" />
                El nombre es obligatorio.
              </p>
            }
          </div>

          <div>
            <label for="temporada" class="label">Temporada de cosecha</label>
            <input
              id="temporada"
              type="text"
              class="field"
              formControlName="temporada"
              placeholder="Diciembre - Febrero"
            />
          </div>

          <div class="sm:col-span-2">
            <label for="origen" class="label">Origen</label>
            <input
              id="origen"
              type="text"
              class="field"
              formControlName="origen"
              placeholder="Florida, Estados Unidos"
            />
          </div>

          <div class="sm:col-span-2">
            <label for="descripcion" class="label">Descripción</label>
            <textarea
              id="descripcion"
              rows="3"
              class="field resize-none"
              formControlName="descripcion"
              placeholder="Características organolépticas y comerciales..."
            ></textarea>
          </div>

          <div class="sm:col-span-2">
            <label for="caracteristicasClimaticas" class="label">
              Características climáticas
            </label>
            <textarea
              id="caracteristicasClimaticas"
              rows="2"
              class="field resize-none"
              formControlName="caracteristicasClimaticas"
              placeholder="Rango de temperatura, altitud y humedad recomendados..."
            ></textarea>
          </div>
        </div>

        <div class="rounded-xl border border-ink-200/70 p-4">
          <p class="flex items-center gap-2 text-[10px] font-bold uppercase tracking-[0.12em] text-ink-500">
            <app-icon name="sparkles" [tamano]="13" class="text-brand-600" />
            Perfil sensorial (1 a 5)
          </p>
          <div class="mt-3 grid gap-3 sm:grid-cols-2">
            @for (campo of camposSensoriales; track campo.clave) {
              <div class="flex items-center gap-3">
                <label [for]="campo.clave" class="w-16 shrink-0 text-[12px] font-medium text-ink-600">
                  {{ campo.etiqueta }}
                </label>
                <input
                  [id]="campo.clave"
                  type="range"
                  min="1"
                  max="5"
                  step="1"
                  class="h-1.5 flex-1 cursor-pointer appearance-none rounded-full bg-ink-200 accent-brand-700"
                  [formControlName]="campo.clave"
                />
                <span
                  class="flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-brand-50 text-[12px] font-bold tabular-nums text-brand-800"
                >
                  {{ form.controls[campo.clave].value }}
                </span>
              </div>
            }
          </div>
        </div>

        <div class="modal-actions">
          <button type="button" class="btn-secondary" (click)="cerrarModal()">Cancelar</button>
          <button type="submit" class="btn-primary" [disabled]="guardando()">
            @if (guardando()) {
              <span class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"></span>
              Guardando...
            } @else {
              {{ editando() ? 'Actualizar variedad' : 'Crear variedad' }}
            }
          </button>
        </div>
      </form>
    </app-modal>
  `,
})
export class AdminVariedadesPage implements OnInit {
  private readonly variedadService = inject(VariedadService);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);
  private readonly fb = inject(FormBuilder);

  readonly img = inject(ImagenService);

  readonly variedades = signal<VariedadMango[]>([]);
  readonly cargando = signal(true);
  readonly modalAbierto = signal(false);
  readonly editando = signal<VariedadMango | null>(null);
  readonly guardando = signal(false);

  readonly camposSensoriales = [
    { clave: 'dulzor', etiqueta: 'Dulzor' },
    { clave: 'acidez', etiqueta: 'Acidez' },
    { clave: 'fibra', etiqueta: 'Fibra' },
    { clave: 'aroma', etiqueta: 'Aroma' },
  ] as const;

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    descripcion: [''],
    imagenPerfil: [''],
    caracteristicasClimaticas: [''],
    origen: [''],
    temporada: [''],
    dulzor: [3, [Validators.min(1), Validators.max(5)]],
    acidez: [3, [Validators.min(1), Validators.max(5)]],
    fibra: [3, [Validators.min(1), Validators.max(5)]],
    aroma: [3, [Validators.min(1), Validators.max(5)]],
  });

  ngOnInit(): void {
    this.cargar();
  }

  invalido(campo: string): boolean {
    const control = this.form.get(campo);
    return !!control && control.invalid && (control.touched || control.dirty);
  }

  abrirCrear(): void {
    this.editando.set(null);
    this.form.reset({
      nombre: '',
      descripcion: '',
      imagenPerfil: '',
      caracteristicasClimaticas: '',
      origen: '',
      temporada: '',
      dulzor: 3,
      acidez: 3,
      fibra: 3,
      aroma: 3,
    });
    this.modalAbierto.set(true);
  }

  abrirEditar(variedad: VariedadMango): void {
    this.editando.set(variedad);
    this.form.reset({
      nombre: variedad.nombre,
      descripcion: variedad.descripcion ?? '',
      imagenPerfil: variedad.imagenPerfil ?? '',
      caracteristicasClimaticas: variedad.caracteristicasClimaticas ?? '',
      origen: variedad.origen ?? '',
      temporada: variedad.temporada ?? '',
      dulzor: variedad.dulzor ?? 3,
      acidez: variedad.acidez ?? 3,
      fibra: variedad.fibra ?? 3,
      aroma: variedad.aroma ?? 3,
    });
    this.modalAbierto.set(true);
  }

  cerrarModal(): void {
    this.modalAbierto.set(false);
    this.editando.set(null);
  }

  guardar(): void {
    if (this.guardando()) return;

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.notify.error('Revisa los campos obligatorios antes de guardar.');
      return;
    }

    const v = this.form.getRawValue();
    const request: VariedadRequest = {
      nombre: v.nombre.trim(),
      descripcion: v.descripcion || undefined,
      imagenPerfil: v.imagenPerfil || undefined,
      caracteristicasClimaticas: v.caracteristicasClimaticas || undefined,
      origen: v.origen || undefined,
      temporada: v.temporada || undefined,
      dulzor: Number(v.dulzor),
      acidez: Number(v.acidez),
      fibra: Number(v.fibra),
      aroma: Number(v.aroma),
    };

    this.guardando.set(true);
    const existente = this.editando();

    const peticion$ = existente
      ? this.variedadService.actualizar(existente.id, request)
      : this.variedadService.crear(request);

    peticion$.subscribe({
      next: () => {
        this.guardando.set(false);
        this.cerrarModal();
        this.notify.exito(existente ? 'Variedad actualizada.' : 'Variedad creada.');
        this.cargar();
      },
      error: () => this.guardando.set(false),
    });
  }

  async eliminar(variedad: VariedadMango): Promise<void> {
    const confirmado = await this.confirm.confirmar({
      titulo: 'Eliminar variedad',
      mensaje: `"${variedad.nombre}" y su ficha dejarán de estar disponibles. Las etapas asociadas pueden verse afectadas.`,
      etiquetaConfirmar: 'Eliminar',
      peligro: true,
    });
    if (!confirmado) return;

    this.variedadService.eliminar(variedad.id).subscribe({
      next: () => {
        this.notify.info('Variedad eliminada.');
        this.cargar();
      },
    });
  }

  private cargar(): void {
    this.cargando.set(true);
    this.variedadService.listar().subscribe({
      next: (data) => {
        this.variedades.set(data);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }
}
