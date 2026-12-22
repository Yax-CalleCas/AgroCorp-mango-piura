import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { ProductoService } from '../../core/services/producto.service';
import { CatalogoService } from '../../core/services/producto.service';
import { ImagenService } from '../../core/services/imagen.service';
import { AuthService } from '../../core/services/auth.service';
import { NotificationService } from '../../core/services/notification.service';
import {
  CategoriaInsumo,
  PlagaEnfermedad,
  PresentacionRequest,
  ProductoQuimico,
  ProductoRequest,
} from '../../core/models/api.models';
import { SolesPipe } from '../../shared/pipes/formato.pipes';
import { ImagenComponent } from '../../shared/ui/imagen.component';
import { SubirImagenComponent } from '../../shared/ui/subir-imagen.component';
import { EmptyStateComponent } from '../../shared/ui/empty-state.component';
import { IconComponent } from '../../shared/ui/icon.component';
import { ModalComponent } from '../../shared/ui/modal.component';
import { ConfirmService } from '../../shared/ui/confirm.service';

/**
 * CRUD de insumos del panel admin: catálogo, stock y vínculo fitosanitario.
 */
@Component({
  selector: 'app-admin-insumos',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    SolesPipe,
    ImagenComponent,
    SubirImagenComponent,
    EmptyStateComponent,
    IconComponent,
    ModalComponent,
  ],
  template: `
    <div class="space-y-5">
      <!-- Encabezado -->
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <p class="text-[11px] font-semibold uppercase tracking-[0.14em] text-brand-700">
            Inventario
          </p>
          <h1 class="mt-1 font-display text-[26px] font-semibold tracking-tight text-ink-900">
            Insumos
          </h1>
          <p class="mt-1 text-[13px] text-ink-500">
            {{ productos().length }} productos en el catálogo ·
            <span class="font-semibold text-warn-700">{{ stockBajo() }}</span> con stock bajo
          </p>
        </div>
        <div class="flex flex-wrap items-center gap-2">
          <div class="relative">
            <app-icon
              name="search"
              [tamano]="15"
              class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-ink-400"
            />
            <input
              type="search"
              class="field !min-h-0 !w-52 !py-2 pl-9 text-[12px]"
              placeholder="Buscar producto..."
              [value]="busqueda()"
              (input)="busqueda.set($any($event.target).value)"
              aria-label="Buscar producto"
            />
          </div>
          @if (esAdmin()) {
            <button type="button" class="btn-primary btn-sm" (click)="abrirCrear()">
              <app-icon name="plus" [tamano]="15" />
              Nuevo insumo
            </button>
          } @else {
            <span class="badge-neutral">Edición técnica · AGRÓNOMO</span>
          }
        </div>
      </div>

      @if (!esAdmin()) {
        <div class="rounded-xl border border-brand-200 bg-brand-50/60 px-4 py-3 text-[12px] text-brand-900">
          Tu rol edita datos técnicos, regulación y documentos del insumo. El precio, el stock y
          las presentaciones comerciales son exclusivos de un ADMIN.
        </div>
      }

      @if (cargando()) {
        <div class="table-wrap p-5">
          <div class="space-y-3">
            @for (n of [1, 2, 3, 4, 5]; track n) {
              <div class="skeleton h-12 w-full"></div>
            }
          </div>
        </div>
      } @else if (productos().length === 0) {
        <app-empty-state
          titulo="Catálogo vacío"
          mensaje="Registra el primer insumo para comenzar a operar el catálogo."
          icono="flask"
        >
          @if (esAdmin()) {
            <button type="button" class="btn-primary mt-2" (click)="abrirCrear()">
              Crear insumo
            </button>
          }
        </app-empty-state>
      } @else {
        <div class="table-wrap">
          <div class="overflow-x-auto">
            <table class="data-table min-w-[860px]">
              <thead>
                <tr>
                  <th>Producto</th>
                  <th>Categoría</th>
                  <th>Precio</th>
                  <th>Stock</th>
                  <th>Fase ideal</th>
                  <th class="!text-right">Acciones</th>
                </tr>
              </thead>
              <tbody>
                @for (producto of filtrados(); track producto.id) {
                  <tr>
                    <td>
                      <div class="flex items-center gap-3">
                        <app-imagen
                          [src]="img.resolver(producto.imagenUrl)"
                          [alt]="producto.nombre"
                          contenedor="h-10 w-10 shrink-0 rounded-lg"
                          [zoom]="false"
                        />
                        <div class="min-w-0">
                          <p class="truncate text-[12px] font-semibold text-ink-900">
                            {{ producto.nombre }}
                          </p>
                          <p class="truncate text-[11px] text-ink-400">
                            {{ producto.composicion ?? producto.presentacion ?? 'Sin detalle' }}
                          </p>
                        </div>
                      </div>
                    </td>
                    <td>
                      <span class="badge-neutral">{{ etiquetaCategoria(producto.categoria) }}</span>
                    </td>
                    <td class="whitespace-nowrap text-[12px] font-semibold tabular-nums text-ink-900">
                      {{ producto.precio | soles }}
                    </td>
                    <td>
                      <span
                        class="inline-flex items-center gap-1.5 text-[12px] tabular-nums"
                        [class]="
                          producto.stock === 0
                            ? 'font-semibold text-danger-700'
                            : producto.stock <= 10
                              ? 'font-semibold text-warn-700'
                              : 'text-ink-700'
                        "
                      >
                        <span
                          class="h-1.5 w-1.5 rounded-full"
                          [class]="
                            producto.stock === 0
                              ? 'bg-danger-500'
                              : producto.stock <= 10
                                ? 'bg-warn-500'
                                : 'bg-brand-500'
                          "
                        ></span>
                        {{ producto.stock }} {{ producto.unidadMedida ?? '' }}
                      </span>
                    </td>
                    <td class="text-[11px] text-ink-500">
                      {{ etiquetaFase(producto.etapaFisiologicaIdeal) }}
                    </td>
                    <td class="text-right">
                      <div class="flex items-center justify-end gap-1">
                        <button
                          type="button"
                          class="rounded-lg p-1.5 text-ink-400 transition hover:bg-brand-50 hover:text-brand-700"
                          (click)="abrirEditar(producto)"
                          aria-label="Editar producto"
                        >
                          <app-icon name="edit" [tamano]="14" />
                        </button>
                        <button
                          type="button"
                          class="rounded-lg p-1.5 text-ink-400 transition hover:bg-danger-50 hover:text-danger-700"
                          (click)="eliminar(producto)"
                          aria-label="Eliminar producto"
                        >
                          <app-icon name="trash" [tamano]="14" />
                        </button>
                      </div>
                    </td>
                  </tr>
                } @empty {
                  <tr>
                    <td colspan="6" class="!py-12 text-center text-[12px] text-ink-400">
                      No hay insumos que coincidan con la búsqueda.
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </div>
      }
    </div>

    <!-- Modal -->
    <app-modal
      [abierto]="modalAbierto()"
      [titulo]="editando() ? 'Editar insumo' : 'Nuevo insumo'"
      subtitulo="Completa los datos técnicos. Los campos con * son obligatorios."
      ancho="xl"
      (cerrar)="cerrarModal()"
    >
      <form class="space-y-5" [formGroup]="form" (ngSubmit)="guardar()" novalidate>
        @if (!esAdmin()) {
          <div class="rounded-xl border border-warn-200 bg-warn-50/70 px-4 py-3 text-[12px] text-warn-900">
            Editas el insumo como AGRÓNOMO. Precio, stock y presentaciones se envían sin cambios;
            solo un ADMIN puede modificarlos.
          </div>
        }

        <!-- Imagen -->
        <div>
          <span class="label">Imagen del insumo</span>
          <app-subir-imagen
            carpeta="productos"
            etiqueta="el insumo"
            marcador="/img/productos/mi-producto.jpg"
            [valor]="form.controls.imagenUrl.value"
            (valorCambiado)="form.controls.imagenUrl.setValue($event ?? '')"
          />
        </div>

        <div class="grid gap-4 sm:grid-cols-2">
          <div class="sm:col-span-2">
            <label for="nombre" class="label">Nombre del producto *</label>
            <input
              id="nombre"
              type="text"
              class="field"
              [class.field-invalid]="invalido('nombre')"
              formControlName="nombre"
              placeholder="Ej. Sulfato de potasio"
            />
            @if (invalido('nombre')) {
              <p class="hint-error">
                <app-icon name="alert" [tamano]="12" />
                El nombre es obligatorio.
              </p>
            }
          </div>

          <div>
            <label for="categoria" class="label">Categoría</label>
            <select id="categoria" class="field" formControlName="categoria">
              <option value="">Sin categoría</option>
              @for (cat of categorias; track cat) {
                <option [value]="cat">{{ etiquetaCategoria(cat) }}</option>
              }
            </select>
          </div>

          <div>
            <label for="tipo" class="label">Tipo</label>
            <input
              id="tipo"
              type="text"
              class="field"
              formControlName="tipo"
              placeholder="FUNGICIDA, FERTILIZANTE..."
            />
          </div>

          <div>
            <label for="composicion" class="label">Composición</label>
            <input
              id="composicion"
              type="text"
              class="field"
              formControlName="composicion"
              placeholder="N 13% - K2O 46%"
            />
          </div>

          <div>
            <label for="presentacion" class="label">Presentación</label>
            <input
              id="presentacion"
              type="text"
              class="field"
              formControlName="presentacion"
              placeholder="Saco 25 kg"
            />
          </div>

          <div>
            <label for="unidadMedida" class="label">Unidad de medida</label>
            <select id="unidadMedida" class="field" formControlName="unidadMedida">
              <option value="">Sin unidad</option>
              @for (u of unidades; track u) {
                <option [value]="u">{{ u }}</option>
              }
            </select>
          </div>

          <div>
            <label for="dosisRecomendada" class="label">Dosis recomendada</label>
            <input
              id="dosisRecomendada"
              type="text"
              class="field"
              formControlName="dosisRecomendada"
              placeholder="2.5 g/L de agua"
            />
          </div>

          <div>
            <label for="etapaFisiologicaIdeal" class="label">Fase fisiológica ideal</label>
            <select
              id="etapaFisiologicaIdeal"
              class="field"
              formControlName="etapaFisiologicaIdeal"
            >
              <option value="">Sin definir</option>
              <option value="ESTRES_NECESARIO">Estrés necesario</option>
              <option value="ENERGIA_BALANCE">Energía / balance</option>
            </select>
          </div>

          <div>
            <label for="precio" class="label">Precio (S/) *</label>
            <input
              id="precio"
              type="number"
              step="0.01"
              min="0"
              class="field tabular-nums"
              [class.field-invalid]="invalido('precio')"
              [class.bg-ink-50]="!esAdmin()"
              [readOnly]="!esAdmin()"
              formControlName="precio"
            />
            @if (invalido('precio')) {
              <p class="hint-error">
                <app-icon name="alert" [tamano]="12" />
                Ingresa un precio válido (≥ 0).
              </p>
            } @else if (!esAdmin()) {
              <p class="hint">Solo ADMIN puede cambiar el precio.</p>
            }
          </div>

          <div>
            <label for="stock" class="label">Stock *</label>
            <input
              id="stock"
              type="number"
              min="0"
              step="0.001"
              class="field tabular-nums"
              [class.field-invalid]="invalido('stock')"
              [class.bg-ink-50]="!esAdmin()"
              [readOnly]="!esAdmin()"
              formControlName="stock"
            />
            @if (invalido('stock')) {
              <p class="hint-error">
                <app-icon name="alert" [tamano]="12" />
                El stock debe ser un número ≥ 0.
              </p>
            } @else if (!esAdmin()) {
              <p class="hint">Solo ADMIN puede cambiar el stock.</p>
            }
          </div>

          <fieldset class="sm:col-span-2" [disabled]="!esAdmin()" [class.opacity-60]="!esAdmin()">
            <div class="flex flex-wrap items-center justify-between gap-2">
              <span class="label !mb-0">Presentaciones comerciales</span>
              <div class="flex flex-wrap gap-2">
                <button
                  type="button"
                  class="btn-secondary btn-sm"
                  [disabled]="!esAdmin() || !editando()"
                  [attr.title]="
                    !esAdmin()
                      ? 'Solo ADMIN puede gestionar las presentaciones comerciales'
                      : editando()
                        ? 'Genera sacos o bolsas, frascos o bidones, sobres según la categoría'
                        : 'Guarda el insumo para generar sus presentaciones'
                  "
                  (click)="generarPresentaciones()"
                >
                  <app-icon name="sparkles" [tamano]="13" />
                  Generar sugeridas
                </button>
                <button
                  type="button"
                  class="btn-secondary btn-sm"
                  [disabled]="!esAdmin()"
                  (click)="agregarPresentacion()"
                >
                  <app-icon name="plus" [tamano]="13" />
                  Añadir
                </button>
              </div>
            </div>
            <p class="hint mt-1">
              Cada formato indica cuántas unidades base
              ({{ form.controls.unidadMedida.value || 'kg / L' }}) contiene y su precio de venta.
              @if (!esAdmin()) {
                Solo ADMIN puede modificarlos.
              }
            </p>

            @if (presentaciones().length > 0) {
              <div
                class="mt-2 grid grid-cols-12 gap-2 px-1 text-[10px] font-semibold uppercase tracking-wider text-ink-400"
              >
                <span class="col-span-5">Formato</span>
                <span class="col-span-2">Contiene</span>
                <span class="col-span-3">Precio S/</span>
                <span class="col-span-2"></span>
              </div>
            }

            <div class="mt-1 space-y-2">
              @for (p of presentaciones(); track $index) {
                <div class="grid grid-cols-12 items-center gap-2">
                  <input
                    class="field col-span-5"
                    type="text"
                    placeholder="Saco 50 kg"
                    [value]="p.nombre"
                    [attr.aria-label]="'Nombre de la presentación ' + ($index + 1)"
                    (input)="cambiarPresentacion($index, 'nombre', $any($event.target).value)"
                  />
                  <input
                    class="field col-span-2 tabular-nums"
                    type="number"
                    min="0.001"
                    step="0.001"
                    [value]="p.factorBase"
                    [attr.aria-label]="'Unidades base ' + ($index + 1)"
                    (input)="cambiarPresentacion($index, 'factorBase', +$any($event.target).value)"
                  />
                  <input
                    class="field col-span-3 tabular-nums"
                    type="number"
                    min="0"
                    step="0.01"
                    [value]="p.precio"
                    [attr.aria-label]="'Precio ' + ($index + 1)"
                    (input)="cambiarPresentacion($index, 'precio', +$any($event.target).value)"
                  />
                  <button
                    type="button"
                    class="col-span-2 flex h-10 items-center justify-center gap-1 rounded-lg text-[11px] font-semibold text-danger-700 transition hover:bg-danger-50"
                    (click)="quitarPresentacion($index)"
                  >
                    <app-icon name="trash" [tamano]="13" />
                    Quitar
                  </button>
                </div>
              } @empty {
                <p class="rounded-lg border border-dashed border-ink-200 px-3 py-3 text-center text-[11px] text-ink-400">
                  Sin formatos registrados. Se usará la presentación heredada del insumo.
                </p>
              }
            </div>
          </fieldset>

          <div class="sm:col-span-2">
            <label for="descripcion" class="label">Descripción</label>
            <textarea
              id="descripcion"
              rows="3"
              class="field resize-none"
              formControlName="descripcion"
              placeholder="Uso, beneficios y precauciones del producto..."
            ></textarea>
          </div>

          <!-- Bloque 4: ficha técnica y datos regulatorios -->
          <div class="sm:col-span-2 border-t border-ink-100 pt-4">
            <p class="text-[11px] font-semibold uppercase tracking-[0.12em] text-ink-500">
              Ficha técnica y datos regulatorios
            </p>
          </div>

          <div>
            <label for="ingredienteActivo" class="label">Ingrediente activo</label>
            <input
              id="ingredienteActivo"
              type="text"
              class="field"
              maxlength="150"
              formControlName="ingredienteActivo"
              placeholder="Ej. Imidacloprid"
            />
          </div>

          <div>
            <label for="registroSenasa" class="label">Registro SENASA</label>
            <input
              id="registroSenasa"
              type="text"
              class="field"
              maxlength="60"
              formControlName="registroSenasa"
              placeholder="Número de registro autorizado"
            />
          </div>

          <div>
            <label for="categoriaToxica" class="label">Categoría tóxica</label>
            <input
              id="categoriaToxica"
              type="text"
              class="field"
              maxlength="20"
              formControlName="categoriaToxica"
              placeholder="Ej. II, III, IV"
            />
          </div>

          <div>
            <label for="periodoCarenciaDias" class="label">Periodo de carencia (días)</label>
            <input
              id="periodoCarenciaDias"
              type="number"
              min="0"
              max="365"
              step="1"
              class="field tabular-nums"
              [class.field-invalid]="invalido('periodoCarenciaDias')"
              formControlName="periodoCarenciaDias"
              placeholder="Ej. 7"
            />
            @if (invalido('periodoCarenciaDias')) {
              <p class="hint-error">
                <app-icon name="alert" [tamano]="12" />
                Ingresa un número entero entre 0 y 365.
              </p>
            }
          </div>

          <div class="sm:col-span-2">
            <label for="tipoAplicacion" class="label">Tipo de aplicación</label>
            <input
              id="tipoAplicacion"
              type="text"
              class="field"
              maxlength="40"
              formControlName="tipoAplicacion"
              placeholder="FOLIAR, EDÁFICA, FERTIRRIEGO..."
            />
            <p class="hint">Se guarda en mayúsculas y también funciona como filtro del catálogo.</p>
          </div>

          <div>
            <span class="label">Ficha técnica (PDF)</span>
            <app-subir-imagen
              carpeta="documentos"
              etiqueta="la ficha técnica"
              marcador="/img/documentos/ficha-tecnica.pdf"
              [valor]="form.controls.fichaTecnicaUrl.value"
              (valorCambiado)="form.controls.fichaTecnicaUrl.setValue($event ?? '')"
            />
          </div>

          <div>
            <span class="label">Hoja de seguridad (PDF)</span>
            <app-subir-imagen
              carpeta="documentos"
              etiqueta="la hoja de seguridad"
              marcador="/img/documentos/hoja-seguridad.pdf"
              [valor]="form.controls.hojaSeguridadUrl.value"
              (valorCambiado)="form.controls.hojaSeguridadUrl.setValue($event ?? '')"
            />
          </div>

          <div class="sm:col-span-2">
            <label class="label">Plagas que controla</label>
            <div
              class="max-h-40 overflow-y-auto rounded-xl border border-ink-200 bg-white p-2.5"
            >
              @for (plaga of plagas(); track plaga.id) {
                <label
                  class="flex cursor-pointer items-center gap-2.5 rounded-lg px-2 py-1.5 text-[12px] text-ink-700 transition hover:bg-ink-50"
                >
                  <input
                    type="checkbox"
                    class="h-4 w-4 rounded border-ink-300 text-brand-700 focus:ring-brand-500"
                    [checked]="plagaSeleccionada(plaga.id)"
                    (change)="alternarPlaga(plaga.id, $any($event.target).checked)"
                  />
                  {{ plaga.nombre }}
                  @if (plaga.tipo) {
                    <span class="text-[10px] text-ink-400">· {{ plaga.tipo }}</span>
                  }
                </label>
              } @empty {
                <p class="px-2 py-3 text-center text-[11px] text-ink-400">
                  No hay plagas registradas.
                </p>
              }
            </div>
          </div>
        </div>

        <div class="modal-actions">
          <button type="button" class="btn-secondary" (click)="cerrarModal()">Cancelar</button>
          <button type="submit" class="btn-primary" [disabled]="guardando()">
            @if (guardando()) {
              <span class="h-4 w-4 animate-spin rounded-full border-2 border-white/30 border-t-white"></span>
              Guardando...
            } @else {
              {{ editando() ? 'Actualizar insumo' : 'Crear insumo' }}
            }
          </button>
        </div>
      </form>
    </app-modal>
  `,
})
export class AdminInsumosPage implements OnInit {
  private readonly productoService = inject(ProductoService);
  private readonly catalogoService = inject(CatalogoService);
  private readonly auth = inject(AuthService);
  private readonly notify = inject(NotificationService);
  private readonly confirm = inject(ConfirmService);
  private readonly fb = inject(FormBuilder);

