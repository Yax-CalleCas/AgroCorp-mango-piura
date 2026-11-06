import SwiftUI

/// Historial de pedidos del cliente.
struct PedidosView: View {

    @Environment(PedidoStore.self) private var pedidos

    var body: some View {
        ScrollView {
            VStack(spacing: 14) {
                if pedidos.desdeCache {
                    Aviso(tipo: .alerta, titulo: "Modo sin conexión",
                          mensaje: "Estos pedidos están guardados en el dispositivo. Desliza para actualizar cuando recuperes señal.")
                }

                if pedidos.cargando && pedidos.pedidos.isEmpty {
                    ProgressView("Cargando pedidos...").padding(.top, 40)
                } else if pedidos.pedidos.isEmpty {
                    EstadoVacio(
                        icono: "shippingbox",
                        titulo: "Aún no hay pedidos",
                        mensaje: "Cuando registres tu primer pedido aparecerá aquí con su estado de pago.")
                } else {
                    ForEach(pedidos.pedidos) { pedido in
                        NavigationLink {
                            DetallePedidoView(pedidoId: pedido.id)
                        } label: {
                            tarjetaPedido(pedido)
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
            .padding(16)
        }
        .background(Tema.fondo.ignoresSafeArea())
        .navigationTitle("Mis pedidos")
        .navigationBarTitleDisplayMode(.inline)
        .refreshable { await pedidos.cargar() }
        .task {
            if pedidos.pedidos.isEmpty {
                await pedidos.cargar()
            }
        }
    }

    private func tarjetaPedido(_ pedido: Pedido) -> some View {
        let estadoPedido = Etiquetas.estadoPedido(pedido.estadoPedido)
        let estadoPago = Etiquetas.estadoPago(pedido.pago?.estadoPago)

        return Tarjeta {
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    Text("Pedido #\(pedido.id)")
                        .font(.system(size: 14, weight: .semibold))

                    Spacer()

                    Text(Tema.soles(pedido.total))
                        .font(.system(size: 16, weight: .bold, design: .rounded))
                }

                HStack(spacing: 6) {
                    EtiquetaEstado(texto: estadoPedido.texto, color: estadoPedido.color)
                    EtiquetaEstado(texto: estadoPago.texto, color: estadoPago.color)
                }

                if let fecha = FechaAPI.parsear(pedido.fechaCreacion) {
                    Label(FechaAPI.formatearCorta(fecha), systemImage: "clock")
                        .font(.system(size: 11))
                        .foregroundStyle(Tema.textoSecundario)
                }

                Text("\(pedido.detalles.count) producto(s)")
                    .font(.system(size: 11))
                    .foregroundStyle(Tema.textoSecundario)
            }
        }
    }
}

/// Detalle completo del pedido con acciones de pago y cancelación.
struct DetallePedidoView: View {

    let pedidoId: Int

    @Environment(PedidoStore.self) private var pedidos
    @Environment(CatalogoStore.self) private var catalogo
    @Environment(SesionStore.self) private var sesion
    @State private var pedido: Pedido?
    @State private var cargando = true
    @State private var mostrarPago = false
    @State private var error: String?
    @State private var confirmarCancelacion = false

    var body: some View {
        ScrollView {
            if cargando {
                ProgressView().padding(.top, 60)
            } else if let pedido {
                VStack(spacing: 14) {
                    cabecera(pedido)
                    lineas(pedido)
                    totales(pedido)
                    avisos(pedido)
                    acciones(pedido)
                    if let pago = pedido.pago, let eventos = pago.eventos, !eventos.isEmpty {
                        auditoria(eventos)
                    }
                }
                .padding(16)
            } else {
                EstadoVacio(icono: "exclamationmark.triangle",
                            titulo: "Pedido no encontrado",
                            mensaje: error ?? "No se pudo cargar el pedido.")
                    .padding(16)
            }
        }
        .background(Tema.fondo.ignoresSafeArea())
        .navigationTitle(pedido.map { "Pedido #\($0.id)" } ?? "Pedido")
        .navigationBarTitleDisplayMode(.inline)
        .refreshable { await cargar() }
        .task { await cargar() }
        .sheet(isPresented: $mostrarPago) {
            if let pedido {
                PagoView(pedido: pedido)
            }
        }
        .confirmationDialog("¿Cancelar este pedido?",
                            isPresented: $confirmarCancelacion, titleVisibility: .visible) {
            Button("Cancelar pedido", role: .destructive) {
                Task { await cancelar() }
            }
            Button("Volver", role: .cancel) {}
        } message: {
            Text("El stock se devolverá al inventario. Si ya pagaste, se registrará el reembolso.")
        }
    }

    // MARK: - Subvistas

    private func cabecera(_ pedido: Pedido) -> some View {
        let estado = Etiquetas.estadoPedido(pedido.estadoPedido)
        let pago = Etiquetas.estadoPago(pedido.pago?.estadoPago)

        return Tarjeta {
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    EtiquetaEstado(texto: estado.texto, color: estado.color)
                    EtiquetaEstado(texto: pago.texto, color: pago.color)
                    Spacer()
                }

                Text(Tema.soles(pedido.total))
                    .font(.system(size: 30, weight: .bold, design: .rounded))
                    .foregroundStyle(Tema.verde)

                if let fecha = FechaAPI.parsear(pedido.fechaCreacion) {
                    Label(FechaAPI.formatearCorta(fecha), systemImage: "calendar")
                        .font(.system(size: 11))
                        .foregroundStyle(Tema.textoSecundario)
                }

                if let modalidad = pedido.modalidadPago {
                    Label(Etiquetas.modalidad(modalidad), systemImage: "creditcard")
                        .font(.system(size: 11))
                        .foregroundStyle(Tema.textoSecundario)
                }
            }
        }
    }

