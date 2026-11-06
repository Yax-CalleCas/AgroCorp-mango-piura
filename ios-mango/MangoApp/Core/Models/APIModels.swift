import Foundation

// ============================================================================
// Contratos de la API. Replican los DTOs reales de Spring Boot.
// Todos los campos opcionales existen porque el backend puede no enviarlos
// (compatibilidad hacia atrás, regla R3 del backend).
// ============================================================================

// MARK: - Autenticación

struct LoginRequest: Encodable, Sendable {
    let email: String
    let password: String
}

struct RegisterRequest: Encodable, Sendable {
    let nombre: String
    let email: String
    let password: String
    let telefono: String?
}

struct AuthResponse: Decodable, Sendable {
    let accessToken: String
    let tokenType: String
    let usuario: Usuario
}

struct Usuario: Decodable, Identifiable, Equatable, Sendable {
    let id: Int
    let nombre: String
    let email: String
    let imagenPerfil: String?
    let telefono: String?
    let activo: Bool
    let fechaRegistro: String?
    let rol: Rol

    var esAdmin: Bool { rol.nombre == "ADMIN" }
    var esCajero: Bool { rol.nombre == "CAJERO" }
    var puedeConciliar: Bool { esAdmin || esCajero }
}

struct Rol: Decodable, Equatable, Sendable {
    let id: Int
    let nombre: String
}

// MARK: - Catálogo agronómico

struct ProductoQuimico: Decodable, Identifiable, Equatable, Sendable {
    let id: Int
    let nombre: String
    let tipo: String?
    let categoria: String?
    let composicion: String?
    let presentacion: String?
    let unidadMedida: String?
    let dosisRecomendada: String?
    let etapaFisiologicaIdeal: String?
    let descripcion: String?
    let precio: Decimal
    /// Decimal en el backend (2.5 L es válido).
    let stock: Decimal
    let unidadesPorPresentacion: Decimal?
    let activo: Bool?
    let imagenUrl: String?
    let plagasIds: [Int]
    let plagasNombres: [String]
    let etapasIds: [Int]
    let etapasNombres: [String]

    var factor: Decimal { unidadesPorPresentacion ?? 1 }
    var sinStock: Bool { stock <= 0 }

    /// Presentaciones enteras que se pueden comprar con el stock actual.
    var presentacionesDisponibles: Int {
        guard factor > 0 else { return 0 }
        let valor = NSDecimalNumber(decimal: stock / factor).doubleValue
        return max(0, Int(valor.rounded(.down)))
    }
}

struct VariedadMango: Decodable, Identifiable, Equatable, Sendable {
    let id: Int
    let nombre: String
    let descripcion: String?
    let imagenPerfil: String?
    let caracteristicasClimaticas: String?
    let origen: String?
    let temporada: String?
    let dulzor: Int?
    let acidez: Int?
    let fibra: Int?
    let aroma: Int?
    let totalEtapas: Int
}

struct EtapaFenologica: Decodable, Identifiable, Equatable, Sendable {
    let id: Int
    let variedadId: Int
    let nombreVariedad: String
    let nombreEtapa: String
    let faseFisiologica: String
    let descripcion: String?
    let recomendacionesRiego: String?
    let orden: Int?
    let diasDuracion: Int?
}

struct PlagaEnfermedad: Decodable, Identifiable, Equatable, Sendable {
    let id: Int
    let nombre: String
    let tipo: String
    let sintomasDescripcion: String?
    let imagenReferencia: String?
    let nivelRiesgo: String?
}

// MARK: - Pedidos

struct Pedido: Decodable, Identifiable, Equatable, Sendable {
    let id: Int
    let clienteId: Int
    let nombreCliente: String
    let fechaCreacion: String?
    let estadoPedido: String
    let subtotal: Decimal
    let igv: Decimal
    let total: Decimal
    let detalles: [DetallePedido]
    let modalidadPago: String?
    let expiraEn: String?
    let pago: Pago?

    var estaPendiente: Bool { estadoPedido == "PENDIENTE" }
    var estaPagado: Bool { estadoPedido == "PAGADO" }
    var esTerminal: Bool { estadoPedido == "ENTREGADO" || estadoPedido == "CANCELADO" }

