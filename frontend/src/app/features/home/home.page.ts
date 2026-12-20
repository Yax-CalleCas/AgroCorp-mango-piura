import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { catchError, finalize, map, of } from 'rxjs';
import { CATEGORIAS_CATALOGO } from '../../core/config/catalogo.config';
import { WHATSAPP_URL } from '../../core/config/site.config';
import {
  EtapaFenologica,
  FaseFisiologica,
  NivelRiesgo,
  PlagaEnfermedad,
  ProductoQuimico,
  VariedadMango,
} from '../../core/models/api.models';
import { ImagenService } from '../../core/services/imagen.service';
import { CatalogoService, ProductoService } from '../../core/services/producto.service';
import { EtapaService, VariedadService } from '../../core/services/variedad.service';
import { EmptyStateComponent } from '../../shared/ui/empty-state.component';
import { IconComponent } from '../../shared/ui/icon.component';
import { ImagenComponent } from '../../shared/ui/imagen.component';
import { ProductCardComponent } from '../../shared/ui/product-card.component';
import { GaleriaMangoComponent } from './galeria-mango.component';

interface GuiaEtapa {
  readonly meses: string;
}

interface EtapaCampana {
  readonly id: number;
  readonly nombre: string;
  readonly meses: string;
  readonly icono: string;
  readonly descripcion: string;
  /** Fase fisiológica real de la etapa (la usa el backend para agrupar insumos). */
  readonly fase: FaseFisiologica | null;
  readonly imagenUrl: string | null;
  readonly recomendacionesGenerales: string | null;
  readonly erroresComunes: string | null;
  readonly insumosRecomendados: readonly number[];
}

interface PlagaTarjeta {
  readonly id: number;
  readonly nombre: string;
  /** Tipo real del registro: Plaga, Enfermedad o Carencia Nutricional. */
  readonly tipo: string;
  readonly icono: string;
  readonly riesgo: string;
  readonly riesgoClase: 'alto' | 'medio' | 'bajo';
  readonly sintomas: string;
  /** Foto de referencia registrada en el backend (null si no hay). */
  readonly imagen: string | null;
}

interface DatoHome {
  readonly valor: number;
  readonly etiqueta: string;
}

/**
 * Calendario referencial de la campaña Kent.
 *
 * Solo guarda los meses de cada etapa para no duplicar datos que ya vienen
 * del backend (descripción y fase fisiológica) ni recargar la portada.
 */
const GUIA_ETAPAS: Record<string, GuiaEtapa> = {
  Brotación: { meses: 'Feb – Abr' },
  Floración: { meses: 'May – Jun' },
  'Cuajado de fruto': { meses: 'Jun – Jul' },
  'Desarrollo de fruto': { meses: 'Ago – Oct' },
  'Maduración y cosecha': { meses: 'Oct – Ene' },
};

/**
 * Landing de AgroCorp Piura.
 *
 * La vista vive en `home.page.html` y los estilos en `home.page.css`; este
 * archivo solo resuelve datos y estado. Se reutilizan las tarjetas y los
 * estados compartidos (`app-product-card`, `app-empty-state`, etc.) para no
 * duplicar presentación, y se trabaja con signals + `OnPush` para que la
 * detección de cambios sea explícita y barata.
 *
 * Contenido agronómico: Manual de manejo agronómico de plantaciones del mango
 * peruano (variedad Kent, APEM). Los datos de variedades, etapas, plagas e
 * insumos provienen del backend; no se inventan cifras, stock ni productos.
 */
