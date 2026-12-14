import { CategoriaInsumo } from '../models/api.models';

/**
 * Taxonomía visible del catálogo.
 *
 * Las categorías son exactamente las del enum `CategoriaInsumo` del backend.
 * La agrupación por aplicación es solo una ayuda de navegación: no crea
 * categorías nuevas ni altera los filtros que acepta la API.
 */
export interface CategoriaCatalogo {
  valor: CategoriaInsumo;
  etiqueta: string;
  descripcion: string;
  icono: string;
}

export const CATEGORIAS_CATALOGO: CategoriaCatalogo[] = [
  {
    valor: 'NITROGENADO',
    etiqueta: 'Nitrogenados',
    descripcion: 'Para arranque vegetativo y desarrollo de follaje.',
    icono: 'trending-up',
  },
  {
    valor: 'POTASICO',
    etiqueta: 'Potásicos',
    descripcion: 'Apoyo en llenado de fruto y calidad de cosecha.',
    icono: 'flask',
  },
  {
    valor: 'FOSFORADO',
    etiqueta: 'Fosforados',
    descripcion: 'Enraizamiento y bases para la floración.',
    icono: 'layers',
  },
  {
    valor: 'FOLIAR',
    etiqueta: 'Foliares',
    descripcion: 'Nutrición complementaria aplicada a la hoja.',
    icono: 'leaf',
  },
  {
    valor: 'MICRONUTRIENTE',
    etiqueta: 'Micronutrientes',
    descripcion: 'Corrección de carencias y equilibrio fino.',
    icono: 'sparkles',
  },
  {
    valor: 'FUNGICIDA',
    etiqueta: 'Fungicidas',
    descripcion: 'Prevención y control de enfermedades.',
    icono: 'shield-check',
  },
  {
    valor: 'INSECTICIDA',
    etiqueta: 'Insecticidas',
    descripcion: 'Manejo de insectos plaga en el cultivo.',
    icono: 'bug',
  },
  {
    valor: 'HERBICIDA',
    etiqueta: 'Herbicidas',
    descripcion: 'Control de malezas en el campo.',
    icono: 'filter',
  },
  {
    valor: 'OTRO',
    etiqueta: 'Otros insumos',
    descripcion: 'Coadyuvantes y productos complementarios.',
    icono: 'package',
  },
];

export const ETIQUETAS_CATEGORIA: Record<string, string> = Object.fromEntries(
  CATEGORIAS_CATALOGO.map((categoria) => [categoria.valor, categoria.etiqueta]),
);

export function etiquetaCategoria(categoria: string | null | undefined): string {
  if (!categoria) {
    return 'Insumo';
  }
  return ETIQUETAS_CATEGORIA[categoria] ?? categoria;
}

/** Agrupación orientativa por forma de aplicación. */
export interface AplicacionCatalogo {
  id: 'suelo' | 'foliar' | 'fertirriego';
  etiqueta: string;
  descripcion: string;
  icono: string;
  categorias: CategoriaInsumo[];
  nota: string;
}

export const APLICACIONES_CATALOGO: AplicacionCatalogo[] = [
  {
    id: 'suelo',
    etiqueta: 'Suelo',
    descripcion: 'Fertilización de fondo y mantenimiento en la zona radicular.',
    icono: 'layers',
    categorias: ['NITROGENADO', 'FOSFORADO', 'POTASICO'],
    nota: 'Agrupación orientativa. Confirma la dosis y la compatibilidad en la ficha técnica.',
  },
  {
    id: 'foliar',
    etiqueta: 'Foliar',
    descripcion: 'Aplicaciones dirigidas a hojas y momentos de alta demanda.',
    icono: 'leaf',
    categorias: ['FOLIAR', 'MICRONUTRIENTE'],
    nota: 'Agrupación orientativa. La etapa del cultivo define la conveniencia de la aplicación.',
  },
  {
    id: 'fertirriego',
    etiqueta: 'Fertirriego',
    descripcion: 'Nutrición disuelta en el agua, según solubilidad del producto.',
    icono: 'droplet',
    categorias: ['POTASICO', 'FOLIAR', 'MICRONUTRIENTE'],
    nota: 'Agrupación orientativa. Verifica solubilidad, compatibilidad y calidad del agua.',
  },
];

export function categoriasDeAplicacion(id: string | null | undefined): CategoriaInsumo[] {
  return APLICACIONES_CATALOGO.find((aplicacion) => aplicacion.id === id)?.categorias ?? [];
}

export function etiquetaAplicacion(id: string | null | undefined): string {
  return APLICACIONES_CATALOGO.find((aplicacion) => aplicacion.id === id)?.etiqueta ?? '';
}

/** Zonas productivas de Piura, con información referencial y editable. */
export interface ZonaProductiva {
  id: string;
  nombre: string;
  resumen: string;
  cultivos: string[];
  temporada: string;
  necesidades: string[];
  nota: string;
}

export const ZONAS_PRODUCTIVAS: ZonaProductiva[] = [
  {
    id: 'san-lorenzo',
    nombre: 'San Lorenzo',
    resumen: 'Zona frutícola del Bajo Piura, con parcelas de mango Kent, Edward y Haden.',
    cultivos: ['Mango Kent', 'Mango Edward', 'Mango Haden'],
    temporada:
      'Campaña de mango según la floración de cada fundo y el manejo de la parcela.',
    necesidades: [
      'Riego eficiente en suelos arenosos',
      'Nutrición potásica durante el llenado de fruto',
      'Monitoreo de mosca de la fruta y trips',
    ],
    nota: 'Información referencial. El calendario y las dosis se confirman con evaluación de campo.',
  },
  {
    id: 'chira-sullana',
    nombre: 'Chira – Sullana',
    resumen: 'Corredor frutícola del norte de Piura, con mango de exportación y alta demanda de manejo técnico.',
    cultivos: ['Mango Kent', 'Mango Edward', 'Mango Haden'],
    temporada:
      'Campaña de mango sujeta al manejo y a la floración de cada fundo.',
    necesidades: [
      'Nutrición balanceada para mango de exportación',
      'Manejo preventivo de antracnosis y oídio',
      'Control de salinidad y calidad del agua de riego',
    ],
    nota: 'Información referencial. Ajusta el plan según el análisis de suelo y agua de tu parcela.',
  },
  {
    id: 'medio-piura',
    nombre: 'Medio Piura',
    resumen: 'Zona de mango con ventanas de campaña marcadas por la disponibilidad de agua.',
    cultivos: ['Mango Kent', 'Mango Edward', 'Mango Haden'],
    temporada:
      'Campaña de mango según disponibilidad de agua y estado de los reservorios.',
    necesidades: [
      'Riego controlado en época de estiaje',
      'Fertilización foliar en floración y cuajado',
      'Monitoreo de plagas en brotes nuevos',
    ],
    nota: 'Información referencial. Valida el calendario con tu comité de regantes y un agrónomo.',
  },
  {
    id: 'bajo-piura',
    nombre: 'Bajo Piura',
    resumen: 'Zona mangüera del Bajo Piura, con suelos que requieren manejo cuidadoso de sales.',
    cultivos: ['Mango Kent', 'Mango Edward'],
    temporada:
      'Campaña de mango sujeta al calendario de manejo y a la disponibilidad de agua.',
    necesidades: [
      'Manejo de suelos salinos y drenaje',
      'Nutrición potásica durante el llenado de fruto',
      'Monitoreo de mosca de la fruta y trips',
    ],
    nota: 'Información referencial. La recomendación final depende del análisis de suelo y del cultivo.',
  },
];
