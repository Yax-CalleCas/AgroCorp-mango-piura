import CoreData
import Foundation

// ============================================================================
// Entidades Core Data.
//
// Se declaran como clases @objc para poder compilar el modelo en código
// (programático) y evitar el binario .xcdatamodeld, que es frágil de generar
// desde Windows. El modelo se registra en MangoModel.xcdatamodeld cuando se
// abre el proyecto en Xcode; estas clases son las contrapartes tipadas.
// ============================================================================

@objc(PedidoEntity)
public final class PedidoEntity: NSManagedObject {
    @NSManaged public var id: Int64
    @NSManaged public var clienteId: Int64
    @NSManaged public var nombreCliente: String
    @NSManaged public var fechaCreacion: Date?
    @NSManaged public var estadoPedido: String
    @NSManaged public var subtotal: NSDecimalNumber
    @NSManaged public var igv: NSDecimalNumber
    @NSManaged public var total: NSDecimalNumber
    @NSManaged public var modalidadPago: String?
    @NSManaged public var expiraEn: Date?
    @NSManaged public var actualizadoEn: Date?
    @NSManaged public var detalles: NSSet?
    @NSManaged public var pago: PagoEntity?

    static func upsert(id: Int, en contexto: NSManagedObjectContext) -> PedidoEntity {
        let solicitud = PedidoEntity.fetchRequest()
        solicitud.predicate = NSPredicate(format: "id == %lld", Int64(id))
        solicitud.fetchLimit = 1

        if let existente = (try? contexto.fetch(solicitud))?.first {
            return existente
        }
        let nuevo = PedidoEntity(context: contexto)
        nuevo.id = Int64(id)
        return nuevo
    }

    func aDTO() -> Pedido? {
        let listaDetalles = (detalles as? Set<DetallePedidoEntity>)?
            .compactMap { $0.aDTO() }
            .sorted { $0.id < $1.id } ?? []

        return Pedido(
            id: Int(id),
            clienteId: Int(clienteId),
            nombreCliente: nombreCliente,
            fechaCreacion: fechaCreacion.map { ISO8601DateFormatter().string(from: $0) },
            estadoPedido: estadoPedido,
            subtotal: subtotal.decimalValue,
            igv: igv.decimalValue,
            total: total.decimalValue,
            detalles: listaDetalles,
            modalidadPago: modalidadPago,
            expiraEn: expiraEn.map { ISO8601DateFormatter().string(from: $0) },
            pago: pago?.aDTO(pedidoId: Int(id)))
    }
}

@objc(DetallePedidoEntity)
public final class DetallePedidoEntity: NSManagedObject {
    @NSManaged public var id: Int64
    @NSManaged public var productoId: Int64
    @NSManaged public var nombreProducto: String
    @NSManaged public var cantidad: Int32
    @NSManaged public var precioUnitario: NSDecimalNumber
    @NSManaged public var subtotal: NSDecimalNumber
    @NSManaged public var unidadMedidaSnapshot: String?
    @NSManaged public var presentacionSnapshot: String?
    @NSManaged public var unidadesPorPresentacion: NSDecimalNumber?
    @NSManaged public var cantidadUnidadBase: NSDecimalNumber?
    @NSManaged public var pedido: PedidoEntity?

    func aDTO() -> DetallePedido? {
        DetallePedido(
            id: Int(id),
            productoId: Int(productoId),
            nombreProducto: nombreProducto,
            cantidad: Int(cantidad),
            precioUnitario: precioUnitario.decimalValue,
            subtotal: subtotal.decimalValue,
            unidadMedidaSnapshot: unidadMedidaSnapshot,
            presentacionSnapshot: presentacionSnapshot,
            unidadesPorPresentacion: unidadesPorPresentacion?.decimalValue,
            cantidadUnidadBase: cantidadUnidadBase?.decimalValue)
    }
}