  readonly img = inject(ImagenService);

  /** S3: solo ADMIN crea insumos y modifica precio, stock y presentaciones. */
  readonly esAdmin = this.auth.esAdmin;

  readonly productos = signal<ProductoQuimico[]>([]);
  readonly plagas = signal<PlagaEnfermedad[]>([]);
  readonly cargando = signal(true);
  readonly busqueda = signal('');
  readonly modalAbierto = signal(false);
  readonly editando = signal<ProductoQuimico | null>(null);
  readonly guardando = signal(false);
  readonly presentaciones = signal<PresentacionRequest[]>([]);
  readonly generandoPresentaciones = signal(false);

  readonly categorias: CategoriaInsumo[] = [
    'NITROGENADO',
    'POTASICO',
    'FOSFORADO',
    'FOLIAR',
    'MICRONUTRIENTE',
    'FUNGICIDA',
    'INSECTICIDA',
    'HERBICIDA',
    'OTRO',
  ];
  readonly unidades = ['KG', 'TM', 'L', 'ML', 'UNIDAD'];

  readonly stockBajo = computed(() => this.productos().filter((p) => p.stock <= 10).length);

  readonly form = this.fb.nonNullable.group({
    nombre: ['', Validators.required],
    tipo: [''],
    categoria: [''],
    composicion: [''],
    presentacion: [''],
    unidadMedida: [''],
    dosisRecomendada: [''],
    etapaFisiologicaIdeal: [''],
    descripcion: [''],
    precio: [0, [Validators.required, Validators.min(0)]],
    stock: [0, [Validators.required, Validators.min(0)]],
    imagenUrl: [''],
    ingredienteActivo: ['', [Validators.maxLength(150)]],
    registroSenasa: ['', [Validators.maxLength(60)]],
    categoriaToxica: ['', [Validators.maxLength(20)]],
    periodoCarenciaDias: [null as number | null, [Validators.min(0), Validators.max(365)]],
    fichaTecnicaUrl: [''],
    hojaSeguridadUrl: [''],
    tipoAplicacion: ['', [Validators.maxLength(40)]],
    plagasIds: [[] as number[]],
  });

