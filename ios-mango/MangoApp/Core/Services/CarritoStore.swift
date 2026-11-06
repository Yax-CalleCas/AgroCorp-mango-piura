import Foundation
import Observation

/// Carrito de **presentaciones enteras**.///
/// El cliente elige cuántas presentaciones compra. El consumo de stock en
/// unidad base lo calcula el servidor (cantidad × unidadesPorPresentacion);
/// la app solo estima el importe para mostrarlo antes de confirmar.
@MainActor
@Observable
final class CarritoStore {

    struct Linea: Identifiable, Equatable {
        let producto: ProductoQuimico
        var cantidad: Int

        var id: Int { producto.id }
        var subtotal: Decimal { producto.precio * Decimal(cantidad) }
    }

    private(set) var lineas: [Linea] = []

    var vacio: Bool { lineas.isEmpty }

    var cantidadTotal: Int {
        lineas.reduce(0) { $0 + $1.cantidad }
    }

    var subtotal: Decimal {
        lineas.reduce(Decimal.zero) { $0 + $1.subtotal }
    }

    /// IGV referencial 18 %. El definitivo lo calcula el servidor.
    var igv: Decimal {
        redondear(subtotal * Decimal(string: "0.18")!)
    }

    var total: Decimal {
        redondear(subtotal + igv)
    }

    // MARK: - Operaciones

    func agregar(_ producto: ProductoQuimico, cantidad: Int = 1) {
        guard cantidad > 0 else { return }
        let maximo = producto.presentacionesDisponibles
        guard maximo > 0 else { return }

        if let indice = lineas.firstIndex(where: { $0.producto.id == producto.id }) {
            let nueva = min(lineas[indice].cantidad + cantidad, maximo)
            lineas[indice].cantidad = nueva
        } else {
            lineas.append(Linea(producto: producto, cantidad: min(cantidad, maximo)))
        }
    }

    func actualizarCantidad(productoId: Int, cantidad: Int) {
        guard let indice = lineas.firstIndex(where: { $0.producto.id == productoId }) else {
            return
        }
        let maximo = lineas[indice].producto.presentacionesDisponibles

        if cantidad <= 0 {
            lineas.remove(at: indice)
        } else {
            lineas[indice].cantidad = min(cantidad, maximo)
        }
    }

    func quitar(productoId: Int) {
        lineas.removeAll { $0.producto.id == productoId }
    }

    func vaciar() {
        lineas.removeAll()
    }

    /// Tras crear el pedido el servidor recalcula stock y totales.
    func sincronizarConServidor(_ productos: [ProductoQuimico]) {
        lineas = lineas.compactMap { linea in
            guard let actualizado = productos.first(where: { $0.id == linea.producto.id }),
                  actualizado.presentacionesDisponibles > 0
            else { return nil }

            return Linea(producto: actualizado,
                         cantidad: min(linea.cantidad, actualizado.presentacionesDisponibles))
        }
    }

    private func redondear(_ valor: Decimal) -> Decimal {
        var entrada = valor
        var salida = Decimal()
        NSDecimalRound(&salida, &entrada, 2, .plain)
        return salida
    }
}