@objc(PagoEntity)
public final class PagoEntity: NSManagedObject {
    @NSManaged public var id: Int64
    @NSManaged public var pedidoId: Int64
    @NSManaged public var metodoPago: String
    @NSManaged public var proveedor: String?
    @NSManaged public var monto: NSDecimalNumber
    @NSManaged public var montoEsperado: NSDecimalNumber?
    @NSManaged public var montoRecibido: NSDecimalNumber?
    @NSManaged public var moneda: String?
    @NSManaged public var estadoPago: String
    @NSManaged public var codigoOperacion: String?
    @NSManaged public var referenciaQr: String?
    @NSManaged public var qrExpiraEn: Date?
    @NSManaged public var motivoRechazo: String?
    @NSManaged public var observacion: String?
    @NSManaged public var actualizadoEn: Date?
    @NSManaged public var pedido: PedidoEntity?

    static func upsert(id: Int, en contexto: NSManagedObjectContext) -> PagoEntity {
        let solicitud = PagoEntity.fetchRequest()
        solicitud.predicate = NSPredicate(format: "id == %lld", Int64(id))
        solicitud.fetchLimit = 1

        if let existente = (try? contexto.fetch(solicitud))?.first {
            return existente
        }
        let nuevo = PagoEntity(context: contexto)
        nuevo.id = Int64(id)
        return nuevo
    }

    func aDTO(pedidoId: Int) -> Pago {
        Pago(
            id: Int(id),
            pedidoId: pedidoId,
            metodoPago: metodoPago,
            proveedor: proveedor,
            monto: monto.decimalValue,
            montoEsperado: montoEsperado?.decimalValue,
            montoRecibido: montoRecibido?.decimalValue,
            moneda: moneda,
            estadoPago: estadoPago,
            codigoOperacion: codigoOperacion,
            referenciaQr: referenciaQr,
            qrExpiraEn: qrExpiraEn.map { ISO8601DateFormatter().string(from: $0) },
            verificadoPor: nil,
            verificadoEn: nil,
            motivoRechazo: motivoRechazo,
            observacion: observacion,
            fechaPago: nil,
            eventos: nil)
    }
}

@objc(ProductoEntity)
public final class ProductoEntity: NSManagedObject {
    @NSManaged public var id: Int64
    @NSManaged public var nombre: String
    @NSManaged public var tipo: String?
    @NSManaged public var categoria: String?
    @NSManaged public var composicion: String?
    @NSManaged public var presentacion: String?
    @NSManaged public var unidadMedida: String?
    @NSManaged public var dosisRecomendada: String?
    @NSManaged public var descripcionProducto: String?
    @NSManaged public var precio: NSDecimalNumber
    @NSManaged public var stock: NSDecimalNumber
    @NSManaged public var unidadesPorPresentacion: NSDecimalNumber?
    @NSManaged public var imagenUrl: String?
    @NSManaged public var actualizadoEn: Date?

    static func upsert(id: Int, en contexto: NSManagedObjectContext) -> ProductoEntity {
        let solicitud = ProductoEntity.fetchRequest()
        solicitud.predicate = NSPredicate(format: "id == %lld", Int64(id))
        solicitud.fetchLimit = 1

        if let existente = (try? contexto.fetch(solicitud))?.first {
            return existente
        }
        let nuevo = ProductoEntity(context: contexto)
        nuevo.id = Int64(id)
        return nuevo
    }

    func aDTO() -> ProductoQuimico? {
        ProductoQuimico(
            id: Int(id),
            nombre: nombre,
            tipo: tipo,
            categoria: categoria,
            composicion: composicion,
            presentacion: presentacion,
            unidadMedida: unidadMedida,
            dosisRecomendada: dosisRecomendada,
            etapaFisiologicaIdeal: nil,
            descripcion: descripcionProducto,
            precio: precio.decimalValue,
            stock: stock.decimalValue,
            unidadesPorPresentacion: unidadesPorPresentacion?.decimalValue,
            activo: true,
            imagenUrl: imagenUrl,
            plagasIds: [],
            plagasNombres: [],
            etapasIds: [],
            etapasNombres: [])
    }
}

@objc(OperacionPendienteEntity)
public final class OperacionPendienteEntity: NSManagedObject {
    @NSManaged public var id: UUID?
    @NSManaged public var tipo: String?
    @NSManaged public var payload: Data?
    @NSManaged public var creadoEn: Date?
}