  readonly filtrados = computed(() => {
    const texto = this.busqueda().trim().toLowerCase();
    if (!texto) return this.productos();
    return this.productos().filter(
      (p) =>
        p.nombre.toLowerCase().includes(texto) ||
        (p.composicion ?? '').toLowerCase().includes(texto),
    );
  });

  ngOnInit(): void {
    this.cargar();
    this.catalogoService.listarPlagas().subscribe((data) => this.plagas.set(data));
  }

  invalido(campo: string): boolean {
    const control = this.form.get(campo);
    return !!control && control.invalid && (control.touched || control.dirty);
  }

  plagaSeleccionada(id: number): boolean {
    return this.form.controls.plagasIds.value.includes(id);
  }

  alternarPlaga(id: number, marcada: boolean): void {
    const actuales = this.form.controls.plagasIds.value;
    this.form.controls.plagasIds.setValue(
      marcada ? [...new Set([...actuales, id])] : actuales.filter((p) => p !== id),
    );
  }

  abrirCrear(): void {
    if (!this.esAdmin()) return;
    this.editando.set(null);
    this.form.reset({
      nombre: '',
      tipo: '',
      categoria: '',
      composicion: '',
      presentacion: '',
      unidadMedida: '',
      dosisRecomendada: '',
      etapaFisiologicaIdeal: '',
      descripcion: '',
      precio: 0,
      stock: 0,
      imagenUrl: '',
      ingredienteActivo: '',
      registroSenasa: '',
      categoriaToxica: '',
      periodoCarenciaDias: null,
      fichaTecnicaUrl: '',
      hojaSeguridadUrl: '',
      tipoAplicacion: '',
      plagasIds: [],
    });
    this.modalAbierto.set(true);
    this.presentaciones.set([]);
  }

