import {
  Component,
  OnInit,
  computed,
  effect,
  inject,
  signal,
  untracked,
} from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ProductoService, CatalogoService } from '../../core/services/producto.service';
import { CarritoService } from '../../core/services/carrito.service';
import { ImagenService } from '../../core/services/imagen.service';
import { NotificationService } from '../../core/services/notification.service';
import { ProductoQuimico, PlagaEnfermedad, Presentacion } from '../../core/models/api.models';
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
import { CatalogoCardComponent } from '../../shared/ui/catalogo-card.component';
import { ProductCardComponent } from '../../shared/ui/product-card.component';

type FiltroUnidad = 'TODOS' | 'LIQUIDOS' | 'SOLIDOS';

/** Grupo del selector de compra (un formato físico por grupo). */
interface GrupoPresentaciones {
  etiqueta: string;
  items: Presentacion[];
}

/** Agrupa los formatos sin mezclar sólidos con líquidos. */
function etiquetaGrupo(empaque: string): string {
  const valor = (empaque ?? '').toLowerCase();
  if (valor === 'sobre') return 'Sobres';
  if (['frasco', 'botella', 'bidón', 'bidon', 'galonera', 'litro'].includes(valor)) {
    return 'Frascos y bidones';
  }
  if (['saco', 'quintal', 'bolsa'].includes(valor)) return 'Sacos y bolsas';
  return 'Otras presentaciones';
}

/** Primera presentación con stock; si no hay, la primera registrada. */
function elegirPresentacion(producto: ProductoQuimico): Presentacion | null {
  const lista = producto.presentaciones ?? [];
  return lista.find((presentacion) => presentacion.disponibles > 0) ?? lista[0] ?? null;
}

/** Unidad base del insumo expresada en su familia física. */
function esLiquido(producto: ProductoQuimico): boolean {
  const unidad = (producto.unidadMedida ?? '').toUpperCase();
  return unidad === 'L' || unidad === 'ML';
}

function esSolido(producto: ProductoQuimico): boolean {
  const unidad = (producto.unidadMedida ?? '').toUpperCase();
  return unidad === 'KG' || unidad === 'G' || unidad === 'TM';
}

/**
 * Catálogo de insumos estilo tienda agroquímica:
 * filtros horizontales, grilla de tarjetas con presentaciones en
 * ml / L / g / kg, paginación y estados de stock.
 */
