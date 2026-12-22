/**
 * Contratos de la API REST (Spring Boot :8081).
 * Cada interfaz refleja un DTO del backend; no se inventan campos.
 *
 * Los campos marcados como "Añadido" son parte del nuevo contrato de pagos con
 * QR y bloqueo de cuentas. Todos son opcionales donde el backend puede no
 * enviarlos, para que la migración no rompa pantallas antiguas.
 */

export type Rol = 'VISITANTE' | 'CLIENTE' | 'AGRONOMO' | 'ADMIN' | 'CAJERO';

export type FaseFisiologica = 'ESTRES_NECESARIO' | 'ENERGIA_BALANCE';

export type EstadoPedido =
  | 'PENDIENTE'
  | 'PAGADO'
  | 'EN_PROCESO'
  | 'ENVIADO'
  | 'ENTREGADO'
  | 'CANCELADO';

/** Añadidos: EN_VERIFICACION y EXPIRADO. */
export type EstadoPago =
  | 'PENDIENTE'
  | 'EN_VERIFICACION'
  | 'COMPLETADO'
  | 'RECHAZADO'
  | 'EXPIRADO'
  | 'REEMBOLSADO';

/** Modalidades cerradas (BR-P01). */
export type ModalidadPago = 'TRANSFERENCIA_QR' | 'PAGO_EN_TIENDA';

/** N10: datos de entrega y comprobante del pedido. */
export type ModoEntrega = 'RECOJO' | 'ENVIO';
export type TipoComprobante = 'BOLETA' | 'FACTURA';

/** Respuesta de GET /api/pagos/metodos (S1/C4). */
export interface MetodoPagoDisponible {
  codigo: ModalidadPago | string;
  disponible: boolean;
  descripcion: string | null;
}

export interface MetodosPagoResponse {
  transferenciaQrDisponible: boolean;
  metodos: MetodoPagoDisponible[];
}

/** Fila de la cola de caja (S4/F1): pago en tienda pendiente de cobro. */
export interface PagoCaja {
  pagoId: number;
  pedidoId: number;
  clienteNombre: string;
  clienteEmail: string;
  estadoPago: EstadoPago;
  metodoPago: string;
  total: number;
  montoEsperado: number;
  fechaPago: string | null;
  expiraEn: string | null;
  modoEntrega: ModoEntrega | null;
  direccionEntrega: string | null;
  tipoComprobante: TipoComprobante | null;
  documentoReceptor: string | null;
  razonSocial: string | null;
}

export type ProveedorPago = 'BANCO' | 'YAPE' | 'PLIN' | 'CAJA' | 'TARJETA';

/** Motivos normalizados del backend. */
export type MotivoRechazoPago =
  | 'MONTO_NO_COINCIDE'
  | 'QR_EXPIRADO'
  | 'CODIGO_DUPLICADO'
  | 'ORDEN_INVALIDA'
  | 'NO_VERIFICABLE'
  | 'PROVEEDOR_ERROR'
  | 'MONEDA_INVALIDA'
  | 'REFERENCIA_INVALIDA'
  | 'ESTADO_PAGO_INVALIDO'
  | 'PEDIDO_CANCELADO';

export type CategoriaInsumo =
  | 'NITROGENADO'
  | 'POTASICO'
  | 'FOSFORADO'
  | 'FOLIAR'
  | 'MICRONUTRIENTE'
  | 'FUNGICIDA'
  | 'INSECTICIDA'
  | 'HERBICIDA'
  | 'OTRO';

export type NivelRiesgo = 'BAJO' | 'MEDIO' | 'ALTO';

export type UnidadMedida = 'KG' | 'G' | 'TM' | 'L' | 'ML' | 'UNIDAD';

/* ---------------- Autenticación ---------------- */

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  nombre: string;
  email: string;
  password: string;
  telefono?: string;
  imagenPerfil?: string;
}

export interface RolDto {
  id: number;
  nombre: Rol;
}

export interface UsuarioResponse {
  id: number;
  nombre: string;
  email: string;
  imagenPerfil: string | null;
  telefono: string | null;
  activo: boolean;
  fechaRegistro: string | null;
  rol: RolDto;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  usuario: UsuarioResponse;
}

/** H15: respuesta neutra del registro (sin token ni datos de usuario). */
export interface RegistroResponse {
  mensaje: string;
}