  abrirEditar(producto: ProductoQuimico): void {
    this.editando.set(producto);
    this.presentaciones.set(
      (producto.presentaciones ?? []).map((presentacion, indice) => ({
        nombre: presentacion.nombre,
        factorBase: presentacion.factorBase,
        precio: presentacion.precio,
        orden: indice + 1,
      })),
    );
    this.form.reset({
      nombre: producto.nombre,
      tipo: producto.tipo ?? '',
      categoria: producto.categoria ?? '',
      composicion: producto.composicion ?? '',
      presentacion: producto.presentacion ?? '',
      unidadMedida: producto.unidadMedida ?? '',
      dosisRecomendada: producto.dosisRecomendada ?? '',
      etapaFisiologicaIdeal: producto.etapaFisiologicaIdeal ?? '',
      descripcion: producto.descripcion ?? '',
      precio: producto.precio,
      stock: producto.stock,
      imagenUrl: producto.imagenUrl ?? '',
      ingredienteActivo: producto.ingredienteActivo ?? '',
      registroSenasa: producto.registroSenasa ?? '',
      categoriaToxica: producto.categoriaToxica ?? '',
      periodoCarenciaDias: producto.periodoCarenciaDias ?? null,
      fichaTecnicaUrl: producto.fichaTecnicaUrl ?? '',
      hojaSeguridadUrl: producto.hojaSeguridadUrl ?? '',
      tipoAplicacion: producto.tipoAplicacion ?? '',
      plagasIds: producto.plagasIds,
    });
    this.modalAbierto.set(true);
  }

