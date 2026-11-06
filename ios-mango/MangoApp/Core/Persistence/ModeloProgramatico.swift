import CoreData
import Foundation

// ============================================================================
// Definiciones de fetch request y descripciones de entidad.
//
// Se construyen en código para que el proyecto compile sin el binario
// `.xcdatamodeld`, que Xcode genera normalmente desde el editor visual.
// `ModeloProgramatico` produce el NSManagedObjectModel equivalente.
// ============================================================================

extension PedidoEntity {
    @nonobjc public class func fetchRequest() -> NSFetchRequest<PedidoEntity> {
        NSFetchRequest<PedidoEntity>(entityName: "PedidoEntity")
    }
}

extension DetallePedidoEntity {
    @nonobjc public class func fetchRequest() -> NSFetchRequest<DetallePedidoEntity> {
        NSFetchRequest<DetallePedidoEntity>(entityName: "DetallePedidoEntity")
    }
}

extension PagoEntity {
    @nonobjc public class func fetchRequest() -> NSFetchRequest<PagoEntity> {
        NSFetchRequest<PagoEntity>(entityName: "PagoEntity")
    }
}

extension ProductoEntity {
    @nonobjc public class func fetchRequest() -> NSFetchRequest<ProductoEntity> {
        NSFetchRequest<ProductoEntity>(entityName: "ProductoEntity")
    }
}

extension OperacionPendienteEntity {
    @nonobjc public class func fetchRequest() -> NSFetchRequest<OperacionPendienteEntity> {
        NSFetchRequest<OperacionPendienteEntity>(entityName: "OperacionPendienteEntity")
    }
}

/// Construye el `NSManagedObjectModel` en memoria.
///
/// Esto permite que el proyecto funcione aunque el `.xcdatamodeld` no esté
/// presente (por ejemplo al clonar en otro Mac o al compilar en CI). Si el
/// modelo visual existe, Xcode usa ese; este es el respaldo programático.
enum ModeloProgramatico {

