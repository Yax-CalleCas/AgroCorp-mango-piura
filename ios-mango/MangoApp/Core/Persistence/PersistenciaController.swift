import CoreData
import Foundation

/// Persistencia local con **Core Data** (requisito obligatorio del curso).
///
/// Estrategia:
///  - La API es la fuente de verdad; Core Data es caché offline y cola de salida.
///  - El pedido y el pago se guardan para poder consultarlos sin red.
///  - `SincronizacionPendiente` registra operaciones que fallaron por falta de
///    conexión y se reintentan al recuperar red.
///
/// Se usa `NSPersistentContainer` con migración automática ligera y
/// `mergePolicy = NSMergeByPropertyObjectTrumpMergePolicy` para que los datos
/// del servidor ganen sobre la copia local.
final class PersistenciaController {

    static let shared = PersistenciaController()

    let container: NSPersistentContainer

    private init(inMemory: Bool = false) {
        // El modelo se construye en código (ModeloProgramatico) para que el
        // proyecto compile sin el binario .xcdatamodeld. Si se prefiere el
        // editor visual de Xcode, basta con cambiar esta línea por
        // NSPersistentContainer(name: "MangoModel").
        container = NSPersistentContainer(
            name: "MangoModel",
            managedObjectModel: ModeloProgramatico.construir())

        if inMemory {
            let descripcion = NSPersistentStoreDescription()
            descripcion.type = NSInMemoryStoreType
            container.persistentStoreDescriptions = [descripcion]
        }

        container.loadPersistentStores { _, error in
            if let error = error as NSError? {
                // En producción nunca se debe continuar con un store corrupto.
                fatalError("No se pudo cargar Core Data: \(error), \(error.userInfo)")
            }
        }

        container.viewContext.automaticallyMergesChangesFromParent = true
        container.viewContext.mergePolicy = NSMergeByPropertyObjectTrumpMergePolicy
        container.viewContext.name = "viewContext"
    }

    /// Contexto de escritura en segundo plano.
    func nuevoContexto() -> NSManagedObjectContext {
        let contexto = container.newBackgroundContext()
        contexto.mergePolicy = NSMergeByPropertyObjectTrumpMergePolicy
        return contexto
    }

    func guardarContexto(_ contexto: NSManagedObjectContext) throws {
        guard contexto.hasChanges else { return }
        try contexto.save()
    }

    // MARK: - Pedidos

    func guardarPedidos(_ pedidos: [Pedido]) throws {
        let contexto = container.viewContext

        for pedido in pedidos {
            let entidad = PedidoEntity.upsert(id: pedido.id, en: contexto)
            entidad.clienteId = Int64(pedido.clienteId)
            entidad.nombreCliente = pedido.nombreCliente
            entidad.fechaCreacion = FechaAPI.parsear(pedido.fechaCreacion)
            entidad.estadoPedido = pedido.estadoPedido
            entidad.subtotal = NSDecimalNumber(decimal: pedido.subtotal)
            entidad.igv = NSDecimalNumber(decimal: pedido.igv)
            entidad.total = NSDecimalNumber(decimal: pedido.total)
            entidad.modalidadPago = pedido.modalidadPago
            entidad.expiraEn = FechaAPI.parsear(pedido.expiraEn)
            entidad.actualizadoEn = Date()

            // Detalles: se reconstruyen para reflejar el snapshot vigente.
            if let detalles = entidad.detalles as? Set<DetallePedidoEntity> {
                for detalle in detalles {
                    contexto.delete(detalle)
                }
            }
            for detalle in pedido.detalles {
                let d = DetallePedidoEntity(context: contexto)
                d.id = Int64(detalle.id)
                d.pedido = entidad
                d.productoId = Int64(detalle.productoId)
                d.nombreProducto = detalle.nombreProducto
                d.cantidad = Int32(detalle.cantidad)
                d.precioUnitario = NSDecimalNumber(decimal: detalle.precioUnitario)
                d.subtotal = NSDecimalNumber(decimal: detalle.subtotal)
                d.unidadMedidaSnapshot = detalle.unidadMedidaSnapshot
                d.presentacionSnapshot = detalle.presentacionSnapshot
                d.unidadesPorPresentacion = detalle.unidadesPorPresentacion
                    .map { NSDecimalNumber(decimal: $0) }
                d.cantidadUnidadBase = detalle.cantidadUnidadBase.map { NSDecimalNumber(decimal: $0) }
            }

            if let pago = pedido.pago {
                let p = PagoEntity.upsert(id: pago.id, en: contexto)
                p.pedidoId = Int64(pedido.id)
                p.metodoPago = pago.metodoPago
                p.proveedor = pago.proveedor
                p.monto = NSDecimalNumber(decimal: pago.monto)
                p.montoEsperado = pago.montoEsperado.map { NSDecimalNumber(decimal: $0) }
                p.montoRecibido = pago.montoRecibido.map { NSDecimalNumber(decimal: $0) }
                p.moneda = pago.moneda
                p.estadoPago = pago.estadoPago
                p.codigoOperacion = pago.codigoOperacion
                p.referenciaQr = pago.referenciaQr
                p.qrExpiraEn = FechaAPI.parsear(pago.qrExpiraEn)
                p.motivoRechazo = pago.motivoRechazo
                p.observacion = pago.observacion
                p.actualizadoEn = Date()
                entidad.pago = p
            }
        }

        try guardarContexto(contexto)
    }