/** Añadido: estado de bloqueo progresivo (BR-A13). */
export interface BloqueoCuenta {
  usuarioId: number;
  email: string;
  nombre: string;
  intentosFallidos: number;
  nivelBloqueo: number;
  bloqueado: boolean;
  bloqueadoHasta: string | null;
  reintentarEnSegundos: number | null;
  ultimoLogin: string | null;
  bloqueadoPor?: string | null;
  motivo?: string | null;
}

/* ---------------- Catálogo agronómico ---------------- */

export interface VariedadMango {
  id: number;
  nombre: string;
  descripcion: string | null;
  imagenPerfil: string | null;
  caracteristicasClimaticas: string | null;
  origen: string | null;
  temporada: string | null;
  dulzor: number | null;
  acidez: number | null;
  fibra: number | null;
  aroma: number | null;
  totalEtapas: number;
}

export interface VariedadRequest {
  nombre: string;
  descripcion?: string;
  imagenPerfil?: string;
  caracteristicasClimaticas?: string;
  origen?: string;
  temporada?: string;
  dulzor?: number;
  acidez?: number;
  fibra?: number;
  aroma?: number;
}

export interface EtapaFenologica {
  id: number;
  variedadId: number;
  nombreVariedad: string;
  nombreEtapa: string;
  /** Código operativo estable (BR-FLO01); puede no estar registrado. */
  codigo?: string | null;
  faseFisiologica: FaseFisiologica;
  descripcion: string | null;
  recomendacionesRiego: string | null;
  orden: number | null;
  diasDuracion: number | null;
  /** Ilustración de la etapa; null si no hay imagen registrada. */
  imagenUrl?: string | null;
  /** Recomendaciones clave de la etapa; null si no hay registro. */
  recomendacionesGenerales?: string | null;
  /** Errores comunes a evitar; null si no hay registro. */
  erroresComunes?: string | null;
  /** IDs de insumos vinculados a la etapa (vacío si no hay). */
  insumosRecomendados?: number[] | null;
}

/** Respuesta de GET /api/etapas/campana-mango. */
export interface CampanaMangoResponse {
  etapas: EtapaFenologica[];
}

export interface EtapaRequest {
  variedadId: number;
  nombreEtapa: string;
  faseFisiologica: FaseFisiologica;
  descripcion?: string;
  recomendacionesRiego?: string;
  imagenUrl?: string;
  recomendacionesGenerales?: string;
  erroresComunes?: string;
  orden?: number;
  diasDuracion?: number;
}

/** Respuesta de POST /api/imagenes/{carpeta} al subir una imagen desde el equipo. */
export interface ImagenSubida {
  /** Ruta pública relativa al backend, ej. "/img/etapas/8f3c.jpg". */
  url: string;
  nombre: string;
  bytes: number;
  tipo: string;
}

export interface PlagaEnfermedad {
  id: number;
  nombre: string;
  tipo: string;
  sintomasDescripcion: string | null;
  imagenReferencia: string | null;
  nivelRiesgo: NivelRiesgo | null;
}

export interface PlagaRequest {
  nombre: string;
  tipo: string;
  sintomasDescripcion?: string;
  imagenReferencia?: string;
  nivelRiesgo?: NivelRiesgo;
}

/* ---------------- Insumos ---------------- */

export interface ProductoQuimico {
  id: number;
  nombre: string;
  tipo: string | null;
  categoria: CategoriaInsumo | null;
  composicion: string | null;
  presentacion: string | null;
  /** Tamaño legible de la presentación (ej. "25 kg", "1 L"); null si no aplica. */
  tamanioPresentacion?: string | null;
  /** Empaque principal (ej. "Bolsa", "Bidón"); null si no aplica. */
  presentacionPrincipal?: string | null;
  unidadMedida: string | null;
  dosisRecomendada: string | null;
  etapaFisiologicaIdeal: FaseFisiologica | null;
  descripcion: string | null;
  precio: number;
  /** Añadido: ahora es decimal (2.5 L es válido). */
  stock: number;
  /** Añadido: unidades base por presentación (null = 1). */
  unidadesPorPresentacion: number | null;
  activo: boolean | null;
  imagenUrl: string | null;
  /** Bloque 4: ficha técnica y datos regulatorios. */
  ingredienteActivo?: string | null;
  registroSenasa?: string | null;
  categoriaToxica?: string | null;
  periodoCarenciaDias?: number | null;
  fichaTecnicaUrl?: string | null;
  hojaSeguridadUrl?: string | null;
  tipoAplicacion?: string | null;
  plagasIds: number[];
  plagasNombres: string[];
  etapasIds: number[];
  etapasNombres: string[];
  /** Formatos comerciales (saco, quintal, bolsa, frasco, sobre...) con precio propio. */
  presentaciones?: Presentacion[];
}

