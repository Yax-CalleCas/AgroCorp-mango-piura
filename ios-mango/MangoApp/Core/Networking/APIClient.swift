import Foundation

/// Cliente HTTP de la API.
///
/// Responsabilidades:
///  - Adjuntar el JWT en cada petición autenticada.
///  - Propagar `X-Correlation-Id` para trazabilidad con el backend.
///  - Traducir cualquier respuesta no-2xx a `APIError` tipado.
///
/// Es un `actor` para que el acceso al token y a la sesión sea seguro desde
/// tareas concurrentes (polling de pago + navegación del usuario).
actor APIClient {

    private let session: URLSession
    private let decoder: JSONDecoder
    private let encoder: JSONEncoder
    private let tokenStore: TokenStore

    init(tokenStore: TokenStore = .shared) {
        let configuracion = URLSessionConfiguration.default
        configuracion.timeoutIntervalForRequest = 20
        configuracion.timeoutIntervalForResource = 40
        configuracion.waitsForConnectivity = false
        configuracion.requestCachePolicy = .reloadIgnoringLocalCacheData
        self.session = URLSession(configuration: configuracion)

        let decoder = JSONDecoder()
        decoder.keyDecodingStrategy = .useDefaultKeys
        self.decoder = decoder

        let encoder = JSONEncoder()
        encoder.keyEncodingStrategy = .useDefaultKeys
        self.encoder = encoder

        self.tokenStore = tokenStore
    }

    // MARK: - API pública

    func get<T: Decodable & Sendable>(_ path: String, query: [String: String] = [:]) async throws -> T {
        let request = try await construirRequest(method: "GET", path: path, query: query)
        return try await ejecutar(request)
    }

    func post<T: Decodable & Sendable, B: Encodable & Sendable>(_ path: String, body: B) async throws -> T {
        var request = try await construirRequest(method: "POST", path: path)
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = try encoder.encode(body)
        return try await ejecutar(request)
    }

    func post<T: Decodable & Sendable>(_ path: String) async throws -> T {
        let request = try await construirRequest(method: "POST", path: path)
        return try await ejecutar(request)
    }

    func patch<T: Decodable & Sendable>(_ path: String, query: [String: String] = [:]) async throws -> T {
        let request = try await construirRequest(method: "PATCH", path: path, query: query)
        return try await ejecutar(request)
    }

    /// Descarga binaria (por ejemplo el PNG del QR).
    func data(_ path: String) async throws -> Data {
        var request = try await construirRequest(method: "GET", path: path)
        request.setValue("image/png", forHTTPHeaderField: "Accept")

        let (data, response) = try await enviar(request)
        try validar(response: response, data: data)
        return data
    }

    // MARK: - Construcción y ejecución

    private func construirRequest(
        method: String,
        path: String,
        query: [String: String] = [:]
    ) async throws -> URLRequest {

        guard var components = URLComponents(
            url: AppConfig.baseURL.appendingPathComponent(path),
            resolvingAgainstBaseURL: false
        ) else {
            throw APIError.transporte("URL inválida: \(path)")
        }

        if !query.isEmpty {
            components.queryItems = query.map { URLQueryItem(name: $0.key, value: $0.value) }
        }

        guard let url = components.url else {
            throw APIError.transporte("URL inválida: \(path)")
        }

        var request = URLRequest(url: url)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        request.setValue(UUID().uuidString, forHTTPHeaderField: "X-Correlation-Id")

        if let token = await tokenStore.token() {
            request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        }

        return request
    }

    private func ejecutar<T: Decodable & Sendable>(_ request: URLRequest) async throws -> T {
        let (data, response) = try await enviar(request)
        try validar(response: response, data: data)

        do {
            return try decoder.decode(T.self, from: data)
        } catch {
            throw APIError.decodificacion(
                "La respuesta del servidor no tiene el formato esperado.")
        }
    }

    private func enviar(_ request: URLRequest) async throws -> (Data, URLResponse) {
        do {
            return try await session.data(for: request)
        } catch let error as URLError {
            throw APIError.transporte(mensajeTransporte(error))
        } catch {
            throw APIError.transporte("No se pudo conectar con el servidor.")
        }
    }

    private func validar(response: URLResponse, data: Data) throws {
        guard let http = response as? HTTPURLResponse else {
            throw APIError.transporte("Respuesta no HTTP.")
        }

        guard (200..<300).contains(http.statusCode) else {
            if let apiError = try? decoder.decode(APIError.self, from: data) {
                throw apiError
            }
            throw APIError(
                status: http.statusCode,
                error: "ERROR",
                message: mensajeGenerico(http.statusCode),
                path: nil, motivo: nil, montoEsperado: nil, montoRecibido: nil,
                moneda: nil, pedidoId: nil, accionSugerida: nil,
                reintentarEnSegundos: nil, bloqueadoHasta: nil, nivel: nil,
                intentosRestantes: nil, correlationId: nil)
        }
    }

    private func mensajeGenerico(_ status: Int) -> String {
        switch status {
        case 400: return "La petición contiene datos inválidos."
        case 401: return "Tu sesión expiró. Inicia sesión nuevamente."
        case 403: return "No tienes permisos para esta acción."
        case 404: return "El recurso no existe."
        case 409: return "La operación entra en conflicto con el estado actual."
        case 410: return "El código QR expiró."
        case 422: return "No se pudo verificar la operación."
        case 429: return "Demasiados intentos. Espera un momento."
        case 500...599: return "Error interno del servidor."
        default: return "Ocurrió un error inesperado."
        }
    }

    private func mensajeTransporte(_ error: URLError) -> String {
        switch error.code {
        case .notConnectedToInternet:
            return "Sin conexión a internet."
        case .cannotConnectToHost, .cannotFindHost:
            return "No se pudo conectar con el servidor. Verifica que el backend esté activo."
        case .timedOut:
            return "El servidor tardó demasiado en responder."
        default:
            return "Error de red: \(error.localizedDescription)"
        }
    }
}