  cerrarModal(): void {
    this.modalAbierto.set(false);
    this.editando.set(null);
    this.presentaciones.set([]);
  }

  agregarPresentacion(): void {
    this.presentaciones.update((lista) => [
      ...lista,
      { nombre: '', factorBase: 1, precio: Number(this.form.controls.precio.value) || 0 },
    ]);
  }

  quitarPresentacion(indice: number): void {
    this.presentaciones.update((lista) => lista.filter((_, i) => i !== indice));
  }

  cambiarPresentacion(
    indice: number,
    campo: keyof PresentacionRequest,
    valor: string | number,
  ): void {
    this.presentaciones.update((lista) =>
      lista.map((presentacion, i) =>
        i === indice ? { ...presentacion, [campo]: valor } : presentacion,
      ),
    );
  }

  /**
   * Pide al backend los formatos sugeridos para el grupo del insumo
   * (sacos y bolsas, frascos y bidones, sobres) con precio proporcional.
   */
  generarPresentaciones(): void {
    const producto = this.editando();
    if (!producto || this.generandoPresentaciones()) {
      return;
    }
    this.generandoPresentaciones.set(true);
    this.productoService.presentacionesSugeridas(producto.id).subscribe({
      next: (sugeridas) => {
        this.presentaciones.set(
          sugeridas.map((presentacion, indice) => ({
            nombre: presentacion.nombre,
            factorBase: presentacion.factorBase,
            precio: presentacion.precio,
            orden: indice + 1,
          })),
        );
        this.generandoPresentaciones.set(false);
        this.notify.info('Presentaciones sugeridas cargadas. Revísalas y guarda.');
      },
      error: () => {
        this.generandoPresentaciones.set(false);
        this.notify.error('No se pudieron generar las presentaciones.');
      },
    });
  }