@Component({
  selector: 'app-home-page',
  standalone: true,
  imports: [
    RouterLink,
    ProductCardComponent,
    GaleriaMangoComponent,
    EmptyStateComponent,
    IconComponent,
    ImagenComponent,
  ],
  templateUrl: './home.page.html',
  styleUrl: './home.page.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HomePage implements OnInit {
  private readonly variedadService = inject(VariedadService);
  private readonly etapaService = inject(EtapaService);
  private readonly productoService = inject(ProductoService);
  private readonly catalogoService = inject(CatalogoService);
  private readonly router = inject(Router);

  readonly img = inject(ImagenService);

  /** Texto del buscador del hero (fase 3). */
  readonly busqueda = signal('');

  /** Categorías rápidas bajo el buscador del hero (taxonomía real del catálogo). */
  readonly categoriasRapidas = CATEGORIAS_CATALOGO.slice(0, 4);

  readonly whatsappUrl = WHATSAPP_URL;

  readonly variedades = signal<readonly VariedadMango[]>([]);
  readonly productos = signal<readonly ProductoQuimico[]>([]);
  readonly etapas = signal<readonly EtapaFenologica[]>([]);
  readonly plagas = signal<readonly PlagaEnfermedad[]>([]);

  readonly cargandoVariedades = signal(true);
  readonly cargandoProductos = signal(true);
  readonly cargandoEtapas = signal(true);
  readonly cargandoPlagas = signal(true);

  readonly variedadesMango = computed(() => this.variedades().slice(0, 3));

  readonly etapasCampana = computed<readonly EtapaCampana[]>(() => {
    const todas = this.etapas();
    const kent = todas.filter((etapa) => etapa.nombreVariedad === 'Kent');
    // Si el backend aún no tiene la variedad Kent, la campaña cae al
    // catálogo completo de etapas (mismo criterio que /etapas/campana-mango).
    const base = (kent.length > 0 ? kent : todas)
      .slice()
      .sort((a, b) => (a.orden ?? 0) - (b.orden ?? 0));

    return base.map((etapa) => ({
      id: etapa.id,
      nombre: etapa.nombreEtapa,
      meses: GUIA_ETAPAS[etapa.nombreEtapa]?.meses ?? 'Según monitoreo',
      icono: this.iconoEtapa(etapa.nombreEtapa),
      fase: etapa.faseFisiologica ?? null,
      descripcion:
        etapa.descripcion ??
        'Etapa registrada en la plataforma; revisa el manejo recomendado con un agrónomo.',
      imagenUrl: etapa.imagenUrl ?? null,
      recomendacionesGenerales: etapa.recomendacionesGenerales ?? null,
      erroresComunes: etapa.erroresComunes ?? null,
      insumosRecomendados: etapa.insumosRecomendados ?? [],
    }));
  });

  readonly etapaSeleccionadaId = signal<number | null>(null);

  readonly etapaSeleccionada = computed(() => {
    const etapas = this.etapasCampana();
    return etapas.find((etapa) => etapa.id === this.etapaSeleccionadaId()) ?? etapas[0] ?? null;
  });

  /**
   * Insumos de la etapa seleccionada.
   *
   * Prioriza la relación real etapa ↔ insumo (`etapasIds`). Mientras el backend
   * no asigne esa relación, cae en la fase fisiológica de la etapa, que sí está
   * en ambos lados (etapa.faseFisiologica ↔ producto.etapaFisiologicaIdeal),
   * para no mostrar una grilla vacía con datos que sí existen.
   */
  readonly productosEtapa = computed(() => {
    const etapa = this.etapaSeleccionada();
    if (!etapa) {
      return [];
    }

    const productos = this.productos();
    const recomendados = etapa.insumosRecomendados;
    const porEtapa = productos.filter(
      (producto) =>
        recomendados.includes(producto.id) || (producto.etapasIds ?? []).includes(etapa.id),
    );
    const base =
      porEtapa.length > 0 || !etapa.fase
        ? porEtapa
        : productos.filter((producto) => producto.etapaFisiologicaIdeal === etapa.fase);

    return base.slice(0, 4);
  });

  readonly plagasDestacadas = computed<readonly PlagaTarjeta[]>(() => {
    const prioridad: Record<NivelRiesgo, number> = { ALTO: 0, MEDIO: 1, BAJO: 2 };

    return [...this.plagas()]
      .sort(
        (a, b) =>
          prioridad[a.nivelRiesgo ?? 'BAJO'] - prioridad[b.nivelRiesgo ?? 'BAJO'],
      )
      .slice(0, 3)
      .map((plaga) => ({
        id: plaga.id,
        nombre: plaga.nombre,
        tipo: plaga.tipo,
        icono: this.iconoPlaga(plaga.tipo),
        riesgo: this.etiquetaRiesgo(plaga.nivelRiesgo),
        riesgoClase: this.claseRiesgo(plaga.nivelRiesgo),
        sintomas:
          plaga.sintomasDescripcion ??
          'Síntoma por confirmar en campo con un especialista.',
        imagen: plaga.imagenReferencia,
      }));
  });

  /** Portada editorial del home: amanecer dorado en un huerto de mango de Piura. */
  readonly imagenPortada = computed(() => 'assets/img/portada/amanecer-dorado-mango.jpg');

  readonly textoImagenPortada = computed(
    () =>
      'Amanecer dorado en un huerto de mango de Piura: un productor revisa el cultivo con una tableta mientras el riego se activa entre las hileras',
  );

  ngOnInit(): void {
    this.variedadService
      .listar()
      .pipe(finalize(() => this.cargandoVariedades.set(false)))
      .subscribe({
        next: (data) => this.variedades.set(data),
        error: () => this.variedades.set([]),
      });

    this.productoService
      .listar({ soloConStock: true })
      .pipe(finalize(() => this.cargandoProductos.set(false)))
      .subscribe({
        next: (data) => this.productos.set(data),
        error: () => this.productos.set([]),
      });

    this.etapaService
      .campanaMango()
      .pipe(
        map((respuesta) => respuesta.etapas ?? []),
        // Compatibilidad: si el endpoint nuevo no responde, usa el listado plano.
        catchError(() => this.etapaService.listar().pipe(catchError(() => of([])))),
        finalize(() => this.cargandoEtapas.set(false)),
      )
      .subscribe({
        next: (data) => this.etapas.set(data),
        error: () => this.etapas.set([]),
      });

    this.catalogoService
      .listarPlagas()
      .pipe(finalize(() => this.cargandoPlagas.set(false)))
      .subscribe({
        next: (data) => this.plagas.set(data),
        error: () => this.plagas.set([]),
      });
  }

  seleccionarEtapa(id: number): void {
    this.etapaSeleccionadaId.set(id);
  }

  /**
   * Foto de la variedad Kent registrada en el backend. Si la etapa trae su
   * propia ilustración (`imagenUrl`), el home prioriza esa imagen de etapa;
   * esta foto queda como respaldo cuando la etapa no tiene imagen.
   */
  readonly fotoKent = computed(() => {
    const kent = this.variedades().find((v) => v.nombre.toLowerCase().includes('kent'));
    return kent?.imagenPerfil ?? null;
  });

  /**
   * Cifras de la franja de confianza: solo conteos de lo que el backend ya
   * entregó a esta página (nunca cifras de marketing inventadas).
   */
  readonly datosReales = computed<DatoHome[]>(() => {
    const datos: DatoHome[] = [];
    // `productos` se carga con soloConStock=true (ver ngOnInit).
    if (this.productos().length > 0) {
      datos.push({ valor: this.productos().length, etiqueta: 'Insumos con stock' });
    }
    if (this.variedades().length > 0) {
      datos.push({ valor: this.variedades().length, etiqueta: 'Variedades de mango' });
    }
    if (this.etapasCampana().length > 0) {
      datos.push({ valor: this.etapasCampana().length, etiqueta: 'Etapas de campaña Kent' });
    }
    if (this.plagas().length > 0) {
      datos.push({ valor: this.plagas().length, etiqueta: 'Plagas y enfermedades' });
    }
    return datos;
  });

  /** Buscador del hero: lleva el término al catálogo (`?q=` lo lee /insumos). */
  buscarEnCatalogo(): void {
    const termino = this.busqueda().trim();
    void this.router.navigate(['/insumos'], {
      queryParams: termino ? { q: termino } : {},
    });
  }

  private iconoEtapa(nombre: string): string {
    const iconos: Record<string, string> = {
      Brotación: 'sprout',
      Floración: 'sun',
      'Cuajado de fruto': 'mango',
      'Desarrollo de fruto': 'trending-up',
      'Maduración y cosecha': 'package',
    };
    return iconos[nombre] ?? 'leaf';
  }

  /** Icono según el tipo real del registro de sanidad. */
  private iconoPlaga(tipo: string): string {
    const normalizado = (tipo ?? '').toLowerCase();
    if (normalizado.includes('plaga')) {
      return 'bug';
    }
    if (normalizado.includes('carencia')) {
      return 'leaf';
    }
    if (normalizado.includes('enfermedad')) {
      return 'alert';
    }
    return 'shield';
  }

  private etiquetaRiesgo(nivel: NivelRiesgo | null): string {
    switch (nivel) {
      case 'ALTO':
        return 'Riesgo alto';
      case 'MEDIO':
        return 'Riesgo medio';
      case 'BAJO':
        return 'Riesgo bajo';
      default:
        return 'Por evaluar';
    }
  }

  private claseRiesgo(nivel: NivelRiesgo | null): 'alto' | 'medio' | 'bajo' {
    switch (nivel) {
      case 'ALTO':
        return 'alto';
      case 'MEDIO':
        return 'medio';
      default:
        return 'bajo';
    }
  }
}
