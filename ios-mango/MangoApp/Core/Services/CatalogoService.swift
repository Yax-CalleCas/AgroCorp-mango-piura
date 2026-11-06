import Foundation

/// Catálogo de insumos, variedades, plagas y etapas.
struct CatalogoService {

    private let api: APIClient

    init(api: APIClient = APIClient()) {
        self.api = api
    }

    func productos() async throws -> [ProductoQuimico] {
        try await api.get("productos")
    }

    func productos(filtro: [String: String]) async throws -> [ProductoQuimico] {
        try await api.get("productos", query: filtro)
    }

    func producto(id: Int) async throws -> ProductoQuimico {
        try await api.get("productos/\(id)")
    }

    func categorias() async throws -> [String] {
        try await api.get("productos/categorias")
    }

    func variedades() async throws -> [VariedadMango] {
        try await api.get("variedades")
    }

    func variedad(id: Int) async throws -> VariedadMango {
        try await api.get("variedades/\(id)")
    }

    func etapas(variedadId: Int) async throws -> [EtapaFenologica] {
        try await api.get("etapas", query: ["variedadId": String(variedadId)])
    }

    func plagas() async throws -> [PlagaEnfermedad] {
        try await api.get("plagas")
    }
}