  guardar(): void {
    if (this.guardando()) return;

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.notify.error('Revisa los campos obligatorios antes de guardar.');
      return;
    }

    const valores = this.form.getRawValue();
    const existente = this.editando();
    const esAdmin = this.esAdmin();

    // S3: un AGRONOMO nunca crea ni altera datos comerciales.
    if (!existente && !esAdmin) {
      this.notify.error('Solo un administrador puede crear insumos con precio y stock.');
      return;
    }

    const carencia = valores.periodoCarenciaDias;
    const request: ProductoRequest = {
      nombre: valores.nombre.trim(),
      tipo: valores.tipo || undefined,
      categoria: (valores.categoria || undefined) as CategoriaInsumo | undefined,
      composicion: valores.composicion || undefined,
      presentacion: valores.presentacion || undefined,
      unidadMedida: valores.unidadMedida || undefined,
      dosisRecomendada: valores.dosisRecomendada || undefined,
      etapaFisiologicaIdeal: (valores.etapaFisiologicaIdeal || undefined) as never,
      descripcion: valores.descripcion || undefined,
      precio: Number(valores.precio),
      stock: Number(valores.stock),
      ...(existente?.unidadesPorPresentacion != null
        ? { unidadesPorPresentacion: Number(existente.unidadesPorPresentacion) }
        : {}),
      imagenUrl: valores.imagenUrl || undefined,
      ingredienteActivo: valores.ingredienteActivo.trim() || undefined,
      registroSenasa: valores.registroSenasa.trim() || undefined,
      categoriaToxica: valores.categoriaToxica.trim() || undefined,
      periodoCarenciaDias:
        carencia === null || carencia === undefined || String(carencia).trim() === ''
          ? undefined
          : Number(carencia),
      fichaTecnicaUrl: valores.fichaTecnicaUrl || undefined,
      hojaSeguridadUrl: valores.hojaSeguridadUrl || undefined,
      tipoAplicacion: valores.tipoAplicacion.trim() || undefined,
      plagasIds: valores.plagasIds.map(Number),
    };

