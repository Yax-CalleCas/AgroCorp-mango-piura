import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ProductoService, CatalogoService } from '../../core/services/producto.service';
import { CarritoService } from '../../core/services/carrito.service';
import { ImagenService } from '../../core/services/imagen.service';
import { NotificationService } from '../../core/services/notification.service';
import { ProductoQuimico, PlagaEnfermedad } from '../../core/models/api.models';
import { EtapaService } from '../../core/services/variedad.service';
import {
  categoriasDeAplicacion,
  etiquetaAplicacion,
  etiquetaCategoria,
} from '../../core/config/catalogo.config';
import { SolesPipe } from '../../shared/pipes/formato.pipes';
import { EmptyStateComponent } from '../../shared/ui/empty-state.component';
import { ImagenComponent } from '../../shared/ui/imagen.component';
import { IconComponent } from '../../shared/ui/icon.component';
import { PageHeadComponent } from '../../shared/ui/page-head.component';
import { ProductCardComponent } from '../../shared/ui/product-card.component';

/**
 * Catálogo de insumos con filtros, orden y galería de imágenes.
 * Acepta plagaId / etapaId por query param (desde variedades y asesoramiento).
 */
@Component({
  selector: 'app-insumos-page',
  standalone: true,
  imports: [
    RouterLink,
    EmptyStateComponent,
    IconComponent,
    PageHeadComponent,
    ProductCardComponent,
  ],
  template: `
    <app-page-head
      etiqueta="Catálogo de insumos"
      titulo="Insumos y fichas técnicas"
      descripcion="Fertilizantes, fungicidas e insecticidas con composición, presentación y dosis recomendada por etapa fisiológica."
    >
      <div acciones>
        <a routerLink="/asesoramiento" class="btn-secondary">
          <app-icon name="sprout" [tamano]="16" />
          Asesoramiento
        </a>
        <a routerLink="/carrito" class="btn-primary">
          <app-icon name="cart" [tamano]="16" />
          Mi pedido
        </a>
      </div>
    </app-page-head>

    <div class="container-page py-8 sm:py-10">
      <!-- Filtro externo activo -->
      @if (filtroExterno()) {
        <div
          class="mb-4 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-brand-200 bg-brand-50/70 px-4 py-3 animate-fade-in"
        >
          <p class="flex items-center gap-2 text-[13px] text-brand-900">
            <app-icon name="filter" [tamano]="15" class="text-brand-700" />
            Mostrando insumos para <strong class="font-semibold">{{ filtroExterno() }}</strong>
          </p>
          <a
            routerLink="/insumos"
            class="inline-flex items-center gap-1 text-[11px] font-bold text-brand-800 transition hover:gap-1.5"
          >
            Quitar filtro
            <app-icon name="x" [tamano]="11" />
          </a>
        </div>
      }

      @if (aplicacionActiva()) {
        <p
          class="mb-6 flex items-start gap-2 rounded-xl border border-gold-500/25 bg-gold-400/10 px-4 py-3 text-[11px] leading-relaxed text-ink-600"
        >
          <app-icon name="info" [tamano]="14" class="mt-0.5 shrink-0 text-brand-700" />
          La agrupación por aplicación es orientativa y usa las categorías registradas. Revisa
          siempre la ficha técnica del producto antes de decidir su uso.
        </p>
      }

      <div class="grid gap-7 lg:grid-cols-[260px_1fr]">
        <!-- Panel de filtros -->
        <aside class="space-y-4 lg:block" [class.hidden]="!filtrosMovil()">
          <div class="card p-5 lg:sticky lg:top-[84px]">
            <div class="flex items-center justify-between">
              <h2 class="flex items-center gap-2 text-[12px] font-bold uppercase tracking-[0.12em] text-ink-900">
                <app-icon name="filter" [tamano]="14" class="text-brand-600" />
                Filtros
              </h2>
              @if (hayFiltros()) {
                <button
                  type="button"
                  class="text-[10px] font-bold uppercase tracking-wider text-brand-700 transition hover:text-brand-900"
                  (click)="limpiar()"
                >
                  Limpiar
                </button>
              }
            </div>

            <div class="mt-5">
              <label for="buscar" class="label">Buscar</label>
              <div class="relative">
                <app-icon
                  name="search"
                  [tamano]="15"
                  class="pointer-events-none absolute left-3 top-1/2 -translate-y-1/2 text-ink-400"
                />
                <input
                  id="buscar"
                  type="search"
                  class="field pl-9"
                  placeholder="Nombre del insumo..."
                  [value]="busqueda()"
                  (input)="busqueda.set($any($event.target).value)"
                />
              </div>
            </div>

            <div class="mt-5">
              <p class="label">Categoría</p>
              <div class="flex flex-wrap gap-1.5">
                <button
                  type="button"
                  class="rounded-lg px-2.5 py-1.5 text-[11px] font-semibold transition"
                  [class]="
                    categoriaActiva() === null
                      ? 'bg-brand-700 text-white shadow-sm'
                      : 'bg-ink-100 text-ink-600 hover:bg-ink-200'
                  "
                  (click)="categoriaActiva.set(null)"
                >
                  Todas
                </button>
                @for (categoria of categorias(); track categoria) {
                  <button
                    type="button"
                    class="rounded-lg px-2.5 py-1.5 text-[11px] font-semibold transition"
                    [class]="
                      categoriaActiva() === categoria
                        ? 'bg-brand-700 text-white shadow-sm'
                        : 'bg-ink-100 text-ink-600 hover:bg-ink-200'
                    "
                    (click)="categoriaActiva.set(categoria)"
                  >
                    {{ etiquetaCategoria(categoria) }}
                  </button>
                }
              </div>
            </div>

            <div class="mt-5">
              <label for="fase" class="label">Fase fisiológica</label>
              <select
                id="fase"
                class="field"
                [value]="faseActiva()"
                (change)="faseActiva.set($any($event.target).value)"
              >
                <option value="">Todas las fases</option>
                <option value="ESTRES_NECESARIO">Estrés necesario</option>
                <option value="ENERGIA_BALANCE">Energía / balance</option>
              </select>
            </div>

            <div class="mt-5">
              <label for="plaga" class="label">Plaga objetivo</label>
              <select
                id="plaga"
                class="field"
                [value]="plagaActiva() ?? 0"
                (change)="plagaActiva.set(+$any($event.target).value || null)"
              >
                <option value="0">Todas las plagas</option>
                @for (plaga of plagas(); track plaga.id) {
                  <option [value]="plaga.id">{{ plaga.nombre }}</option>
                }
              </select>
            </div>

            <label
              class="mt-5 flex cursor-pointer items-center gap-2.5 rounded-lg border border-ink-200 px-3 py-2.5 transition hover:border-brand-300 hover:bg-brand-50/40"
            >
              <input
                type="checkbox"
                class="h-4 w-4 rounded border-ink-300 text-brand-700 focus:ring-brand-500"
                [checked]="soloStock()"
                (change)="soloStock.set($any($event.target).checked)"
              />
              <span class="text-[12px] font-medium text-ink-700">Solo con stock disponible</span>
            </label>

            <button
              type="button"
              class="btn-secondary btn-sm mt-3 w-full lg:hidden"
              (click)="filtrosMovil.set(false)"
            >
              <app-icon name="check" [tamano]="14" />
              Ver {{ filtrados().length }} resultados
            </button>
          </div>
        </aside>

        <!-- Resultados -->
        <section class="min-w-0">
          <div class="mb-5 flex items-center justify-between gap-3">
            <div class="flex min-w-0 items-center gap-2">
              <button
                type="button"
                class="btn-secondary btn-sm shrink-0 lg:hidden"
                (click)="filtrosMovil.set(!filtrosMovil())"
                [attr.aria-expanded]="filtrosMovil()"
              >
                <app-icon name="filter" [tamano]="14" />
                Filtros
                @if (hayFiltros()) {
                  <span class="flex h-4 min-w-4 items-center justify-center rounded-full bg-brand-700 px-1 text-[9px] font-bold text-white">
                    {{ cantidadFiltros() }}
                  </span>
                }
              </button>
              <p class="truncate text-[13px] text-ink-500">
                <span class="font-bold tabular-nums text-ink-900">{{ filtrados().length }}</span>
                {{ filtrados().length === 1 ? 'insumo' : 'insumos' }}
                <span class="hidden sm:inline">encontrados</span>
              </p>
            </div>

            <label class="flex shrink-0 items-center gap-1.5 text-[12px] text-ink-500">
              <span class="hidden md:inline">Ordenar por</span>
              <select
                class="field !min-h-0 !w-auto !rounded-lg !py-1.5 !pl-2.5 !pr-7 text-[12px]"
                [value]="orden()"
                (change)="orden.set($any($event.target).value)"
                aria-label="Ordenar resultados"
              >
                <option value="relevancia">Relevancia</option>
                <option value="precio-asc">Menor precio</option>
                <option value="precio-desc">Mayor precio</option>
                <option value="stock">Mayor stock</option>
                <option value="nombre">Nombre A-Z</option>
              </select>
            </label>
          </div>

          @if (cargando()) {
            <div class="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">
              @for (n of [1, 2, 3, 4, 5, 6]; track n) {
                <div class="card overflow-hidden">
                  <div class="skeleton h-44 w-full"></div>
                  <div class="space-y-3 p-5">
                    <div class="skeleton h-4 w-1/3"></div>
                    <div class="skeleton h-5 w-3/4"></div>
                    <div class="skeleton h-3 w-full"></div>
                    <div class="skeleton h-3 w-2/3"></div>
                  </div>
                </div>
              }
            </div>
          } @else if (filtrados().length === 0) {
            <app-empty-state
              titulo="Sin insumos que coincidan"
              mensaje="Ajusta los filtros o limpia la búsqueda para ver más resultados del catálogo."
              icono="flask"
            >
              <button type="button" class="btn-secondary mt-2" (click)="limpiar()">
                Limpiar filtros
              </button>
            </app-empty-state>
          } @else {
            <div class="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">
              @for (producto of filtrados(); track producto.id) {
                <app-product-card [producto]="producto" />
              }
            </div>
          }
        </section>
      </div>
    </div>
  `,
})
export class InsumosPage implements OnInit {
  private readonly productoService = inject(ProductoService);
  private readonly catalogoService = inject(CatalogoService);
  private readonly etapaService = inject(EtapaService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  readonly etiquetaCategoria = etiquetaCategoria;

  readonly productos = signal<ProductoQuimico[]>([]);
  readonly categorias = signal<string[]>([]);
  readonly plagas = signal<PlagaEnfermedad[]>([]);
  readonly cargando = signal(true);
  readonly filtroExterno = signal<string>('');

  readonly busqueda = signal('');
  readonly categoriaActiva = signal<string | null>(null);
  readonly aplicacionActiva = signal<string | null>(null);
  readonly faseActiva = signal('');
  readonly plagaActiva = signal<number | null>(null);
  readonly soloStock = signal(false);
  readonly orden = signal('relevancia');
  readonly filtrosMovil = signal(false);

  /** IDs permitidos por el filtro externo (plaga o etapa). */
  private readonly idsPermitidos = signal<Set<number> | null>(null);

  private readonly categoriasDeAplicacionActiva = computed(() =>
    categoriasDeAplicacion(this.aplicacionActiva()),
  );

  readonly cantidadFiltros = computed(() => {
    let total = 0;
    if (this.busqueda().trim()) total++;
    if (this.categoriaActiva()) total++;
    if (this.aplicacionActiva()) total++;
    if (this.faseActiva()) total++;
    if (this.plagaActiva() !== null) total++;
    if (this.soloStock()) total++;
    if (this.idsPermitidos()) total++;
    return total;
  });

  readonly hayFiltros = computed(
    () =>
      this.busqueda().trim().length > 0 ||
      this.categoriaActiva() !== null ||
      this.aplicacionActiva() !== null ||
      this.faseActiva() !== '' ||
      this.plagaActiva() !== null ||
      this.soloStock() ||
      this.idsPermitidos() !== null,
  );

  readonly filtrados = computed(() => {
    const texto = this.busqueda().trim().toLowerCase();
    const categoria = this.categoriaActiva();
    const aplicacion = this.categoriasDeAplicacionActiva();
    const fase = this.faseActiva();
    const plaga = this.plagaActiva();
    const soloStock = this.soloStock();
    const permitidos = this.idsPermitidos();

    const base = this.productos().filter((p) => {
      if (texto && !p.nombre.toLowerCase().includes(texto)) return false;
      if (categoria && p.categoria !== categoria) return false;
      if (
        aplicacion.length > 0 &&
        (!p.categoria || !aplicacion.includes(p.categoria))
      ) {
        return false;
      }
      if (fase && p.etapaFisiologicaIdeal !== fase) return false;
      if (plaga && !p.plagasIds.includes(plaga)) return false;
      if (soloStock && p.stock <= 0) return false;
      if (permitidos && !permitidos.has(p.id)) return false;
      return true;
    });

    const orden = this.orden();
    if (orden === 'precio-asc') return [...base].sort((a, b) => a.precio - b.precio);
    if (orden === 'precio-desc') return [...base].sort((a, b) => b.precio - a.precio);
    if (orden === 'stock') return [...base].sort((a, b) => b.stock - a.stock);
    if (orden === 'nombre') return [...base].sort((a, b) => a.nombre.localeCompare(b.nombre));
    return base;
  });

  ngOnInit(): void {
    const plagaId = Number(this.route.snapshot.queryParamMap.get('plagaId'));
    const etapaId = Number(this.route.snapshot.queryParamMap.get('etapaId'));
    const categoria = this.route.snapshot.queryParamMap.get('categoria');
    const aplicacion = this.route.snapshot.queryParamMap.get('aplicacion');
    // Término del buscador del hero: se precarga en el filtro de texto.
    const termino = this.route.snapshot.queryParamMap.get('q')?.trim();

    if (termino) {
      this.busqueda.set(termino);
      this.filtroExterno.set(`tu búsqueda “${termino}”`);
    }

    if (categoria) {
      this.categoriaActiva.set(categoria);
      this.filtroExterno.set(`la categoría “${etiquetaCategoria(categoria)}”`);
    } else if (aplicacion) {
      this.aplicacionActiva.set(aplicacion);
      this.filtroExterno.set(`la aplicación “${etiquetaAplicacion(aplicacion)}”`);
    }

    // Filtro por plaga: se resuelve con el endpoint dedicado.
    if (plagaId) {
      this.cargarPlagas();
      this.productoService.porPlaga(plagaId).subscribe({
        next: (data) => {
          this.sincronizarPlagas();
          this.plagaActiva.set(plagaId);
          this.filtroExterno.set('la plaga seleccionada');
          this.productos.set(data);
          this.cargando.set(false);
        },
        error: () => this.cargarTodo(),
      });
      return;
    }

    // Filtro por etapa: se resuelve con el endpoint dedicado.
    if (etapaId) {
      this.etapaService.obtener(etapaId).subscribe({
        next: (etapa) => this.filtroExterno.set(`la etapa "${etapa.nombreEtapa}"`),
        error: () => this.filtroExterno.set('la etapa seleccionada'),
      });
      this.productoService.porEtapa(etapaId).subscribe({
        next: (data) => {
          this.sincronizarPlagas();
          this.productos.set(data);
          this.cargando.set(false);
        },
        error: () => this.cargarTodo(),
      });
      return;
    }

    this.cargarTodo();
  }

  /** Carga inicial estándar del catálogo completo. */
  private cargarTodo(): void {
    this.cargando.set(true);
    this.productoService.listar().subscribe({
      next: (data) => {
        this.sincronizarPlagas();
        this.productos.set(data);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }

  private cargarPlagas(): void {
    this.catalogoService.listarPlagas().subscribe((data) => this.plagas.set(data));
  }

  /** Categorías y plagas solo se piden una vez. */
  private sincronizarPlagas(): void {
    if (this.categorias().length === 0) {
      this.productoService.categorias().subscribe((data) => this.categorias.set(data));
    }
    if (this.plagas().length === 0) {
      this.cargarPlagas();
    }
  }

  limpiar(): void {
    this.busqueda.set('');
    this.categoriaActiva.set(null);
    this.aplicacionActiva.set(null);
    this.faseActiva.set('');
    this.plagaActiva.set(null);
    this.soloStock.set(false);
    this.idsPermitidos.set(null);
    this.filtroExterno.set('');
    this.orden.set('relevancia');
    void this.router.navigate(['/insumos']);
    this.cargarTodo();
  }
}

/**
 * Ficha técnica del insumo, con panel de compra fijo y ficha imprimible.
 */
@Component({
  selector: 'app-insumo-detalle-page',
  standalone: true,
  imports: [
    RouterLink,
    SolesPipe,
    EmptyStateComponent,
    ImagenComponent,
    IconComponent,
    ProductCardComponent,
  ],
  template: `
    <div class="container-page py-8 sm:py-10">
      <div class="mb-6 flex flex-wrap items-center justify-between gap-3 print-hidden">
        <a
          routerLink="/insumos"
          class="inline-flex items-center gap-1.5 text-[12px] font-semibold text-ink-500 transition hover:text-brand-700"
        >
          <app-icon name="arrow-left" [tamano]="14" />
          Volver al catálogo
        </a>
        <button type="button" class="btn-ghost btn-sm" (click)="imprimir()">
          <app-icon name="printer" [tamano]="15" />
          Imprimir ficha
        </button>
      </div>

      @if (cargando()) {
        <div class="grid gap-8 lg:grid-cols-[1fr_360px]">
          <div class="card overflow-hidden">
            <div class="skeleton h-72 w-full sm:h-96"></div>
            <div class="space-y-4 p-8">
              <div class="skeleton h-4 w-24"></div>
              <div class="skeleton h-8 w-2/3"></div>
              <div class="skeleton h-3 w-full"></div>
            </div>
          </div>
          <div class="card h-fit p-6">
            <div class="space-y-4">
              <div class="skeleton h-3 w-24"></div>
              <div class="skeleton h-10 w-1/2"></div>
              <div class="skeleton h-11 w-full"></div>
            </div>
          </div>
        </div>
      } @else if (!producto()) {
        <app-empty-state
          titulo="Insumo no encontrado"
          mensaje="La ficha que buscas no existe o fue retirada del catálogo."
          icono="flask"
        >
          <a routerLink="/insumos" class="btn-primary mt-2">Ver catálogo</a>
        </app-empty-state>
      } @else {
        <div class="grid items-start gap-8 lg:grid-cols-[1fr_360px]">
          <!-- Ficha -->
          <article class="card print-full overflow-hidden">
            <div class="relative">
              <app-imagen
                [src]="img.resolver(producto()!.imagenUrl)"
                [alt]="producto()!.nombre"
                contenedor="h-64 w-full sm:h-[380px]"
                ajuste="object-cover"
              />
              <span
                class="absolute left-4 top-4 inline-flex items-center gap-1.5 rounded-full bg-white/90 px-3 py-1.5 text-[10px] font-bold uppercase tracking-wider text-brand-800 shadow-sm backdrop-blur"
              >
                <app-icon name="file-text" [tamano]="12" />
                Ficha técnica
              </span>
              <span class="absolute right-4 top-4 badge bg-white/90 text-ink-700 backdrop-blur">
                {{ etiquetaCategoria(producto()!.categoria) }}
              </span>
            </div>

            <header class="border-b border-ink-100 px-6 py-6 sm:px-8">
              <h1
                class="font-display text-[27px] font-semibold leading-tight tracking-tight text-ink-900 sm:text-[32px]"
              >
                {{ producto()!.nombre }}
              </h1>
              @if (producto()!.composicion) {
                <p class="mt-2 inline-flex rounded-lg bg-ink-100 px-2.5 py-1 font-mono text-[12px] text-brand-900">
                  {{ producto()!.composicion }}
                </p>
              }
              <p class="mt-4 text-[14px] leading-relaxed text-ink-600">
                {{ producto()!.descripcion ?? 'Sin descripción registrada.' }}
              </p>
            </header>

            <!-- Datos técnicos -->
            <section class="px-6 py-6 sm:px-8">
              <h2 class="flex items-center gap-2 text-[10px] font-bold uppercase tracking-[0.14em] text-ink-400">
                <app-icon name="clipboard" [tamano]="13" class="text-brand-600" />
                Especificaciones
              </h2>
              <dl class="mt-4 grid gap-3 sm:grid-cols-2">
                @for (dato of datosTecnicos(); track dato.etiqueta) {
                  <div class="rounded-xl border border-ink-200/70 bg-ink-50/40 px-4 py-3">
                    <dt class="text-[10px] font-semibold uppercase tracking-wider text-ink-400">
                      {{ dato.etiqueta }}
                    </dt>
                    <dd class="mt-1 text-[13px] font-medium leading-snug text-ink-800">
                      {{ dato.valor }}
                    </dd>
                  </div>
                }
              </dl>
            </section>

            <!-- Etapas -->
            @if (producto()!.etapasNombres.length > 0) {
              <section class="border-t border-ink-100 px-6 py-5 sm:px-8">
                <h2 class="flex items-center gap-2 text-[10px] font-bold uppercase tracking-[0.14em] text-ink-400">
                  <app-icon name="sprout" [tamano]="13" class="text-brand-600" />
                  Etapas recomendadas
                </h2>
                <div class="mt-3 flex flex-wrap gap-2">
                  @for (etapa of producto()!.etapasNombres; track etapa) {
                    <span class="badge-brand">{{ etapa }}</span>
                  }
                </div>
              </section>
            }

            <!-- Plagas -->
            @if (producto()!.plagasNombres.length > 0) {
              <section class="border-t border-ink-100 px-6 py-5 sm:px-8">
                <h2 class="flex items-center gap-2 text-[10px] font-bold uppercase tracking-[0.14em] text-ink-400">
                  <app-icon name="bug" [tamano]="13" class="text-warn-700" />
                  Controla
                </h2>
                <div class="mt-3 flex flex-wrap gap-2">
                  @for (plaga of producto()!.plagasNombres; track plaga) {
                    <span class="badge-warn">{{ plaga }}</span>
                  }
                </div>
              </section>
            }

            <footer
              class="flex flex-wrap items-center gap-2 border-t border-ink-100 bg-ink-50/60 px-6 py-4 text-[10px] text-ink-400 sm:px-8"
            >
              <app-icon name="info" [tamano]="12" />
              Dosis y aplicación según registro del equipo agronómico. Confirma con un especialista
              certificado.
            </footer>
          </article>

          <!-- Panel de compra -->
          <aside class="lg:sticky lg:top-[84px] print-hidden">
            <div class="card overflow-hidden">
              <div class="border-b border-ink-100 px-6 py-5">
                <p class="text-[10px] font-bold uppercase tracking-[0.14em] text-ink-400">
                  Precio unitario
                </p>
                <p class="mt-1 font-display text-[32px] font-semibold leading-none tabular-nums text-ink-900">
                  {{ producto()!.precio | soles }}
                </p>
                <p class="mt-2 flex items-center gap-1.5 text-[12px]">
                  @if (producto()!.stock > 0) {
                    <span class="inline-flex h-1.5 w-1.5 rounded-full bg-brand-500"></span>
                    <span class="text-ink-500">
                      <strong class="font-semibold text-brand-700">{{ producto()!.stock }}</strong>
                      {{ producto()!.unidadMedida ?? 'unidades' }} disponibles
                    </span>
                  } @else {
                    <span class="inline-flex h-1.5 w-1.5 rounded-full bg-danger-500"></span>
                    <span class="font-semibold text-danger-700">Sin stock disponible</span>
                  }
                </p>
              </div>

              <div class="px-6 py-5">
                <label for="cantidad" class="label">Cantidad</label>
                <div class="flex items-center gap-2">
                  <button
                    type="button"
                    class="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl border border-ink-200 text-ink-600 transition hover:bg-ink-50 disabled:opacity-40"
                    [disabled]="cantidad() <= 1"
                    (click)="ajustar(-1)"
                    aria-label="Disminuir cantidad"
                  >
                    <app-icon name="minus" [tamano]="15" />
                  </button>
                  <input
                    id="cantidad"
                    type="number"
                    min="1"
                    [max]="producto()!.stock"
                    class="field text-center font-semibold tabular-nums"
                    [value]="cantidad()"
                    (input)="fijarCantidad($any($event.target).value)"
                  />
                  <button
                    type="button"
                    class="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl border border-ink-200 text-ink-600 transition hover:bg-ink-50 disabled:opacity-40"
                    [disabled]="cantidad() >= producto()!.stock"
                    (click)="ajustar(1)"
                    aria-label="Aumentar cantidad"
                  >
                    <app-icon name="plus" [tamano]="15" />
                  </button>
                </div>

                @if (errorCantidad()) {
                  <p class="hint-error">
                    <app-icon name="alert" [tamano]="12" />
                    {{ errorCantidad() }}
                  </p>
                }

                <div class="mt-4 flex items-center justify-between rounded-xl bg-ink-50 px-4 py-3">
                  <span class="text-[12px] font-medium text-ink-500">Subtotal estimado</span>
                  <span class="font-display text-[16px] font-semibold tabular-nums text-ink-900">
                    {{ producto()!.precio * cantidad() | soles }}
                  </span>
                </div>

                <button
                  type="button"
                  class="btn-primary mt-4 w-full"
                  [disabled]="producto()!.stock === 0"
                  (click)="agregar()"
                >
                  <app-icon name="cart" [tamano]="17" />
                  {{ producto()!.stock === 0 ? 'Producto agotado' : 'Agregar al pedido' }}
                </button>

                <a routerLink="/carrito" class="btn-secondary mt-2 w-full">
                  Ver mi pedido
                </a>

                <div class="mt-5 flex items-start gap-2 border-t border-ink-100 pt-4">
                  <app-icon name="shield-check" [tamano]="15" class="mt-0.5 shrink-0 text-brand-600" />
                  <p class="text-[11px] leading-relaxed text-ink-400">
                    El total final, IGV y disponibilidad se validan en el servidor al confirmar el
                    pedido.
                  </p>
                </div>
              </div>
            </div>
          </aside>
        </div>

        @if (relacionados().length > 0) {
          <section class="mt-10 print-hidden" aria-labelledby="relacionados-title">
            <div class="flex flex-wrap items-end justify-between gap-3">
              <div>
                <p class="eyebrow">
                  <span class="h-1 w-1 rounded-full bg-brand-500"></span>
                  Del mismo manejo
                </p>
                <h2 id="relacionados-title" class="section-title mt-2">Insumos relacionados</h2>
                <p class="section-subtitle">
                  Productos del catálogo vinculados a la misma etapa, plaga o categoría de esta
                  ficha.
                </p>
              </div>
              <a routerLink="/insumos" class="btn-secondary btn-sm">
                Ver catálogo
                <app-icon name="arrow-right" [tamano]="13" />
              </a>
            </div>

            <div class="mt-6 grid gap-5 sm:grid-cols-2 xl:grid-cols-4">
              @for (relacionado of relacionados(); track relacionado.id) {
                <app-product-card [producto]="relacionado" />
              }
            </div>
          </section>
        }
      }
    </div>
  `,
})
export class InsumoDetallePage implements OnInit {
  private readonly productoService = inject(ProductoService);
  private readonly route = inject(ActivatedRoute);
  private readonly carrito = inject(CarritoService);
  private readonly notify = inject(NotificationService);

  readonly img = inject(ImagenService);

  readonly producto = signal<ProductoQuimico | null>(null);
  readonly relacionados = signal<ProductoQuimico[]>([]);
  readonly cantidad = signal(1);
  readonly cargando = signal(true);
  readonly errorCantidad = signal('');

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.productoService.obtener(id).subscribe({
      next: (data) => {
        this.producto.set(data);
        this.cargando.set(false);
        this.cargarRelacionados(data);
      },
      error: () => this.cargando.set(false),
    });
  }

  /** Recomendaciones reales que comparten etapa, plaga o categoría con la ficha. */
  private cargarRelacionados(producto: ProductoQuimico): void {
    const etapaId = producto.etapasIds[0];
    const plagaId = producto.plagasIds[0];

    if (!etapaId && !plagaId) {
      this.cargarRelacionadosPorCategoria(producto);
      return;
    }

    const peticion = etapaId
      ? this.productoService.porEtapa(etapaId)
      : this.productoService.porPlaga(plagaId);

    peticion.subscribe({
      next: (data) => {
        const relacionados = data.filter((item) => item.id !== producto.id).slice(0, 4);
        if (relacionados.length > 0) {
          this.relacionados.set(relacionados);
        } else {
          this.cargarRelacionadosPorCategoria(producto);
        }
      },
      error: () => this.cargarRelacionadosPorCategoria(producto),
    });
  }

  private cargarRelacionadosPorCategoria(producto: ProductoQuimico): void {
    if (!producto.categoria) {
      this.relacionados.set([]);
      return;
    }

    this.productoService.listar({ categoria: producto.categoria }).subscribe({
      next: (data) =>
        this.relacionados.set(
          data.filter((item) => item.id !== producto.id).slice(0, 4),
        ),
      error: () => this.relacionados.set([]),
    });
  }

  datosTecnicos(): { etiqueta: string; valor: string }[] {
    const p = this.producto();
    if (!p) return [];
    return [
      { etiqueta: 'Presentación', valor: p.presentacion ?? '—' },
      { etiqueta: 'Tamaño de presentación', valor: p.tamanioPresentacion ?? '—' },
      { etiqueta: 'Empaque principal', valor: p.presentacionPrincipal ?? '—' },
      { etiqueta: 'Unidad de stock', valor: p.unidadMedida ?? '—' },
      { etiqueta: 'Dosis recomendada', valor: p.dosisRecomendada ?? '—' },
      {
        etiqueta: 'Fase fisiológica ideal',
        valor:
          p.etapaFisiologicaIdeal === 'ESTRES_NECESARIO'
            ? 'Estrés necesario'
            : p.etapaFisiologicaIdeal === 'ENERGIA_BALANCE'
              ? 'Energía / balance'
              : '—',
      },
      { etiqueta: 'Tipo', valor: p.tipo ?? '—' },
      { etiqueta: 'Categoría', valor: this.etiquetaCategoria(p.categoria) },
    ];
  }

  ajustar(delta: number): void {
    const max = this.producto()?.stock ?? 1;
    const siguiente = Math.min(Math.max(1, this.cantidad() + delta), Math.max(1, max));
    this.cantidad.set(siguiente);
    this.errorCantidad.set('');
  }

  fijarCantidad(valor: string): void {
    const numero = Number(valor);
    const max = this.producto()?.stock ?? 1;

    if (!Number.isFinite(numero) || numero < 1) {
      this.cantidad.set(1);
      this.errorCantidad.set('La cantidad mínima es 1 unidad.');
      return;
    }
    if (numero > max) {
      this.cantidad.set(max);
      this.errorCantidad.set(`Solo hay ${max} unidades disponibles.`);
      return;
    }
    this.errorCantidad.set('');
    this.cantidad.set(Math.floor(numero));
  }

  agregar(): void {
    const producto = this.producto();
    if (!producto) return;

    if (this.cantidad() > producto.stock) {
      this.errorCantidad.set(`Solo hay ${producto.stock} unidades disponibles.`);
      return;
    }

    this.carrito.agregar(producto, this.cantidad());
    this.notify.exito(`${producto.nombre} agregado al pedido.`);
    this.cantidad.set(1);
  }

  imprimir(): void {
    window.print();
  }

  private etiquetaCategoria(categoria: string | null): string {
    const etiquetas: Record<string, string> = {
      NITROGENADO: 'Nitrogenado',
      POTASICO: 'Potásico',
      FOSFORADO: 'Fosforado',
      FOLIAR: 'Foliar',
      MICRONUTRIENTE: 'Micronutriente',
      FUNGICIDA: 'Fungicida',
      INSECTICIDA: 'Insecticida',
      HERBICIDA: 'Herbicida',
      OTRO: 'Insumo',
    };
    return categoria ? (etiquetas[categoria] ?? categoria) : 'Insumo';
  }
}