@Component({
  selector: 'app-insumos-page',
  standalone: true,
  imports: [
    RouterLink,
    EmptyStateComponent,
    IconComponent,
    CatalogoCardComponent,
  ],
  template: `
    <!-- Portada de categoría -->
    <section class="border-b border-ink-200/70 bg-white">
      <div class="container-page py-6 sm:py-8">
        <nav
          aria-label="Migas de pan"
          class="flex flex-wrap items-center gap-1.5 text-[11px] font-medium text-ink-400"
        >
          <a routerLink="/" class="transition hover:text-brand-700">Inicio</a>
          <app-icon name="chevron-right" [tamano]="11" />
          <span class="text-ink-600">Insumos</span>
          @if (categoriaActiva(); as categoria) {
            <app-icon name="chevron-right" [tamano]="11" />
            <span class="text-ink-600">{{ etiquetaCategoria(categoria) }}</span>
          }
        </nav>

        <div class="mt-3 flex flex-wrap items-end justify-between gap-4">
          <div class="max-w-2xl">
            <p class="eyebrow">
              <span class="h-1 w-1 rounded-full bg-gold-500"></span>
              Catálogo agroquímico
            </p>
            <h1
              class="mt-2 font-display text-[28px] font-semibold leading-tight tracking-tight text-ink-900 sm:text-[34px]"
            >
              Insumos y agroquímicos
            </h1>
            <p class="mt-2 text-[13px] leading-relaxed text-ink-500">
              Fertilizantes, fungicidas e insecticidas con presentaciones en mililitros, litros,
              gramos y kilos. Precio por presentación (+ IGV) y stock real.
            </p>
          </div>
          <div class="flex flex-wrap items-center gap-2">
            <a routerLink="/asesoramiento" class="btn-secondary btn-sm">
              <app-icon name="sprout" [tamano]="14" />
              Asesoría
            </a>
            <a routerLink="/carrito" class="btn-primary btn-sm">
              <app-icon name="cart" [tamano]="14" />
              Mi pedido
            </a>
          </div>
        </div>

        <!-- Categorías rápidas -->
        <div class="mt-5 flex flex-wrap items-center gap-1.5">
          <button
            type="button"
            class="chip"
            [class.chip-activo]="categoriaActiva() === null"
            (click)="categoriaActiva.set(null)"
          >
            Todas
          </button>
          @for (categoria of categorias(); track categoria) {
            <button
              type="button"
              class="chip"
              [class.chip-activo]="categoriaActiva() === categoria"
              (click)="categoriaActiva.set(categoria)"
            >
              {{ etiquetaCategoria(categoria) }}
            </button>
          }
        </div>
      </div>
    </section>

    <div class="container-page py-6 sm:py-8">
      <!-- Filtro externo activo (plaga, etapa o búsqueda) -->
      @if (filtroExterno()) {
        <div
          class="mb-4 flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-brand-200 bg-brand-50/70 px-4 py-3 animate-fade-in"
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

      <!-- Barra de filtros horizontal -->
      <div class="card p-4 sm:p-5">
        <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <div class="lg:col-span-2">
            <label for="buscar" class="label">Buscar insumo</label>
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
                placeholder="Urea, foliar, fungicida, abamectina…"
                [value]="busqueda()"
                (input)="busqueda.set($any($event.target).value)"
              />
            </div>
          </div>

          <div>
            <label for="unidad" class="label">Tipo de producto</label>
            <select
              id="unidad"
              class="field"
              [value]="unidadActiva()"
              (change)="unidadActiva.set($any($event.target).value)"
            >
              <option value="TODOS">Todos los formatos</option>
              <option value="LIQUIDOS">Líquidos · ml / L</option>
              <option value="SOLIDOS">Sólidos · g / kg</option>
            </select>
          </div>

          <div>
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

          <div>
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

          <div>
            <label for="tipoAplicacion" class="label">Tipo de aplicación</label>
            <select
              id="tipoAplicacion"
              class="field"
              [value]="tipoAplicacionActiva()"
              (change)="tipoAplicacionActiva.set($any($event.target).value)"
            >
              <option value="">Todas</option>
              @for (tipo of tiposAplicacion(); track tipo) {
                <option [value]="tipo">{{ etiquetaTipoAplicacion(tipo) }}</option>
              }
            </select>
          </div>

          <div class="flex items-end">
            <label
              class="flex h-11 w-full cursor-pointer items-center gap-2.5 rounded-[0.85rem] border border-ink-200 bg-white px-3.5 text-[12px] font-medium text-ink-700 transition hover:border-brand-300 hover:bg-brand-50/40"
            >
              <input
                type="checkbox"
                class="h-4 w-4 rounded border-ink-300 text-brand-700 focus:ring-brand-500"
                [checked]="soloStock()"
                (change)="soloStock.set($any($event.target).checked)"
              />
              Solo con stock disponible
            </label>
          </div>

          <div class="flex items-end justify-end gap-2 sm:col-span-2">
            <p class="hidden text-[11px] leading-snug text-ink-400 md:block">
              El stock y el precio se validan en el servidor al confirmar. El IGV (18 %) se agrega
              al total del pedido.
            </p>
            <button type="button" class="btn-ghost btn-sm" (click)="limpiar()">
              <app-icon name="refresh" [tamano]="13" />
              Limpiar filtros
            </button>
          </div>
        </div>
      </div>

      <!-- Resumen + orden -->
      <div class="mt-5 flex flex-wrap items-center justify-between gap-3">
        <p class="text-[12px] text-ink-500">
          <span class="font-bold tabular-nums text-ink-900">{{ rangoInicio() }}–{{ rangoFin() }}</span>
          de
          <span class="font-bold tabular-nums text-ink-900">{{ filtrados().length }}</span>
          insumos
          @if (unidadActiva() === 'LIQUIDOS') {
            <span class="text-ink-400">· líquidos (ml / L)</span>
          } @else if (unidadActiva() === 'SOLIDOS') {
            <span class="text-ink-400">· sólidos (g / kg)</span>
          }
        </p>

        <label class="flex shrink-0 items-center gap-1.5 text-[12px] text-ink-500">
          <span class="hidden sm:inline">Ordenar por</span>
          <select
            class="field !min-h-0 !w-auto !rounded-full !py-1.5 !pl-2.5 !pr-8 text-[12px]"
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
        <div class="mt-4 grid gap-4 sm:grid-cols-2 xl:grid-cols-3 2xl:grid-cols-4">
          @for (n of [1, 2, 3, 4, 5, 6, 7, 8]; track n) {
            <div class="card overflow-hidden">
              <div class="skeleton h-52 w-full"></div>
              <div class="space-y-3 p-4">
                <div class="skeleton h-3 w-1/3"></div>
                <div class="skeleton h-4 w-3/4"></div>
                <div class="skeleton h-6 w-1/2"></div>
                <div class="skeleton h-10 w-full"></div>
              </div>
            </div>
          }
        </div>
      } @else if (filtrados().length === 0) {
        <div class="mt-4">
          <app-empty-state
            titulo="Sin insumos que coincidan"
            mensaje="Ajusta los filtros o cambia el tipo de producto para ver más resultados del catálogo."
            icono="flask"
          >
            <button type="button" class="btn-secondary mt-2" (click)="limpiar()">
              Limpiar filtros
            </button>
          </app-empty-state>
        </div>
      } @else {
        <div class="mt-4 grid gap-4 sm:grid-cols-2 xl:grid-cols-3 2xl:grid-cols-4">
          @for (producto of resultadosPagina(); track producto.id) {
            <app-catalogo-card [producto]="producto" />
          }
        </div>

        @if (paginas() > 1) {
          <nav
            class="mt-8 flex flex-wrap items-center justify-center gap-1.5"
            aria-label="Paginación del catálogo"
          >
            <button
              type="button"
              class="btn-secondary btn-sm !px-3"
              [disabled]="pagina() === 1"
              (click)="anterior()"
            >
              <app-icon name="chevron-left" [tamano]="13" />
              Anterior
            </button>

            @for (numero of paginasLista(); track numero) {
              <button
                type="button"
                [class]="clasePagina(numero)"
                [attr.aria-current]="numero === pagina() ? 'page' : null"
                (click)="irPagina(numero)"
              >
                {{ numero }}
              </button>
            }

            <button
              type="button"
              class="btn-secondary btn-sm !px-3"
              [disabled]="pagina() === paginas()"
              (click)="siguiente()"
            >
              Siguiente
              <app-icon name="chevron-right" [tamano]="13" />
            </button>
          </nav>
        }
      }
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
  readonly unidadActiva = signal<FiltroUnidad>('TODOS');
  readonly faseActiva = signal('');
  readonly plagaActiva = signal<number | null>(null);
  readonly tipoAplicacionActiva = signal('');
  readonly soloStock = signal(false);
  readonly orden = signal('relevancia');

  /** Tipos de aplicación presentes en el catálogo cargado (sin inventar valores). */
  readonly tiposAplicacion = computed(() =>
    [
      ...new Set(
        this.productos()
          .map((p) => (p.tipoAplicacion ?? '').trim().toUpperCase())
          .filter((tipo) => tipo.length > 0),
      ),
    ].sort((a, b) => a.localeCompare(b)),
  );

  /** Paginación del catálogo. */
  readonly tamanoPagina = 8;
  readonly pagina = signal(1);

  private readonly categoriasDeAplicacionActiva = computed(() =>
    categoriasDeAplicacion(this.aplicacionActiva()),
  );

  readonly filtrados = computed(() => {
    const texto = this.busqueda().trim().toLowerCase();
    const categoria = this.categoriaActiva();
    const aplicacion = this.categoriasDeAplicacionActiva();
    const unidad = this.unidadActiva();
    const fase = this.faseActiva();
    const plaga = this.plagaActiva();
    const tipoAplicacion = this.tipoAplicacionActiva();
    const soloStock = this.soloStock();

    const base = this.productos().filter((p) => {
      if (texto && !p.nombre.toLowerCase().includes(texto)) return false;
      if (categoria && p.categoria !== categoria) return false;
      if (aplicacion.length > 0 && (!p.categoria || !aplicacion.includes(p.categoria))) {
        return false;
      }
      if (unidad === 'LIQUIDOS' && !esLiquido(p)) return false;
      if (unidad === 'SOLIDOS' && !esSolido(p)) return false;
      if (fase && p.etapaFisiologicaIdeal !== fase) return false;
      if (plaga && !p.plagasIds.includes(plaga)) return false;
      if (
        tipoAplicacion &&
        (p.tipoAplicacion ?? '').trim().toUpperCase() !== tipoAplicacion.trim().toUpperCase()
      ) {
        return false;
      }
      if (soloStock) {
        const disponible =
          (p.presentaciones ?? []).some((presentacion) => presentacion.disponibles > 0) ||
          (p.presentaciones ?? []).length === 0;
        if (!disponible || p.stock <= 0) return false;
      }
      return true;
    });

    const orden = this.orden();
    if (orden === 'precio-asc') {
      return [...base].sort((a, b) => this.precioMinimo(a) - this.precioMinimo(b));
    }
    if (orden === 'precio-desc') {
      return [...base].sort((a, b) => this.precioMinimo(b) - this.precioMinimo(a));
    }
    if (orden === 'stock') return [...base].sort((a, b) => b.stock - a.stock);
    if (orden === 'nombre') return [...base].sort((a, b) => a.nombre.localeCompare(b.nombre));
    return base;
  });

  readonly paginas = computed(() =>
    Math.max(1, Math.ceil(this.filtrados().length / this.tamanoPagina)),
  );

  readonly resultadosPagina = computed(() => {
    const pagina = Math.min(this.pagina(), this.paginas());
    const inicio = (pagina - 1) * this.tamanoPagina;
    return this.filtrados().slice(inicio, inicio + this.tamanoPagina);
  });

  readonly rangoInicio = computed(() =>
    this.filtrados().length === 0
      ? 0
      : (Math.min(this.pagina(), this.paginas()) - 1) * this.tamanoPagina + 1,
  );

  readonly rangoFin = computed(() =>
    Math.min(
      Math.min(this.pagina(), this.paginas()) * this.tamanoPagina,
      this.filtrados().length,
    ),
  );

  /** Ventana de 5 páginas centrada en la actual, sin desbordar el total. */
  readonly paginasLista = computed(() => {
    const total = this.paginas();
    const actual = Math.min(this.pagina(), total);
    const ventana = Math.min(5, total);
    let inicio = Math.max(1, actual - Math.floor(ventana / 2));
    if (inicio + ventana - 1 > total) {
      inicio = total - ventana + 1;
    }
    return Array.from({ length: ventana }, (_, indice) => inicio + indice);
  });

  readonly hayFiltros = computed(
    () =>
      this.busqueda().trim().length > 0 ||
      this.categoriaActiva() !== null ||
      this.aplicacionActiva() !== null ||
      this.unidadActiva() !== 'TODOS' ||
      this.faseActiva() !== '' ||
      this.plagaActiva() !== null ||
      this.tipoAplicacionActiva() !== '' ||
      this.soloStock(),
  );

  constructor() {
    // Cualquier cambio de filtro vuelve a la primera página.
    effect(() => {
      this.filtrados();
      untracked(() => this.pagina.set(1));
    });
  }

  ngOnInit(): void {
    const plagaId = Number(this.route.snapshot.queryParamMap.get('plagaId'));
    const etapaId = Number(this.route.snapshot.queryParamMap.get('etapaId'));
    const categoria = this.route.snapshot.queryParamMap.get('categoria');
    const aplicacion = this.route.snapshot.queryParamMap.get('aplicacion');
    const tipoAplicacion = this.route.snapshot.queryParamMap.get('tipoAplicacion');
    const termino = this.route.snapshot.queryParamMap.get('q')?.trim();

    if (tipoAplicacion) {
      this.tipoAplicacionActiva.set(tipoAplicacion.toUpperCase());
    }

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

    if (plagaId) {
      this.cargarPlagas();
      this.productoService.porPlaga(plagaId).subscribe({
        next: (data) => {
          this.sincronizarCategorias();
          this.plagaActiva.set(plagaId);
          this.filtroExterno.set('la plaga seleccionada');
          this.productos.set(data);
          this.cargando.set(false);
        },
        error: () => this.cargarTodo(),
      });
      return;
    }

    if (etapaId) {
      this.etapaService.obtener(etapaId).subscribe({
        next: (etapa) => this.filtroExterno.set(`la etapa "${etapa.nombreEtapa}"`),
        error: () => this.filtroExterno.set('la etapa seleccionada'),
      });
      this.productoService.porEtapa(etapaId).subscribe({
        next: (data) => {
          this.sincronizarCategorias();
          this.productos.set(data);
          this.cargando.set(false);
        },
        error: () => this.cargarTodo(),
      });
      return;
    }

    this.cargarTodo();
  }

  private cargarTodo(): void {
    this.cargando.set(true);
    this.productoService.listar().subscribe({
      next: (data) => {
        this.sincronizarCategorias();
        this.productos.set(data);
        this.cargando.set(false);
      },
      error: () => this.cargando.set(false),
    });
  }

  private cargarPlagas(): void {
    if (this.plagas().length > 0) return;
    this.catalogoService.listarPlagas().subscribe((data) => this.plagas.set(data));
  }

  /** Categorías y plagas solo se piden una vez. */
  private sincronizarCategorias(): void {
    if (this.categorias().length === 0) {
      this.productoService.categorias().subscribe((data) => this.categorias.set(data));
    }
    this.cargarPlagas();
  }

  irPagina(numero: number): void {
    this.pagina.set(Math.min(Math.max(1, numero), this.paginas()));
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  /** Clases del botón de página (activo/inactivo) sin depender del merge de [class]. */
  clasePagina(numero: number): string {
    const base =
      'flex h-10 min-w-10 items-center justify-center rounded-full px-3 text-[12px] font-semibold tabular-nums transition';
    return numero === this.pagina()
      ? `${base} bg-brand-700 text-white shadow-[0_10px_20px_-12px_rgba(23,56,42,0.9)]`
      : `${base} bg-white text-ink-600 ring-1 ring-inset ring-ink-200 hover:bg-brand-50`;
  }

  anterior(): void {
    this.irPagina(this.pagina() - 1);
  }

  siguiente(): void {
    this.irPagina(this.pagina() + 1);
  }

  limpiar(): void {
    this.busqueda.set('');
    this.categoriaActiva.set(null);
    this.aplicacionActiva.set(null);
    this.unidadActiva.set('TODOS');
    this.faseActiva.set('');
    this.plagaActiva.set(null);
    this.tipoAplicacionActiva.set('');
    this.soloStock.set(false);
    this.filtroExterno.set('');
    this.orden.set('relevancia');
    this.pagina.set(1);
    void this.router.navigate(['/insumos']);
    this.cargarTodo();
  }

  etiquetaTipoAplicacion(tipo: string): string {
    const etiquetas: Record<string, string> = {
      FOLIAR: 'Foliar',
      EDAFICA: 'Edáfica',
      FERTIRRIEGO: 'Fertirriego',
      DRENCH: 'Drench',
      SEMILLA: 'Tratamiento de semilla',
    };
    return etiquetas[tipo] ?? (tipo.charAt(0) + tipo.slice(1).toLowerCase());
  }

  private precioMinimo(producto: ProductoQuimico): number {
    const precios = (producto.presentaciones ?? []).map((presentacion) => presentacion.precio);
    return precios.length > 0 ? Math.min(...precios) : producto.precio;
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

            <!-- Documentos técnicos -->
            @if (producto()!.fichaTecnicaUrl || producto()!.hojaSeguridadUrl) {
              <section class="border-t border-ink-100 px-6 py-5 sm:px-8">
                <h2 class="flex items-center gap-2 text-[10px] font-bold uppercase tracking-[0.14em] text-ink-400">
                  <app-icon name="file-text" [tamano]="13" class="text-brand-600" />
                  Documentos técnicos
                </h2>
                <div class="mt-3 flex flex-wrap gap-2">
                  @if (producto()!.fichaTecnicaUrl) {
                    <a
                      [href]="img.resolver(producto()!.fichaTecnicaUrl)"
                      target="_blank"
                      rel="noopener noreferrer"
                      class="btn-secondary btn-sm"
                    >
                      <app-icon name="file-text" [tamano]="14" />
                      Ficha técnica (PDF)
                      <app-icon name="external" [tamano]="12" />
                    </a>
                  }
                  @if (producto()!.hojaSeguridadUrl) {
                    <a
                      [href]="img.resolver(producto()!.hojaSeguridadUrl)"
                      target="_blank"
                      rel="noopener noreferrer"
                      class="btn-secondary btn-sm"
                    >
                      <app-icon name="shield-check" [tamano]="14" />
                      Hoja de seguridad (PDF)
                      <app-icon name="external" [tamano]="12" />
                    </a>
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
                  Precio de la presentación
                  <span class="normal-case tracking-normal text-ink-500">(+ IGV)</span>
                </p>
                <p class="mt-1 font-display text-[32px] font-semibold leading-none tabular-nums text-ink-900">
                  {{ precioActual() | soles }}
                </p>
                <p class="mt-1 text-[11px] text-ink-400">
                  Precio sin IGV; el IGV (18 %) se calcula al confirmar el pedido.
                </p>
                <p class="mt-2 flex items-center gap-1.5 text-[12px]">
                  @if (disponiblesActuales() > 0) {
                    <span class="inline-flex h-1.5 w-1.5 rounded-full bg-brand-500"></span>
                    <span class="text-ink-500">
                      <strong class="font-semibold text-brand-700">{{ disponiblesActuales() }}</strong>
                      {{ presentacionSeleccionada()?.nombre ?? 'presentaciones' }} disponibles
                    </span>
                  } @else {
                    <span class="inline-flex h-1.5 w-1.5 rounded-full bg-danger-500"></span>
                    <span class="font-semibold text-danger-700">Sin stock en esta presentación</span>
                  }
                </p>
              </div>

              <div class="px-6 py-5">
                @if (gruposPresentaciones().length > 0) {
                  <label for="presentacion" class="label">Presentación</label>
                  <select
                    id="presentacion"
                    class="field mb-4"
                    [value]="presentacionSeleccionada()?.nombre ?? ''"
                    (change)="cambiarPresentacion($any($event.target).value)"
                  >
                    @for (grupo of gruposPresentaciones(); track grupo.etiqueta) {
                      <optgroup [label]="grupo.etiqueta">
                        @for (presentacion of grupo.items; track presentacion.nombre) {
                          <option
                            [value]="presentacion.nombre"
                            [disabled]="presentacion.disponibles === 0"
                          >
                            {{ presentacion.nombre }} · {{ presentacion.precio | soles }} + IGV
                            {{ presentacion.disponibles === 0 ? ' (agotado)' : '' }}
                          </option>
                        }
                      </optgroup>
                    }
                  </select>
                  <p class="mb-4 flex items-start gap-1.5 text-[11px] leading-snug text-ink-400">
                    <app-icon name="info" [tamano]="12" class="mt-0.5 shrink-0" />
                    El inventario se controla en
                    {{ producto()!.unidadMedida ?? 'unidades base' }}: cada presentación equivale a
                    {{ presentacionSeleccionada()?.factorBase ?? 1 }}
                    {{ producto()!.unidadMedida ?? 'u' }}.
                  </p>
                }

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
                    [max]="disponiblesActuales()"
                    class="field text-center font-semibold tabular-nums"
                    [value]="cantidad()"
                    (input)="fijarCantidad($any($event.target).value)"
                  />
                  <button
                    type="button"
                    class="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl border border-ink-200 text-ink-600 transition hover:bg-ink-50 disabled:opacity-40"
                    [disabled]="cantidad() >= disponiblesActuales()"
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
                  <span class="text-[12px] font-medium text-ink-500">
                    Subtotal estimado
                    <span class="text-[10px] text-ink-400">(+ IGV)</span>
                  </span>
                  <span class="font-display text-[16px] font-semibold tabular-nums text-ink-900">
                    {{ precioActual() * cantidad() | soles }}
                  </span>
                </div>

                <button
                  type="button"
                  class="btn-primary mt-4 w-full"
                  [disabled]="disponiblesActuales() === 0"
                  (click)="agregar()"
                >
                  <app-icon name="cart" [tamano]="17" />
                  {{ disponiblesActuales() === 0 ? 'Producto agotado' : 'Agregar al pedido' }}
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
  readonly presentacionSeleccionada = signal<Presentacion | null>(null);

  /** Precio de la presentación elegida (o el heredado si no hay formatos). */
  readonly precioActual = computed(() => {
    const elegida = this.presentacionSeleccionada();
    return elegida ? elegida.precio : (this.producto()?.precio ?? 0);
  });

  /** Presentaciones completas que el stock permite comprar. */
  readonly disponiblesActuales = computed(() => {
    const elegida = this.presentacionSeleccionada();
    if (elegida) {
      return elegida.disponibles;
    }
    const producto = this.producto();
    if (!producto) return 0;
    return Math.max(0, Math.floor(producto.stock / (producto.unidadesPorPresentacion || 1)));
  });

  /**
   * Selector agrupado por formato físico: sacos/bolsas, frascos/bidones y
   * sobres. Evita mezclar kg con ml en una sola lista.
   */
  readonly gruposPresentaciones = computed<GrupoPresentaciones[]>(() => {
    const grupos = new Map<string, Presentacion[]>();
    for (const presentacion of this.producto()?.presentaciones ?? []) {
      const etiqueta = etiquetaGrupo(presentacion.empaque);
      const items = grupos.get(etiqueta) ?? [];
      items.push(presentacion);
      grupos.set(etiqueta, items);
    }
    return [...grupos.entries()].map(([etiqueta, items]) => ({ etiqueta, items }));
  });

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.productoService.obtener(id).subscribe({
      next: (data) => {
        this.producto.set(data);
        this.presentacionSeleccionada.set(elegirPresentacion(data));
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
    const presentaciones = (p.presentaciones ?? []).map((item) => item.nombre).join(' · ');
    const datos: { etiqueta: string; valor: string }[] = [
      { etiqueta: 'Presentaciones', valor: presentaciones || p.presentacion || '—' },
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

    if (p.ingredienteActivo) {
      datos.push({ etiqueta: 'Ingrediente activo', valor: p.ingredienteActivo });
    }
    if (p.registroSenasa) {
      datos.push({ etiqueta: 'Registro SENASA', valor: p.registroSenasa });
    }
    if (p.categoriaToxica) {
      datos.push({ etiqueta: 'Categoría tóxica', valor: p.categoriaToxica });
    }
    if (p.periodoCarenciaDias != null) {
      datos.push({
        etiqueta: 'Periodo de carencia',
        valor: `${p.periodoCarenciaDias} ${p.periodoCarenciaDias === 1 ? 'día' : 'días'}`,
      });
    }
    if (p.tipoAplicacion) {
      datos.push({ etiqueta: 'Tipo de aplicación', valor: p.tipoAplicacion });
    }

    return datos;
  }

  cambiarPresentacion(nombre: string): void {
    const elegida = (this.producto()?.presentaciones ?? []).find(
      (presentacion) => presentacion.nombre === nombre,
    );
    if (!elegida) return;
    this.presentacionSeleccionada.set(elegida);
    this.cantidad.set(1);
    this.errorCantidad.set('');
  }

  ajustar(delta: number): void {
    const max = Math.max(1, this.disponiblesActuales());
    const siguiente = Math.min(Math.max(1, this.cantidad() + delta), max);
    this.cantidad.set(siguiente);
    this.errorCantidad.set('');
  }

  fijarCantidad(valor: string): void {
    const numero = Number(valor);
    const max = Math.max(1, this.disponiblesActuales());

    if (!Number.isFinite(numero) || numero < 1) {
      this.cantidad.set(1);
      this.errorCantidad.set('La cantidad mínima es 1 presentación.');
      return;
    }
    if (numero > max) {
      this.cantidad.set(max);
      this.errorCantidad.set(`Solo hay ${max} presentaciones disponibles.`);
      return;
    }
    this.errorCantidad.set('');
    this.cantidad.set(Math.floor(numero));
  }

  agregar(): void {
    const producto = this.producto();
    if (!producto) return;

    const disponibles = this.disponiblesActuales();
    if (disponibles <= 0) {
      this.errorCantidad.set('Esta presentación está agotada.');
      return;
    }
    if (this.cantidad() > disponibles) {
      this.errorCantidad.set(`Solo hay ${disponibles} presentaciones disponibles.`);
      return;
    }

    this.carrito.agregar(producto, this.cantidad(), this.presentacionSeleccionada());
    const formato = this.presentacionSeleccionada()?.nombre;
    this.notify.exito(
      `${producto.nombre}${formato ? ' · ' + formato : ''} agregado al pedido.`,
    );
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
