import Foundation

/// Configuración estática de la aplicación.
///
/// La URL base se lee de `Info.plist` (clave `API_BASE_URL`) para no recompilar
/// al cambiar entre simulador (`localhost`) y iPhone físico (IP del Mac).
enum AppConfig {

    static let baseURL: URL = {
        guard
            let raw = Bundle.main.object(forInfoDictionaryKey: "API_BASE_URL") as? String,
            let url = URL(string: raw)
        else {
            fatalError("API_BASE_URL ausente o inválida en Info.plist")
        }
        return url
    }()

    static let appName = "AgroCorp Mango"
    static let moneda = "PEN"

    /// Cada cuánto se consulta el estado del pago mientras está en verificación.
    static let pollingPagoSegundos: UInt64 = 5

    /// Refresco del catálogo en segundo plano.
    static let refrescoCatalogoSegundos: TimeInterval = 300
}
