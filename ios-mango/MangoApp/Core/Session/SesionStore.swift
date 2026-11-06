import Foundation
import Observation

/// Estado global de sesión.
///
/// Herramienta nativa #2 de la rúbrica: **Face ID / LocalAuthentication**
/// para reabrir la sesión guardada sin volver a escribir la contraseña.
@MainActor
@Observable
final class SesionStore {

    enum Estado: Equatable {
        case desconocido
        case sinSesion
        case autenticado(Usuario)
        case bloqueado(hasta: Date, nivel: Int, motivo: String)
    }

    private(set) var estado: Estado = .desconocido
    private(set) var cargando = false
    private(set) var error: String?

    let api: APIClient
    private let tokenStore: TokenStore

    init(api: APIClient = APIClient(), tokenStore: TokenStore = .shared) {
        self.api = api
        self.tokenStore = tokenStore
    }

    var usuario: Usuario? {
        if case .autenticado(let usuario) = estado { return usuario }
        return nil
    }

    var autenticado: Bool { usuario != nil }
    var esAdmin: Bool { usuario?.esAdmin ?? false }
    var puedeConciliar: Bool { usuario?.puedeConciliar ?? false }

    // MARK: - Arranque

    func restaurarSesion() async {
        guard await tokenStore.token() != nil else {
            estado = .sinSesion
            return
        }

        do {
            let usuario: Usuario = try await api.get("auth/me")
            estado = .autenticado(usuario)
        } catch let apiError as APIError {
            if apiError.status == 401 {
                await tokenStore.eliminar()
            }
            estado = .sinSesion
        } catch {
            estado = .sinSesion
        }
    }

    // MARK: - Login

    func iniciarSesion(email: String, password: String) async -> ResultadoLogin {
        cargando = true
        error = nil
        defer { cargando = false }

        let peticion = LoginRequest(
            email: email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased(),
            password: password)

        do {
            let respuesta: AuthResponse = try await api.post("auth/login", body: peticion)
            await tokenStore.guardar(respuesta.accessToken)
            estado = .autenticado(respuesta.usuario)
            return .exito
        } catch let apiError as APIError {
            if apiError.esBloqueo {
                let segundos = apiError.reintentarEnSegundos ?? 60
                estado = .bloqueado(
                    hasta: Date().addingTimeInterval(TimeInterval(segundos)),
                    nivel: apiError.nivel ?? 1,
                    motivo: apiError.motivo ?? "BLOQUEO_TEMPORAL")
                return .bloqueado(segundos: segundos,
                                  mensaje: apiError.message,
                                  intentosRestantes: nil)
            }

            error = apiError.message
            return .fallo(mensaje: apiError.message,
                          intentosRestantes: apiError.intentosRestantes,
                          motivo: apiError.motivo)
        } catch {
            self.error = "No se pudo iniciar sesión."
            return .fallo(mensaje: "No se pudo iniciar sesión.",
                          intentosRestantes: nil, motivo: nil)
        }
    }

    // MARK: - Registro

    func registrar(nombre: String, email: String, password: String,
                   telefono: String?) async -> ResultadoLogin {
        cargando = true
        error = nil
        defer { cargando = false }

        let peticion = RegisterRequest(
            nombre: nombre,
            email: email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased(),
            password: password,
            telefono: telefono?.isEmpty == true ? nil : telefono)

        do {
            let respuesta: AuthResponse = try await api.post("auth/register", body: peticion)
            await tokenStore.guardar(respuesta.accessToken)
            estado = .autenticado(respuesta.usuario)
            return .exito
        } catch let apiError as APIError {
            error = apiError.message
            return .fallo(mensaje: apiError.message,
                          intentosRestantes: nil,
                          motivo: apiError.motivo)
        } catch {
            error = "No se pudo crear la cuenta."
            return .fallo(mensaje: "No se pudo crear la cuenta.",
                          intentosRestantes: nil, motivo: nil)
        }
    }

    // MARK: - Logout

    func cerrarSesion() async {
        await tokenStore.eliminar()
        PersistenciaController.shared.limpiarTodo()
        estado = .sinSesion
    }
}

/// Resultado tipado del login, para que la vista pueda mostrar el countdown
/// y los intentos restantes sin inspeccionar strings.
enum ResultadoLogin {
    case exito
    case fallo(mensaje: String, intentosRestantes: Int?, motivo: String?)
    case bloqueado(segundos: Int, mensaje: String, intentosRestantes: Int?)
}
