import Foundation
import Observation

/// Pedidos y pagos del usuario.
///
/// Reglas que respeta esta capa:
///  - El monto SIEMPRE viene del servidor (`montoEsperado`); nunca se calcula
///    localmente para pagar.
///  - Ningún estado se marca "pagado" en cliente: se refleja `estadoPago`.
///  - PAGO_EN_TIENDA se presenta como NO PAGADO hasta que caja confirme.
///  - Si la red falla, los pedidos se leen de Core Data.
@MainActor
@Observable
final class PedidoStore {

    private(set) var pedidos: [Pedido] = []
    private(set) var cargando = false
    private(set) var error: String?
    private(set) var desdeCache = false

    private let api: APIClient
    private let persistencia = PersistenciaController.shared

    init(api: APIClient = APIClient()) {
        self.api = api
        pedidos = persistencia.pedidosGuardados()
    }

    var pendientes: [Pedido] { pedidos.filter { $0.estaPendiente } }
    var enVerificacion: [Pedido] { pedidos.filter { $0.pago?.estaEnVerificacion == true } }

    // MARK: - Pedidos

    func cargar() async {
        cargando = true
        defer { cargando = false }
        error = nil

        do {
            let remotos: [Pedido] = try await api.get("pedidos")
            pedidos = remotos
            desdeCache = false
            try? persistencia.guardarPedidos(remotos)
        } catch let apiError as APIError {
            pedidos = persistencia.pedidosGuardados()
            desdeCache = !pedidos.isEmpty

            if apiError.status == 401 {
                error = "Tu sesión expiró."
            } else if apiError.status == 0 {
                error = "Sin conexión. Mostrando pedidos guardados."
            } else {
                error = apiError.message
            }
        } catch {
            pedidos = persistencia.pedidosGuardados()
            desdeCache = !pedidos.isEmpty
            error = "No se pudieron cargar los pedidos."
        }
    }

    func obtener(id: Int) async -> Pedido? {
        if let remoto: Pedido = try? await api.get("pedidos/\(id)") {
            try? persistencia.guardarPedidos([remoto])
            return remoto
        }
        return persistencia.pedidoGuardado(id: id)
    }

    /// Crea el pedido. El backend recalcula precios, IGV, total y stock.
    func crear(items: [(productoId: Int, cantidad: Int)]) async throws -> Pedido {
        let peticion = PedidoRequest(
            items: items.map { ItemPedidoRequest(productoId: $0.productoId, cantidad: $0.cantidad) })

        let pedido: Pedido = try await api.post("pedidos", body: peticion)
        try? persistencia.guardarPedidos([pedido])

        if let indice = pedidos.firstIndex(where: { $0.id == pedido.id }) {
            pedidos[indice] = pedido
        } else {
            pedidos.insert(pedido, at: 0)
        }
        return pedido
    }

    func cancelar(pedidoId: Int) async throws -> Pedido {
        let pedido: Pedido = try await api.patch(
            "pedidos/\(pedidoId)/estado",
            query: ["estado": "CANCELADO"])
        actualizarLocal(pedido)
        return pedido
    }

    func avanzar(pedidoId: Int, estado: String) async throws -> Pedido {
        let pedido: Pedido = try await api.patch(
            "pedidos/\(pedidoId)/estado",
            query: ["estado": estado])
        actualizarLocal(pedido)
        return pedido
    }

    // MARK: - Pago: intención

    /// Genera o reutiliza el QR. Sin monto: lo pone el servidor.
    func crearIntencion(pedidoId: Int, modalidad: String) async throws -> PagoIntencionResponse {
        let peticion = PagoIntencionRequest(
            modalidadPago: modalidad,
            proveedor: modalidad == "TRANSFERENCIA_QR" ? "BANCO" : "CAJA")

        let respuesta: PagoIntencionResponse = try await api.post(
            "pedidos/\(pedidoId)/pago/intencion", body: peticion)
        return respuesta
    }

    /// PNG del QR vigente.
    func qr(pedidoId: Int) async throws -> Data {
        try await api.data("pedidos/\(pedidoId)/pago/qr")
    }

    /// Estado actual del pago (para polling y refresco manual).
    func estadoPago(pedidoId: Int) async throws -> Pago {
        try await api.get("pedidos/\(pedidoId)/pago")
    }

    /// Declara el comprobante. Puede devolver EN_VERIFICACION o COMPLETADO,
    /// o lanzar un `APIError` 409 con los montos si no coincide.
    func declararPago(pedidoId: Int, codigoOperacion: String,
                      montoDeclarado: Decimal, referenciaQr: String) async throws -> Pago {
        let peticion = PagoConfirmarRequest(
            codigoOperacion: codigoOperacion,
            montoDeclarado: montoDeclarado,
            referenciaQr: referenciaQr)

        let pago: Pago = try await api.post(
            "pedidos/\(pedidoId)/pago/confirmar", body: peticion)

        await cargar()
        return pago
    }

    // MARK: - Administración (ADMIN / CAJERO)

    func pagosPendientes(estado: String = "EN_VERIFICACION") async throws -> [Pago] {
        try await api.get("admin/pagos/pendientes", query: ["estado": estado])
    }

    func aprobar(pagoId: Int, montoRecibido: Decimal, codigoOperacion: String?,
                 observacion: String?) async throws -> Pago {
        let peticion = AprobarPagoRequest(
            codigoOperacion: codigoOperacion, montoRecibido: montoRecibido,
            observacion: observacion)
        let pago: Pago = try await api.post("admin/pagos/\(pagoId)/aprobar", body: peticion)
        await cargar()
        return pago
    }

    func rechazar(pagoId: Int, motivo: String, observacion: String?) async throws -> Pago {
        let peticion = RechazarPagoRequest(motivo: motivo, observacion: observacion)
        let pago: Pago = try await api.post("admin/pagos/\(pagoId)/rechazar", body: peticion)
        await cargar()
        return pago
    }

    func confirmarCobroTienda(pedidoId: Int, observacion: String?) async throws -> Pago {
        let pago: Pago = try await api.post(
            "admin/pagos/pedidos/\(pedidoId)/tienda/confirmar",
            body: ConfirmarTiendaRequest(observacion: observacion))
        await cargar()
        return pago
    }

    // MARK: - Privado

    private func actualizarLocal(_ pedido: Pedido) {
        if let indice = pedidos.firstIndex(where: { $0.id == pedido.id }) {
            pedidos[indice] = pedido
        } else {
            pedidos.insert(pedido, at: 0)
        }
        try? persistencia.guardarPedidos([pedido])
    }
}