    func pedidosGuardados() -> [Pedido] {
        let contexto = container.viewContext
        let solicitud = PedidoEntity.fetchRequest()
        solicitud.sortDescriptors = [NSSortDescriptor(key: "id", ascending: false)]

        do {
            let entidades = try contexto.fetch(solicitud)
            return entidades.compactMap { $0.aDTO() }
        } catch {
            return []
        }
    }

    func pedidoGuardado(id: Int) -> Pedido? {
        let contexto = container.viewContext
        let solicitud = PedidoEntity.fetchRequest()
        solicitud.predicate = NSPredicate(format: "id == %d", id)
        solicitud.fetchLimit = 1
        return (try? contexto.fetch(solicitud))?.first?.aDTO()
    }

    // MARK: - Catálogo

    func guardarProductos(_ productos: [ProductoQuimico]) throws {
        let contexto = container.viewContext

        for producto in productos {
            let entidad = ProductoEntity.upsert(id: producto.id, en: contexto)
            entidad.nombre = producto.nombre
            entidad.tipo = producto.tipo
            entidad.categoria = producto.categoria
            entidad.composicion = producto.composicion
            entidad.presentacion = producto.presentacion
            entidad.unidadMedida = producto.unidadMedida
            entidad.dosisRecomendada = producto.dosisRecomendada
            entidad.descripcionProducto = producto.descripcion
            entidad.precio = NSDecimalNumber(decimal: producto.precio)
            entidad.stock = NSDecimalNumber(decimal: producto.stock)
            entidad.unidadesPorPresentacion = producto.unidadesPorPresentacion
                .map { NSDecimalNumber(decimal: $0) }
            entidad.imagenUrl = producto.imagenUrl
            entidad.actualizadoEn = Date()
        }

        try guardarContexto(contexto)
    }

    func productosGuardados() -> [ProductoQuimico] {
        let contexto = container.viewContext
        let solicitud = ProductoEntity.fetchRequest()
        solicitud.sortDescriptors = [NSSortDescriptor(key: "nombre", ascending: true)]

        do {
            return try contexto.fetch(solicitud).compactMap { $0.aDTO() }
        } catch {
            return []
        }
    }

    // MARK: - Cola de operaciones offline

    /// Encola una operación que no se pudo enviar por falta de red.
    func encolarOperacion(tipo: String, payload: [String: Any]) throws {
        let contexto = container.viewContext
        let entidad = OperacionPendienteEntity(context: contexto)
        entidad.id = UUID()
        entidad.tipo = tipo
        entidad.payload = try JSONSerialization.data(withJSONObject: payload)
        entidad.creadoEn = Date()
        try guardarContexto(contexto)
    }

    func operacionesPendientes() -> [(id: UUID, tipo: String, payload: Data)] {
        let contexto = container.viewContext
        let solicitud = OperacionPendienteEntity.fetchRequest()
        solicitud.sortDescriptors = [NSSortDescriptor(key: "creadoEn", ascending: true)]

        do {
            return try contexto.fetch(solicitud).compactMap { entidad in
                guard let id = entidad.id,
                      let tipo = entidad.tipo,
                      let payload = entidad.payload else { return nil }
                return (id, tipo, payload)
            }
        } catch {
            return []
        }
    }

    func eliminarOperacion(id: UUID) throws {
        let contexto = container.viewContext
        let solicitud = OperacionPendienteEntity.fetchRequest()
        solicitud.predicate = NSPredicate(format: "id == %@", id as CVarArg)

        if let entidad = (try? contexto.fetch(solicitud))?.first {
            contexto.delete(entidad)
            try guardarContexto(contexto)
        }
    }

    // MARK: - Limpieza al cerrar sesión

    func limpiarTodo() {
        let contexto = container.viewContext
        let entidades = ["PedidoEntity", "DetallePedidoEntity", "PagoEntity",
                         "ProductoEntity", "OperacionPendienteEntity"]

        for nombre in entidades {
            let solicitud = NSFetchRequest<NSFetchRequestResult>(entityName: nombre)
            let borrar = NSBatchDeleteRequest(fetchRequest: solicitud)
            _ = try? contexto.execute(borrar)
        }

        contexto.reset()
    }
}

// MARK: - Fechas

/// El backend envía fechas ISO-8601 sin zona (`2026-11-06T14:37:27.418`).
enum FechaAPI {

    private static let conFraccion: ISO8601DateFormatter = {
        let f = ISO8601DateFormatter()
        f.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        return f
    }()

    private static let sinFraccion: ISO8601DateFormatter = {
        let f = ISO8601DateFormatter()
        f.formatOptions = [.withInternetDateTime]
        return f
    }()

    static func parsear(_ valor: String?) -> Date? {
        guard let valor, !valor.isEmpty else { return nil }

        if let fecha = conFraccion.date(from: valor) { return fecha }
        if let fecha = sinFraccion.date(from: valor) { return fecha }

        // LocalDateTime sin zona horaria.
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = TimeZone(identifier: "America/Lima")
        formatter.dateFormat = "yyyy-MM-dd'T'HH:mm:ss.SSSSSS"
        if let fecha = formatter.date(from: valor) { return fecha }

        formatter.dateFormat = "yyyy-MM-dd'T'HH:mm:ss"
        return formatter.date(from: valor)
    }

    static func formatearCorta(_ fecha: Date?) -> String {
        guard let fecha else { return "—" }
        let f = DateFormatter()
        f.locale = Locale(identifier: "es_PE")
        f.dateFormat = "dd MMM yyyy, HH:mm"
        return f.string(from: fecha)
    }
}