    // S3: AGRONOMO omite presentaciones (null = no modificar en backend).
    // ADMIN envía la lista completa, incluyendo [] para dejar solo la heredada.
    if (esAdmin) {
      request.presentaciones = this.presentaciones()
        .filter(
          (presentacion) =>
            presentacion.nombre.trim() !== '' &&
            Number(presentacion.factorBase) > 0 &&
            Number(presentacion.precio) >= 0,
        )
        .map((presentacion, indice) => ({
          nombre: presentacion.nombre.trim(),
          factorBase: Number(presentacion.factorBase),
          precio: Number(presentacion.precio),
          orden: indice + 1,
        }));
    }

    this.guardando.set(true);

    const peticion$ = existente
      ? this.productoService.actualizar(existente.id, request)
      : this.productoService.crear(request);

    peticion$.subscribe({
      next: () => {
        this.guardando.set(false);
        this.cerrarModal();
        this.notify.exito(existente ? 'Insumo actualizado.' : 'Insumo creado.');
        this.cargar();
      },
      error: () => this.guardando.set(false),
    });
  }

  async eliminar(producto: ProductoQuimico): Promise<void> {
    const confirmado = await this.confirm.confirmar({
      titulo: 'Eliminar insumo',
      mensaje: `"${producto.nombre}" se retirará del catálogo. Las fichas de pedidos históricos no se alteran.`,
      etiquetaConfirmar: 'Eliminar',
      peligro: true,
    });
    if (!confirmado) return;

    this.productoService.eliminar(producto.id).subscribe({
      next: () => {
        this.notify.info('Insumo eliminado.');
        this.cargar();
      },
    });
  }

  etiquetaCategoria(categoria: string | null): string {
    const etiquetas: Record<string, string> = {
      NITROGENADO: 'Nitrogenado',
      POTASICO: 'Potásico',
      FOSFORADO: 'Fosforado',
      FOLIAR: 'Foliar',
      MICRONUTRIENTE: 'Micronutriente',
      FUNGICIDA: 'Fungicida',
      INSECTICIDA: 'Insecticida',
      HERBICIDA: 'Herbicida',
      OTRO: 'Otro',
    };
    return categoria ? (etiquetas[categoria] ?? categoria) : 'Sin categoría';
  }

  etiquetaFase(fase: string | null): string {
    if (fase === 'ESTRES_NECESARIO') return 'Estrés necesario';
    if (fase === 'ENERGIA_BALANCE') return 'Energía / balance';
    return 'Sin definir';
  }

  private cargar(): void {
    this.cargando.set(true);
    this.productoService.listar().subscribe({
      next: (data) => {
        this.productos.set(data);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }
}
