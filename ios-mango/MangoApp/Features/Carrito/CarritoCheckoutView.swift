import SwiftUI

/// Revisión del pedido y creación en el servidor.
///
/// Importante: el total mostrado es una **estimación**. El backend recalcula
/// subtotal, IGV y total con los precios vigentes y descuenta el stock real.
struct CarritoCheckoutView: View {

    @Environment(CarritoStore.self) private var carrito
    @Environment(PedidoStore.self) private var pedidos
    @Environment(CatalogoStore.self) private var catalogo
    @Environment(SesionStore.self) private var sesion

    @State private var enviando = false
    @State private var error: String?
    @State private var pedidoCreado: Pedido?
    @State private var mostrarConfirmacion = false

    var body: some View {
        Group {
            if carrito.vacio && pedidoCreado == nil {
                EstadoVacio(
                    icono: "cart",
                    titulo: "Tu pedido está vacío",
                    mensaje: "Agrega insumos desde el catálogo para iniciar un pedido.")
                    .padding(16)
            } else if let pedidoCreado {
                confirmacion(pedidoCreado)
            } else {
                contenido
            }
        }
        .background(Tema.fondo.ignoresSafeArea())
        .navigationTitle("Mi pedido")
        .navigationBarTitleDisplayMode(.inline)
        .sheet(isPresented: $mostrarConfirmacion) {
            if let pedidoCreado {
                PagoView(pedido: pedidoCreado)
            }
        }
    }

    // MARK: - Contenido

    private var contenido: some View {
        ScrollView {
            VStack(spacing: 14) {
                ForEach(carrito.lineas) { linea in
                    lineaVista(linea)
                }

                resumen

                if let error {
                    Aviso(tipo: .peligro, titulo: "No se pudo registrar", mensaje: error)
                }

                BotonPrincipal(
                    titulo: "Confirmar pedido",
                    icono: "checkmark.circle.fill",
                    cargando: enviando,
                    deshabilitado: carrito.vacio) {
                        Task { await confirmar() }
                    }

                Text("El servidor valida stock y precios. El total definitivo puede variar ligeramente respecto a esta estimación.")
                    .font(.system(size: 11))
                    .foregroundStyle(Tema.textoSecundario)
                    .multilineTextAlignment(.center)

                Button(role: .destructive) {
                    carrito.vaciar()
                } label: {
                    Label("Vaciar pedido", systemImage: "trash")
                        .font(.system(size: 13, weight: .medium))
                }
                .padding(.top, 4)
            }
            .padding(16)
        }
    }

    private func lineaVista(_ linea: CarritoStore.Linea) -> some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: 10) {
                HStack(alignment: .top) {
                    VStack(alignment: .leading, spacing: 3) {
                        Text(linea.producto.nombre)
                            .font(.system(size: 14, weight: .semibold))
                        Text(Tema.soles(linea.producto.precio) + " por presentación")
                            .font(.system(size: 11))
                            .foregroundStyle(Tema.textoSecundario)
                    }
                    Spacer()
                    Text(Tema.soles(linea.subtotal))
                        .font(.system(size: 15, weight: .bold))
                }

                HStack {
                    Stepper(value: Binding(
                        get: { cantidadSegura(linea) },
                        set: { carrito.actualizarCantidad(
                            productoId: linea.producto.id, cantidad: $0) }
                    ), in: 1...max(1, linea.producto.presentacionesDisponibles)) {
                        Text("\(linea.cantidad) × \(Tema.soles(linea.producto.precio))")
                            .font(.system(size: 12))
                            .foregroundStyle(Tema.textoSecundario)
                    }

                    Button {
                        carrito.quitar(productoId: linea.producto.id)
                    } label: {
                        Image(systemName: "trash")
                            .foregroundStyle(Tema.peligro)
                    }
                }
            }
        }
    }

    /// Valor seguro para el Stepper: nunca menor que 1 ni mayor que el stock.
    private func cantidadSegura(_ linea: CarritoStore.Linea) -> Int {
        min(max(1, linea.cantidad), max(1, linea.producto.presentacionesDisponibles))
    }

    private var resumen: some View {
        Tarjeta {
            VStack(spacing: 8) {
                fila("Subtotal estimado", Tema.soles(carrito.subtotal))
                fila("IGV (18 %)", Tema.soles(carrito.igv))

                Divider()

                HStack {
                    Text("Total estimado")
                        .font(.system(size: 15, weight: .semibold))
                    Spacer()
                    Text(Tema.soles(carrito.total))
                        .font(.system(size: 22, weight: .bold, design: .rounded))
                        .foregroundStyle(Tema.verde)
                }
            }
        }
    }

    private func fila(_ etiqueta: String, _ valor: String) -> some View {
        HStack {
            Text(etiqueta)
                .font(.system(size: 13))
                .foregroundStyle(Tema.textoSecundario)
            Spacer()
            Text(valor).font(.system(size: 13, weight: .medium))
        }
    }

    private func confirmacion(_ pedido: Pedido) -> some View {
        ScrollView {
            VStack(spacing: 16) {
                VStack(spacing: 12) {
                    ZStack {
                        Circle()
                            .fill(Tema.exito.opacity(0.12))
                            .frame(width: 72, height: 72)
                        Image(systemName: "checkmark.seal.fill")
                            .font(.system(size: 34))
                            .foregroundStyle(Tema.exito)
                    }

                    Text("Pedido #\(pedido.id) registrado")
                        .font(.system(size: 20, weight: .bold, design: .rounded))

                    Text("Estado: \(Etiquetas.estadoPedido(pedido.estadoPedido).texto)")
                        .font(.system(size: 13))
                        .foregroundStyle(Tema.textoSecundario)

                    Text(Tema.soles(pedido.total))
                        .font(.system(size: 30, weight: .bold, design: .rounded))
                        .foregroundStyle(Tema.verde)
                }
                .padding(.vertical, 24)

                Aviso(tipo: .info, titulo: "Pendiente de pago",
                      mensaje: "Tu pedido quedó NO PAGADO. Elige transferencia QR o pago en tienda para continuar.")

                BotonPrincipal(titulo: "Elegir forma de pago", icono: "qrcode") {
                    mostrarConfirmacion = true
                }

                Button {
                    reiniciar()
                } label: {
                    Text("Volver al catálogo")
                        .font(.system(size: 13, weight: .medium))
                        .foregroundStyle(Tema.verde)
                }
            }
            .padding(16)
        }
    }

    // MARK: - Acciones

    private func confirmar() async {
        guard !carrito.vacio, !enviando else { return }

        enviando = true
        error = nil

        let items = carrito.lineas.map { (productoId: $0.producto.id, cantidad: $0.cantidad) }

        do {
            let pedido = try await pedidos.crear(items: items)
            carrito.vaciar()
            pedidoCreado = pedido

            // Sincronizar stock real con el servidor.
            await catalogo.refrescarStock()

            await NotificacionService.solicitarPermiso()
        } catch let apiError as APIError {
            error = apiError.message
        } catch {
            error = "No se pudo registrar el pedido."
        }

        enviando = false
    }

    private func reiniciar() {
        pedidoCreado = nil
        mostrarConfirmacion = false
    }
}