    static func construir() -> NSManagedObjectModel {
        let modelo = NSManagedObjectModel()

        let pedido = entidad(nombre: "PedidoEntity",
                             atributos: [
                                ("id", .integer64AttributeType, false),
                                ("clienteId", .integer64AttributeType, false),
                                ("nombreCliente", .stringAttributeType, false),
                                ("fechaCreacion", .dateAttributeType, true),
                                ("estadoPedido", .stringAttributeType, false),
                                ("subtotal", .decimalAttributeType, false),
                                ("igv", .decimalAttributeType, false),
                                ("total", .decimalAttributeType, false),
                                ("modalidadPago", .stringAttributeType, true),
                                ("expiraEn", .dateAttributeType, true),
                                ("actualizadoEn", .dateAttributeType, true)
                             ])

        let detalle = entidad(nombre: "DetallePedidoEntity",
                              atributos: [
                                ("id", .integer64AttributeType, false),
                                ("productoId", .integer64AttributeType, false),
                                ("nombreProducto", .stringAttributeType, false),
                                ("cantidad", .integer32AttributeType, false),
                                ("precioUnitario", .decimalAttributeType, false),
                                ("subtotal", .decimalAttributeType, false),
                                ("unidadMedidaSnapshot", .stringAttributeType, true),
                                ("presentacionSnapshot", .stringAttributeType, true),
                                ("unidadesPorPresentacion", .decimalAttributeType, true),
                                ("cantidadUnidadBase", .decimalAttributeType, true)
                              ])

        let pago = entidad(nombre: "PagoEntity",
                           atributos: [
                            ("id", .integer64AttributeType, false),
                            ("pedidoId", .integer64AttributeType, false),
                            ("metodoPago", .stringAttributeType, false),
                            ("proveedor", .stringAttributeType, true),
                            ("monto", .decimalAttributeType, false),
                            ("montoEsperado", .decimalAttributeType, true),
                            ("montoRecibido", .decimalAttributeType, true),
                            ("moneda", .stringAttributeType, true),
                            ("estadoPago", .stringAttributeType, false),
                            ("codigoOperacion", .stringAttributeType, true),
                            ("referenciaQr", .stringAttributeType, true),
                            ("qrExpiraEn", .dateAttributeType, true),
                            ("motivoRechazo", .stringAttributeType, true),
                            ("observacion", .stringAttributeType, true),
                            ("actualizadoEn", .dateAttributeType, true)
                           ])

        let producto = entidad(nombre: "ProductoEntity",
                               atributos: [
                                ("id", .integer64AttributeType, false),
                                ("nombre", .stringAttributeType, false),
                                ("tipo", .stringAttributeType, true),
                                ("categoria", .stringAttributeType, true),
                                ("composicion", .stringAttributeType, true),
                                ("presentacion", .stringAttributeType, true),
                                ("unidadMedida", .stringAttributeType, true),
                                ("dosisRecomendada", .stringAttributeType, true),
                                ("descripcionProducto", .stringAttributeType, true),
                                ("precio", .decimalAttributeType, false),
                                ("stock", .decimalAttributeType, false),
                                ("unidadesPorPresentacion", .decimalAttributeType, true),
                                ("imagenUrl", .stringAttributeType, true),
                                ("actualizadoEn", .dateAttributeType, true)
                               ])

        let operacion = entidad(nombre: "OperacionPendienteEntity",
                                atributos: [
                                    ("id", .UUIDAttributeType, true),
                                    ("tipo", .stringAttributeType, true),
                                    ("payload", .binaryDataAttributeType, true),
                                    ("creadoEn", .dateAttributeType, true)
                                ])

        // Relaciones
        let pedidoADetalles = relacion(nombre: "detalles", destino: detalle,
                                       inversa: "pedido", aMuchos: true,
                                       reglaBorrado: .cascadeDeleteRule)
        let detalleAPedido = relacion(nombre: "pedido", destino: pedido,
                                      inversa: "detalles", aMuchos: false,
                                      reglaBorrado: .nullifyDeleteRule)
        pedidoADetalles.inverseRelationship = detalleAPedido
        detalleAPedido.inverseRelationship = pedidoADetalles

        let pedidoAPago = relacion(nombre: "pago", destino: pago,
                                   inversa: "pedido", aMuchos: false,
                                   reglaBorrado: .cascadeDeleteRule)
        let pagoAPedido = relacion(nombre: "pedido", destino: pedido,
                                   inversa: "pago", aMuchos: false,
                                   reglaBorrado: .nullifyDeleteRule)
        pedidoAPago.inverseRelationship = pagoAPedido
        pagoAPedido.inverseRelationship = pedidoAPago

        pedido.properties.append(contentsOf: [pedidoADetalles, pedidoAPago])
        detalle.properties.append(detalleAPedido)
        pago.properties.append(pagoAPedido)

        modelo.entities = [pedido, detalle, pago, producto, operacion]
        return modelo
    }

    private static func entidad(
        nombre: String,
        atributos: [(String, NSAttributeType, Bool)]
    ) -> NSEntityDescription {
        let entidad = NSEntityDescription()
        entidad.name = nombre
        entidad.managedObjectClassName = clasePara(nombre) ?? NSStringFromClass(NSManagedObject.self)

        entidad.properties = atributos.map { definicion in
            let atributo = NSAttributeDescription()
            atributo.name = definicion.0
            atributo.attributeType = definicion.1
            atributo.isOptional = definicion.2
            return atributo
        }
        return entidad
    }

    /// Nombre de la clase @objc correspondiente a cada entidad.
    private static func clasePara(_ entidad: String) -> String? {
        switch entidad {
        case "PedidoEntity": return NSStringFromClass(PedidoEntity.self)
        case "DetallePedidoEntity": return NSStringFromClass(DetallePedidoEntity.self)
        case "PagoEntity": return NSStringFromClass(PagoEntity.self)
        case "ProductoEntity": return NSStringFromClass(ProductoEntity.self)
        case "OperacionPendienteEntity": return NSStringFromClass(OperacionPendienteEntity.self)
        default: return nil
        }
    }

    private static func relacion(
        nombre: String,
        destino: NSEntityDescription,
        inversa: String,
        aMuchos: Bool,
        reglaBorrado: NSDeleteRule
    ) -> NSRelationshipDescription {
        let relacion = NSRelationshipDescription()
        relacion.name = nombre
        relacion.destinationEntity = destino
        relacion.isOptional = true
        relacion.isOrdered = false
        relacion.minCount = 0
        relacion.maxCount = aMuchos ? 0 : 1
        relacion.deleteRule = reglaBorrado
        return relacion
    }
}
