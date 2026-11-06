import Foundation
import Observation

/// Catálogo agronómico.
///
/// Estrategia offline-first: si la red falla, se muestran los productos
/// guardados en Core Data y se marca `desactualizado = true`.
@MainActor
@Observable
final class CatalogoStore {

    private(set) var productos: [ProductoQuimico] = []
    private(set) var variedades: [VariedadMango] = []
    private(set) var plagas: [PlagaEnfermedad] = []
    private(set) var etapas: [EtapaFenologica] = []
    private(set) var cargando = false
    private(set) var desactualizado = false
    private(set) var error: String?

    private let api: APIClient
    private let persistencia = PersistenciaController.shared

    init(api: APIClient = APIClient()) {
        self.api = api
        productos = persistencia.productosGuardados()
    }

    var categorias: [String] {
        Array(Set(productos.compactMap { $0.categoria })).sorted()
    }

    var conStock: [ProductoQuimico] {
        productos.filter { $0.stock > 0 }
    }

    func producto(id: Int) -> ProductoQuimico? {
        productos.first { $0.id == id }
    }

    // MARK: - Carga

    func cargarTodo() async {
        cargando = true
        defer { cargando = false }
        error = nil

        async let productosRemotos: [ProductoQuimico]? = try? api.get("productos")
        async let variedadesRemotas: [VariedadMango]? = try? api.get("variedades")
        async let plagasRemotas: [PlagaEnfermedad]? = try? api.get("plagas")

        let (p, v, pl) = await (productosRemotos, variedadesRemotas, plagasRemotas)

        if let p {
            productos = p
            try? persistencia.guardarProductos(p)
            desactualizado = false
        } else {
            productos = persistencia.productosGuardados()
            desactualizado = true
            error = "Mostrando catálogo guardado. Revisa tu conexión."
        }

        if let v { variedades = v }
        if let pl { plagas = pl }
    }

    func cargarEtapas(variedadId: Int) async {
        do {
            etapas = try await api.get("etapas", query: ["variedadId": String(variedadId)])
        } catch {
            etapas = []
        }
    }

    /// Refresca solo el stock: es lo que cambia tras cada pedido.
    func refrescarStock() async {
        guard let remotos: [ProductoQuimico] = try? await api.get("productos") else { return }
        productos = remotos
        try? persistencia.guardarProductos(remotos)
        desactualizado = false
    }

    // MARK: - Búsqueda

    func filtrar(texto: String, categoria: String?, soloConStock: Bool) -> [ProductoQuimico] {
        var resultado = productos

        let consulta = texto.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        if !consulta.isEmpty {
            resultado = resultado.filter {
                $0.nombre.lowercased().contains(consulta)
                    || ($0.composicion?.lowercased().contains(consulta) ?? false)
                    || ($0.dosisRecomendada?.lowercased().contains(consulta) ?? false)
            }
        }

        if let categoria, !categoria.isEmpty {
            resultado = resultado.filter { $0.categoria == categoria }
        }

        if soloConStock {
            resultado = resultado.filter { $0.stock > 0 }
        }

        return resultado
    }
}