/** Presentación comercial de un insumo, ya con disponibilidad calculada. */
export interface Presentacion {
  /** null en presentaciones heredadas de datos antiguos. */
  id: number | null;
  nombre: string;
  /** Unidades base que contiene (kg, L...). */
  factorBase: number;
  precio: number;
  /** KG, L... */
  unidadBase: string | null;
  /** Saco, Bolsa, Frasco, Sobre... */
  empaque: string;
  /** Presentaciones completas que el stock actual permite comprar. */
  disponibles: number;
}

/** Alta/edición de una presentación desde el panel. */
export interface PresentacionRequest {
  nombre: string;
  factorBase: number;
  precio: number;
  orden?: number;
}

export interface ProductoRequest {
  nombre: string;
  tipo?: string;
  categoria?: CategoriaInsumo;
  composicion?: string;
  presentacion?: string;
  tamanioPresentacion?: string;
  presentacionPrincipal?: string;
  unidadMedida?: string;
  dosisRecomendada?: string;
  etapaFisiologicaIdeal?: FaseFisiologica;
  descripcion?: string;
  precio: number;
  stock: number;
  unidadesPorPresentacion?: number | null;
  imagenUrl?: string;
  /** Bloque 4: ficha técnica y datos regulatorios. */
  ingredienteActivo?: string;
  registroSenasa?: string;
  categoriaToxica?: string;
  periodoCarenciaDias?: number;
  fichaTecnicaUrl?: string;
  hojaSeguridadUrl?: string;
  tipoAplicacion?: string;
  /** null = no modificar; [] = dejar solo la presentación heredada. */
  presentaciones?: PresentacionRequest[] | null;
  /** null = no modificar; [] = vaciar; [ids] = reemplazar. */
  plagasIds?: number[] | null;
  etapasIds?: number[] | null;
}

export interface ProductoFiltros {
  nombre?: string;
  tipo?: string;
  categoria?: string;
  plagaId?: number;
  etapaId?: number;
  faseFisiologica?: string;
  tipoAplicacion?: string;
  soloConStock?: boolean;
}

/* ---------------- Pedidos y pagos ---------------- */

export interface DetallePedido {
  id: number;
  productoId: number;
  nombreProducto: string;
  cantidad: number;
  precioUnitario: number;
  subtotal: number;

  /** Añadidos: snapshot histórico (BR-P22). */
  unidadMedidaSnapshot?: string | null;
  presentacionSnapshot?: string | null;
  unidadesPorPresentacion?: number | null;
  cantidadUnidadBase?: number | null;
}

export interface PagoEvento {
  id: number;
  pagoId: number;
  estadoAnterior: string | null;
  estadoNuevo: string;
  monto: number | null;
  motivo: string | null;
  actorId: number | null;
  actorRol: string | null;
  creadoEn: string | null;
}

export interface Pago {
  id: number;
  pedidoId: number;
  metodoPago: string;
  proveedor?: string | null;
  /** Compatibilidad: monto declarado. */
  monto: number;
  montoEsperado?: number | null;
  montoRecibido?: number | null;
  moneda?: string;
  estadoPago: EstadoPago;
  codigoOperacion: string | null;
  referenciaQr?: string | null;
  qrExpiraEn?: string | null;
  verificadoPor?: number | null;
  verificadoEn?: string | null;
  motivoRechazo?: string | null;
  observacion?: string | null;
  fechaPago: string | null;
  eventos?: PagoEvento[] | null;
}

export interface Pedido {
  id: number;
  clienteId: number;
  nombreCliente: string;
  fechaCreacion: string | null;
  estadoPedido: EstadoPedido;
  subtotal: number;
  igv: number;
  total: number;
  detalles: DetallePedido[];

  /** Añadidos. */
  modalidadPago?: ModalidadPago | null;
  expiraEn?: string | null;
  canceladoEn?: string | null;
  /** N9/N10: entrega, envío y comprobante. */
  modoEntrega?: ModoEntrega | null;
  direccionEntrega?: string | null;
  costoEnvio?: number | null;
  tipoComprobante?: TipoComprobante | null;
  documentoReceptor?: string | null;
  razonSocial?: string | null;
  pago?: Pago | null;
}

export interface ItemPedidoRequest {
  productoId: number;
  cantidad: number;
  /** H01: obligatoria; el precio sale siempre de la presentación elegida. */
  presentacionId: number;
}

