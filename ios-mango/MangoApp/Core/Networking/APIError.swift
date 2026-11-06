import Foundation

/// Error de red o de negocio devuelto por la API.
///
/// Refleja `ErrorResponseDto` del backend, que añade `motivo`, montos y datos
/// de bloqueo sin romper el contrato anterior.
struct APIError: Error, Decodable, LocalizedError {

    let status: Int
    let error: String?
    let message: String
    let path: String?
    let motivo: String?
    let montoEsperado: Decimal?
    let montoRecibido: Decimal?
    let moneda: String?
    let pedidoId: Int?
    let accionSugerida: String?
    let reintentarEnSegundos: Int?
    let bloqueadoHasta: String?
    let nivel: Int?
    let intentosRestantes: Int?
    let correlationId: String?

    var errorDescription: String? { message }

    /// Bloqueo temporal de cuenta (HTTP 429).
    var esBloqueo: Bool { status == 429 }

    /// Rechazo de pago por monto u otro motivo de negocio (HTTP 409).
    var esRechazoDePago: Bool { status == 409 }

    /// Credenciales inválidas (HTTP 401) con intentos restantes.
    var esCredencialesInvalidas: Bool { status == 401 }

    static func transporte(_ mensaje: String) -> APIError {
        APIError(status: 0, error: "SIN_CONEXION", message: mensaje, path: nil,
                 motivo: nil, montoEsperado: nil, montoRecibido: nil, moneda: nil,
                 pedidoId: nil, accionSugerida: nil, reintentarEnSegundos: nil,
                 bloqueadoHasta: nil, nivel: nil, intentosRestantes: nil,
                 correlationId: nil)
    }

    static func decodificacion(_ mensaje: String) -> APIError {
        APIError(status: -1, error: "RESPUESTA_INVALIDA", message: mensaje, path: nil,
                 motivo: nil, montoEsperado: nil, montoRecibido: nil, moneda: nil,
                 pedidoId: nil, accionSugerida: nil, reintentarEnSegundos: nil,
                 bloqueadoHasta: nil, nivel: nil, intentosRestantes: nil,
                 correlationId: nil)
    }
}