    /// Verde solo si el backend confirmó el pago.
    var pagoConfirmado: Bool { pago?.estadoPago == "COMPLETADO" }
}

struct DetallePedido: Decodable, Identifiable, Equatable, Sendable {
    let id: Int
    let productoId: Int
    let nombreProducto: String
    let cantidad: Int
    let precioUnitario: Decimal
    let subtotal: Decimal

    // Snapshots históricos (BR-P22): no cambian si el producto se edita.
    let unidadMedidaSnapshot: String?
    let presentacionSnapshot: String?
    let unidadesPorPresentacion: Decimal?
    let cantidadUnidadBase: Decimal?
}

struct ItemPedidoRequest: Encodable, Sendable {
    let productoId: Int
    let cantidad: Int
}

struct PedidoRequest: Encodable, Sendable {
    let items: [ItemPedidoRequest]
}

// MARK: - Pagos

struct Pago: Decodable, Identifiable, Equatable, Sendable {
    let id: Int
    let pedidoId: Int
    let metodoPago: String
    let proveedor: String?
    let monto: Decimal
    let montoEsperado: Decimal?
    let montoRecibido: Decimal?
    let moneda: String?
    let estadoPago: String
    let codigoOperacion: String?
    let referenciaQr: String?
    let qrExpiraEn: String?
    let verificadoPor: Int?
    let verificadoEn: String?
    let motivoRechazo: String?
    let observacion: String?
    let fechaPago: String?
    let eventos: [PagoEvento]?

    var estaEnVerificacion: Bool { estadoPago == "EN_VERIFICACION" }
    var fueRechazado: Bool { estadoPago == "RECHAZADO" }
    var expirado: Bool { estadoPago == "EXPIRADO" }
    var completo: Bool { estadoPago == "COMPLETADO" }
}

struct PagoEvento: Decodable, Identifiable, Equatable, Sendable {
    let id: Int
    let pagoId: Int
    let estadoAnterior: String?
    let estadoNuevo: String
    let monto: Decimal?
    let motivo: String?
    let actorId: Int?
    let actorRol: String?
    let creadoEn: String?
}

// MARK: - Intención de pago

struct PagoIntencionRequest: Encodable, Sendable {
    let modalidadPago: String
    let proveedor: String?
}

struct PagoIntencionResponse: Decodable, Sendable {
    let pagoId: Int
    let modalidadPago: String
    let estadoPago: String
    let montoEsperado: Decimal
    let moneda: String
    let instrucciones: String?
    let qr: QrPago?
    let pedido: PedidoResumenPago
}

struct QrPago: Decodable, Sendable {
    let imagenBase64: String
    let payload: String
    let referencia: String
    let expiraEn: String
}

struct PedidoResumenPago: Decodable, Sendable {
    let id: Int
    let estadoPedido: String
    let subtotal: Decimal?
    let igv: Decimal?
    let total: Decimal?
}

struct PagoConfirmarRequest: Encodable, Sendable {
    let codigoOperacion: String
    let montoDeclarado: Decimal
    let referenciaQr: String
}

// MARK: - Administración

struct Dashboard: Decodable, Sendable {
    let totalUsuarios: Int
    let totalProductos: Int
    let totalPedidos: Int
    let pedidosPendientes: Int
    let ventasTotales: Decimal
    let promedioCalificaciones: Double
    let pedidosPorEstado: [String: Int]
    let productosStockBajo: Int
}

struct BloqueoCuenta: Decodable, Sendable {
    let usuarioId: Int
    let email: String
    let nombre: String
    let intentosFallidos: Int
    let nivelBloqueo: Int
    let bloqueado: Bool
    let bloqueadoHasta: String?
    let reintentarEnSegundos: Int?
    let ultimoLogin: String?
}

struct AprobarPagoRequest: Encodable, Sendable {
    let codigoOperacion: String?
    let montoRecibido: Decimal
    let observacion: String?
}

struct RechazarPagoRequest: Encodable, Sendable {
    let motivo: String
    let observacion: String?
}

struct ConfirmarTiendaRequest: Encodable, Sendable {
    let observacion: String?
}