export interface PedidoRequest {
  /** Solo lo usa un ADMIN para pedir a nombre de otro cliente. */
  clienteId?: number;
  items: ItemPedidoRequest[];
  /** N10: obligatorios en el alta de pedido. */
  modoEntrega: ModoEntrega;
  direccionEntrega?: string;
  tipoComprobante: TipoComprobante;
  documentoReceptor: string;
  razonSocial?: string;
}

/**
 * @deprecated el nuevo flujo usa POST /pago/intencion sin monto.
 * Se conserva para el wrapper legacy del backend.
 */
export interface QrPago {
  imagenBase64: string;
  payload: string;
  referencia: string;
  expiraEn: string;
}

export interface PagoIntencionRequest {
  modalidadPago: ModalidadPago;
  proveedor?: ProveedorPago;
}

export interface PedidoResumenPago {
  id: number;
  estadoPedido: EstadoPedido;
  subtotal: number | null;
  igv: number | null;
  total: number | null;
}

export interface PagoIntencionResponse {
  pagoId: number;
  modalidadPago: ModalidadPago;
  estadoPago: EstadoPago;
  montoEsperado: number;
  moneda: string;
  instrucciones?: string | null;
  qr?: QrPago | null;
  pedido: PedidoResumenPago;
}

export interface PagoConfirmarRequest {
  codigoOperacion: string;
  montoDeclarado: number;
  referenciaQr: string;
}

export interface AprobarPagoRequest {
  codigoOperacion?: string;
  montoRecibido: number;
  observacion?: string;
}

export interface RechazarPagoRequest {
  motivo: string;
  observacion?: string;
}

/** Añadido: mensaje en DLQ (BR-M12). */
export interface DlqMensaje {
  id: string;
  cola: string;
  routingKey: string | null;
  eventType: string | null;
  motivo: string | null;
  recibidoEn: string | null;
  payload: string | null;
}

/* ---------------- Calificaciones ---------------- */

export interface Calificacion {
  id: number;
  clienteId: number;
  nombreCliente: string;
  pedidoId: number | null;
  puntuacion: number;
  comentario: string | null;
  fechaCalificacion: string | null;
}

/* ---------------- Chatbot ---------------- */

export interface ChatRequest {
  mensaje: string;
}

export type FuenteChat = 'BD_PREDEFINIDA' | 'IA_EXTERNA' | 'FALLBACK_GUIADO';

export interface ProductoRecomendado {
  id: number;
  nombre: string;
  dosisRecomendada: string | null;
  tipo: string | null;
}

export interface ChatResponse {
  respuesta: string;
  fuente: FuenteChat;
  temaDetectado: string | null;
  confianza?: number | null;
  cita?: string | null;
  productos: ProductoRecomendado[] | null;
  tokensConsumidos: number;
  fechaConsulta: string;
}

export interface HistorialChat {
  id: number;
  clienteId: number;
  mensajeUsuario: string;
  respuestaIa: string;
  fuente?: FuenteChat | null;
  temaDetectado?: string | null;
  confianza?: number | null;
  cita?: string | null;
  tokenConsumo: number;
  fechaConsulta: string | null;
}

/* ---------------- Administración ---------------- */

export interface Dashboard {
  totalUsuarios: number;
  totalProductos: number;
  totalPedidos: number;
  pedidosPendientes: number;
  ventasTotales: number;
  promedioCalificaciones: number;
  pedidosPorEstado: Record<string, number>;
  productosStockBajo: number;
}

export interface UsuarioAdmin {
  id: number;
  nombre: string;
  email: string;
  telefono: string | null;
  imagenPerfil: string | null;
  activo: boolean;
  rol: Rol;
  fechaRegistro: string | null;

  /** Añadidos. */
  intentosFallidos?: number | null;
  nivelBloqueo?: number | null;
  bloqueadoHasta?: string | null;
}

/** Alta de usuarios desde el panel de administración. */
export interface CrearUsuarioRequest {
  nombre: string;
  email: string;
  password: string;
  telefono?: string | null;
  rol: Rol;
  activo?: boolean;
}

/* ---------------- Errores ---------------- */

export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors?: Record<string, string>;

  /** Añadidos: trazabilidad y rechazo de pago. */
  correlationId?: string;
  motivo?: string;
  montoEsperado?: number;
  montoRecibido?: number;
  moneda?: string;
  pedidoId?: number;
  accionSugerida?: string;

  /** Añadidos: bloqueo de cuenta. */
  reintentarEnSegundos?: number;
  bloqueadoHasta?: string;
  nivel?: number;
  intentosRestantes?: number;
}