    private func lineas(_ pedido: Pedido) -> some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: 10) {
                Text("Productos")
                    .font(.system(size: 13, weight: .semibold))

                ForEach(pedido.detalles) { detalle in
                    HStack(alignment: .top) {
                        VStack(alignment: .leading, spacing: 2) {
                            Text("\(detalle.cantidad) × \(detalle.nombreProducto)")
                                .font(.system(size: 12))
                            if let presentacion = detalle.presentacionSnapshot {
                                Text(presentacion)
                                    .font(.system(size: 10))
                                    .foregroundStyle(Tema.textoSecundario)
                            }
                            if let base = detalle.cantidadUnidadBase,
                               let unidad = detalle.unidadMedidaSnapshot {
                                Text("= \(Tema.cantidad(base)) \(unidad)")
                                    .font(.system(size: 10))
                                    .foregroundStyle(Tema.textoSecundario)
                            }
                        }
                        Spacer()
                        Text(Tema.soles(detalle.subtotal))
                            .font(.system(size: 12, weight: .medium))
                    }
                }
            }
        }
    }

    private func totales(_ pedido: Pedido) -> some View {
        Tarjeta {
            VStack(spacing: 6) {
                HStack {
                    Text("Subtotal").foregroundStyle(Tema.textoSecundario)
                    Spacer()
                    Text(Tema.soles(pedido.subtotal))
                }
                HStack {
                    Text("IGV (18 %)").foregroundStyle(Tema.textoSecundario)
                    Spacer()
                    Text(Tema.soles(pedido.igv))
                }
                Divider()
                HStack {
                    Text("Total").font(.system(size: 14, weight: .semibold))
                    Spacer()
                    Text(Tema.soles(pedido.total))
                        .font(.system(size: 17, weight: .bold))
                        .foregroundStyle(Tema.verde)
                }
            }
            .font(.system(size: 12))
        }
    }

    @ViewBuilder
    private func avisos(_ pedido: Pedido) -> some View {
        if pedido.modalidadPago == "PAGO_EN_TIENDA" && pedido.estaPendiente {
            Aviso(tipo: .alerta, titulo: "Pedido NO PAGADO",
                  mensaje: "Elegiste pago en tienda. Acércate a caja; el pedido seguirá pendiente hasta que se confirme el cobro.")
        }

        if pedido.pago?.estaEnVerificacion == true {
            Aviso(tipo: .info, titulo: "Estamos verificando tu pago",
                  mensaje: "Un administrador revisará el abono. Te avisaremos cuando se confirme.")
        }

        if let pago = pedido.pago, pago.fueRechazado {
            VStack(alignment: .leading, spacing: 6) {
                Aviso(tipo: .peligro,
                      titulo: Etiquetas.motivoRechazo(pago.motivoRechazo),
                      mensaje: "El pago no se aplicó. Tu pedido sigue pendiente.")

                Tarjeta {
                    VStack(spacing: 6) {
                        HStack {
                            Text("Esperado").font(.system(size: 11))
                                .foregroundStyle(Tema.textoSecundario)
                            Spacer()
                            Text(Tema.soles(pago.montoEsperado ?? pedido.total))
                                .font(.system(size: 12, weight: .bold))
                        }
                        if let recibido = pago.montoRecibido {
                            HStack {
                                Text("Declarado").font(.system(size: 11))
                                    .foregroundStyle(Tema.textoSecundario)
                                Spacer()
                                Text(Tema.soles(recibido))
                                    .font(.system(size: 12, weight: .semibold))
                                    .foregroundStyle(Tema.peligro)
                            }
                        }
                    }
                }
            }
        }
    }

    @ViewBuilder
    private func acciones(_ pedido: Pedido) -> some View {
        if pedido.estaPendiente && puedePagar(pedido) {
            BotonPrincipal(
                titulo: textoBotonPago(pedido),
                icono: "qrcode") {
                    mostrarPago = true
                }

            Button(role: .destructive) {
                confirmarCancelacion = true
            } label: {
                Label("Cancelar pedido", systemImage: "xmark.circle")
                    .font(.system(size: 13, weight: .medium))
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 12)
                    .background(Tema.peligro.opacity(0.08))
                    .foregroundStyle(Tema.peligro)
                    .clipShape(RoundedRectangle(cornerRadius: 10))
            }
        }

        if sesion.puedeConciliar && pedido.estaPendiente {
            Button {
                Task { await confirmarTienda(pedido) }
            } label: {
                Label("Confirmar cobro en caja", systemImage: "banknote")
                    .font(.system(size: 13, weight: .medium))
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 12)
                    .background(Tema.verdeClaro)
                    .foregroundStyle(Tema.verdeOscuro)
                    .clipShape(RoundedRectangle(cornerRadius: 10))
            }
        }
    }

    private func auditoria(_ eventos: [PagoEvento]) -> some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: 10) {
                Label("Historial del pago", systemImage: "clock.arrow.circlepath")
                    .font(.system(size: 13, weight: .semibold))

                ForEach(eventos) { evento in
                    HStack(alignment: .top, spacing: 8) {
                        Circle()
                            .fill(Tema.verde.opacity(0.35))
                            .frame(width: 6, height: 6)
                            .padding(.top, 5)

                        VStack(alignment: .leading, spacing: 2) {
                            Text("\(evento.estadoAnterior ?? "—") → \(evento.estadoNuevo)")
                                .font(.system(size: 11, weight: .medium))
                            if let fecha = FechaAPI.parsear(evento.creadoEn) {
                                Text(FechaAPI.formatearCorta(fecha))
                                    .font(.system(size: 10))
                                    .foregroundStyle(Tema.textoSecundario)
                            }
                            if let motivo = evento.motivo {
                                Text(motivo)
                                    .font(.system(size: 10))
                                    .foregroundStyle(Tema.textoSecundario)
                            }
                        }
                    }
                }
            }
        }
    }

    // MARK: - Lógica

    private func puedePagar(_ pedido: Pedido) -> Bool {
        guard let estado = pedido.pago?.estadoPago else { return true }
        return estado == "PENDIENTE" || estado == "RECHAZADO" || estado == "EXPIRADO"
    }

    private func textoBotonPago(_ pedido: Pedido) -> String {
        switch pedido.pago?.estadoPago {
        case "RECHAZADO", "EXPIRADO": return "Pagar el monto exacto"
        case "PENDIENTE": return "Ver QR de pago"
        default: return "Pagar pedido"
        }
    }

    private func cargar() async {
        cargando = true
        pedido = await pedidos.obtener(id: pedidoId)
        cargando = false
    }

    private func cancelar() async {
        do {
            _ = try await pedidos.cancelar(pedidoId: pedidoId)
            await catalogo.refrescarStock()
            await cargar()
        } catch let apiError as APIError {
            error = apiError.message
        } catch {
            error = "No se pudo cancelar el pedido."
        }
    }

    private func confirmarTienda(_ pedido: Pedido) async {
        do {
            _ = try await pedidos.confirmarCobroTienda(pedidoId: pedido.id,
                                                       observacion: "Cobro confirmado en caja")
            await cargar()
        } catch let apiError as APIError {
            error = apiError.message
        } catch {
            error = "No se pudo confirmar el cobro."
        }
    }
}
