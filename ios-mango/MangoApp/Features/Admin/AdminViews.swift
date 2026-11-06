import UIKit
import SwiftUI

/// Panel de administración con métricas del negocio.
struct AdminDashboardView: View {

    let usuario: Usuario

    @State private var dashboard: Dashboard?
    @State private var cargando = true
    @State private var error: String?

    private let api = APIClient()

    var body: some View {
        ScrollView {
            VStack(spacing: 14) {
                if cargando {
                    ProgressView().padding(.top, 60)
                } else if let dashboard {
                    tarjetas(dashboard)
                    ventas(dashboard)
                    estados(dashboard)
                } else {
                    Aviso(tipo: .peligro, titulo: "Sin datos",
                          mensaje: error ?? "No se pudo cargar el panel.")
                }
            }
            .padding(16)
        }
        .background(Tema.fondo.ignoresSafeArea())
        .navigationTitle("Panel")
        .navigationBarTitleDisplayMode(.inline)
        .refreshable { await cargar() }
        .task { await cargar() }
    }

    private func tarjetas(_ d: Dashboard) -> some View {
        LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 12) {
            metrica("Pedidos", "\(d.totalPedidos)", "shippingbox.fill", Tema.verde)
            metrica("Pendientes", "\(d.pedidosPendientes)", "clock.fill", Tema.alerta)
            metrica("Usuarios", "\(d.totalUsuarios)", "person.2.fill", Tema.info)
            metrica("Stock bajo", "\(d.productosStockBajo)", "exclamationmark.triangle.fill",
                    d.productosStockBajo > 0 ? Tema.peligro : Tema.textoSecundario)
        }
    }

    private func metrica(_ titulo: String, _ valor: String, _ icono: String,
                         _ color: Color) -> some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: 8) {
                Image(systemName: icono)
                    .font(.system(size: 18))
                    .foregroundStyle(color)
                Text(valor)
                    .font(.system(size: 26, weight: .bold, design: .rounded))
                Text(titulo)
                    .font(.system(size: 11))
                    .foregroundStyle(Tema.textoSecundario)
            }
        }
    }

    private func ventas(_ d: Dashboard) -> some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: 6) {
                Text("Ventas confirmadas")
                    .font(.system(size: 12))
                    .foregroundStyle(Tema.textoSecundario)

                Text(Tema.soles(d.ventasTotales))
                    .font(.system(size: 26, weight: .bold, design: .rounded))
                    .foregroundStyle(Tema.verde)

                Text("Solo incluye pedidos con pago COMPLETADO")
                    .font(.system(size: 10))
                    .foregroundStyle(Tema.textoSecundario)
            }
        }
    }

    private func estados(_ d: Dashboard) -> some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: 10) {
                Text("Pedidos por estado")
                    .font(.system(size: 13, weight: .semibold))

                ForEach(d.pedidosPorEstado.keys.sorted(), id: \.self) { estado in
                    HStack {
                        let etiqueta = Etiquetas.estadoPedido(estado)
                        EtiquetaEstado(texto: etiqueta.texto, color: etiqueta.color)
                        Spacer()
                        Text("\(d.pedidosPorEstado[estado] ?? 0)")
                            .font(.system(size: 13, weight: .semibold))
                    }
                }
            }
        }
    }

    private func cargar() async {
        cargando = true
        do {
            dashboard = try await api.get("admin/dashboard")
            error = nil
        } catch let apiError as APIError {
            error = apiError.message
        } catch {
            error = "No se pudo cargar el panel."
        }
        cargando = false
    }
}

/// Cola de conciliación de pagos.
///
/// El admin ve el abono declarado, lo compara con el total y aprueba o rechaza.
/// La decisión se toma con el monto real, nunca con el declarado por el cliente.
struct ConciliacionPagosView: View {

    @Environment(PedidoStore.self) private var pedidos

    @State private var pagos: [Pago] = []
    @State private var cargando = true
    @State private var error: String?
    @State private var filtro = "EN_VERIFICACION"
    @State private var pagoSeleccionado: Pago?
    @State private var montoRecibido = ""
    @State private var codigoOperacion = ""
    @State private var observacion = ""
    @State private var procesando = false
    @State private var mostrarRechazo = false

    private let filtros = ["EN_VERIFICACION", "PENDIENTE", "COMPLETADO", "RECHAZADO", "TODOS"]

    var body: some View {
        ScrollView {
            VStack(spacing: 14) {
                filtrosVista

                if cargando {
                    ProgressView().padding(.top, 40)
                } else if pagos.isEmpty {
                    EstadoVacio(
                        icono: "checkmark.seal",
                        titulo: "Sin pagos pendientes",
                        mensaje: "No hay pagos en el estado seleccionado.")
                } else {
                    ForEach(pagos) { pago in
                        tarjetaPago(pago)
                    }
                }

                if let error {
                    Aviso(tipo: .peligro, titulo: "Error", mensaje: error)
                }
            }
            .padding(16)
        }
        .background(Tema.fondo.ignoresSafeArea())
        .navigationTitle("Conciliación")
        .navigationBarTitleDisplayMode(.inline)
        .refreshable { await cargar() }
        .task { await cargar() }
        .sheet(item: $pagoSeleccionado) { pago in
            detalleConciliacion(pago)
                .presentationDetents([.large])
        }
        .confirmationDialog("Motivo del rechazo",
                            isPresented: $mostrarRechazo, titleVisibility: .visible) {
            Button("El monto no coincide") { rechazar("MONTO_NO_COINCIDE") }
            Button("No se encontró el abono") { rechazar("NO_VERIFICABLE") }
            Button("Código duplicado") { rechazar("CODIGO_DUPLICADO") }
            Button("Cancelar", role: .cancel) {}
        }
    }

    private var filtrosVista: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(filtros, id: \.self) { valor in
                    Button {
                        filtro = valor
                        Task { await cargar() }
                    } label: {
                        Text(etiquetaFiltro(valor))
                            .font(.system(size: 12, weight: .semibold))
                            .padding(.horizontal, 12)
                            .padding(.vertical, 7)
                            .background(filtro == valor ? Tema.verde : Tema.superficie)
                            .foregroundStyle(filtro == valor ? .white : Tema.texto)
                            .clipShape(Capsule())
                    }
                }
            }
        }
    }

    private func tarjetaPago(_ pago: Pago) -> some View {
        let estado = Etiquetas.estadoPago(pago.estadoPago)

        return Tarjeta {
            VStack(alignment: .leading, spacing: 10) {
                HStack {
                    Text("Pago #\(pago.id) · Pedido #\(pago.pedidoId)")
                        .font(.system(size: 13, weight: .semibold))
                    Spacer()
                    EtiquetaEstado(texto: estado.texto, color: estado.color)
                }

                HStack {
                    Text("Esperado")
                        .font(.system(size: 11))
                        .foregroundStyle(Tema.textoSecundario)
                    Spacer()
                    Text(Tema.soles(pago.montoEsperado ?? pago.monto))
                        .font(.system(size: 14, weight: .bold))
                }

                if let recibido = pago.montoRecibido {
                    HStack {
                        Text("Declarado")
                            .font(.system(size: 11))
                            .foregroundStyle(Tema.textoSecundario)
                        Spacer()
                        Text(Tema.soles(recibido))
                            .font(.system(size: 12, weight: .medium))
                            .foregroundStyle(pago.montoEsperado == recibido ? Tema.exito : Tema.peligro)
                    }
                }

                if let codigo = pago.codigoOperacion {
                    Text("Operación: \(codigo)")
                        .font(.system(size: 11, design: .monospaced))
                        .foregroundStyle(Tema.textoSecundario)
                }

                if pago.estadoPago == "EN_VERIFICACION" {
                    Button {
                        pagoSeleccionado = pago
                        montoRecibido = NSDecimalNumber(
                            decimal: pago.montoEsperado ?? pago.monto).stringValue
                        codigoOperacion = pago.codigoOperacion ?? ""
                        observacion = ""
                    } label: {
                        Text("Revisar y conciliar")
                            .font(.system(size: 12, weight: .semibold))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                            .background(Tema.verde)
                            .foregroundStyle(.white)
                            .clipShape(RoundedRectangle(cornerRadius: 9))
                    }
                }
            }
        }
    }

    private func detalleConciliacion(_ pago: Pago) -> some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 14) {
                    Tarjeta {
                        VStack(spacing: 8) {
                            Text("Monto esperado")
                                .font(.system(size: 11))
                                .foregroundStyle(Tema.textoSecundario)
                            Text(Tema.soles(pago.montoEsperado ?? pago.monto))
                                .font(.system(size: 28, weight: .bold, design: .rounded))
                                .foregroundStyle(Tema.verde)
                        }
                        .frame(maxWidth: .infinity)
                    }

                    Tarjeta {
                        VStack(alignment: .leading, spacing: 10) {
                            Text("Verifica el abono real en la cuenta del comercio")
                                .font(.system(size: 12, weight: .semibold))

                            Aviso(tipo: .alerta, titulo: nil,
                                  mensaje: "No apruebes sin comprobar el depósito. El sistema no consulta al banco automáticamente.")

                            campo("Monto realmente recibido (S/)", texto: $montoRecibido,
                                  teclado: .decimalPad)
                            campo("Código de operación", texto: $codigoOperacion)
                            campo("Observación (opcional)", texto: $observacion)

                            if let esperado = pago.montoEsperado,
                               let recibido = Decimal(string: montoRecibido.replacingOccurrences(
                                of: ",", with: ".")),
                               esperado != recibido {
                                Aviso(tipo: .peligro, titulo: "Los montos no coinciden",
                                      mensaje: "El backend rechazará la aprobación. Debes registrar exactamente \(Tema.soles(esperado)).")
                            }
                        }
                    }

                    BotonPrincipal(titulo: "Aprobar pago", icono: "checkmark.seal.fill",
                                   cargando: procesando) {
                        Task { await aprobar(pago) }
                    }

                    Button(role: .destructive) {
                        mostrarRechazo = true
                    } label: {
                        Label("Rechazar pago", systemImage: "xmark.octagon")
                            .font(.system(size: 13, weight: .medium))
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                            .background(Tema.peligro.opacity(0.08))
                            .foregroundStyle(Tema.peligro)
                            .clipShape(RoundedRectangle(cornerRadius: 10))
                    }

                    if let error {
                        Aviso(tipo: .peligro, titulo: "Error", mensaje: error)
                    }
                }
                .padding(16)
            }
            .background(Tema.fondo.ignoresSafeArea())
            .navigationTitle("Conciliar pago")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cerrar") { pagoSeleccionado = nil }
                }
            }
        }
    }

    private func campo(_ etiqueta: String, texto: Binding<String>,
                       teclado: UIKeyboardType = .default) -> some View {
        VStack(alignment: .leading, spacing: 5) {
            Text(etiqueta)
                .font(.system(size: 11, weight: .semibold))
                .foregroundStyle(Tema.textoSecundario)
            TextField("", text: texto)
                .keyboardType(teclado)
                .autocorrectionDisabled()
                .padding(10)
                .background(Tema.fondo)
                .clipShape(RoundedRectangle(cornerRadius: 8))
        }
    }

    // MARK: - Acciones

    private func cargar() async {
        cargando = true
        do {
            pagos = try await pedidos.pagosPendientes(estado: filtro)
            error = nil
        } catch let apiError as APIError {
            error = apiError.message
        } catch {
            error = "No se pudo cargar la cola de pagos."
        }
        cargando = false
    }

    private func aprobar(_ pago: Pago) async {
        let limpio = montoRecibido.replacingOccurrences(of: ",", with: ".")
        guard let monto = Decimal(string: limpio), monto > 0 else {
            error = "Ingresa el monto realmente recibido."
            return
        }

        procesando = true
        error = nil

        do {
            _ = try await pedidos.aprobar(
                pagoId: pago.id,
                montoRecibido: monto,
                codigoOperacion: codigoOperacion.isEmpty ? nil : codigoOperacion,
                observacion: observacion.isEmpty ? nil : observacion)
            pagoSeleccionado = nil
            await cargar()
        } catch let apiError as APIError {
            error = apiError.message
        } catch {
            error = "No se pudo aprobar el pago."
        }

        procesando = false
    }

    private func rechazar(_ motivo: String) {
        guard let pago = pagoSeleccionado else { return }
        Task {
            procesando = true
            defer { procesando = false }
            do {
                _ = try await pedidos.rechazar(
                    pagoId: pago.id, motivo: motivo,
                    observacion: observacion.isEmpty ? nil : observacion)
                pagoSeleccionado = nil
                await cargar()
            } catch let apiError as APIError {
                error = apiError.message
            } catch {
                error = "No se pudo rechazar el pago."
            }
        }
    }

    private func etiquetaFiltro(_ valor: String) -> String {
        switch valor {
        case "EN_VERIFICACION": return "Por verificar"
        case "PENDIENTE": return "Pendientes"
        case "COMPLETADO": return "Aprobados"
        case "RECHAZADO": return "Rechazados"
        default: return "Todos"
        }
    }
}

/// Listado de pedidos para administración.
struct AdminPedidosView: View {

    @Environment(PedidoStore.self) private var pedidos

    @State private var filtro: String?

    private var filtrados: [Pedido] {
        guard let filtro else { return pedidos.pedidos }
        return pedidos.pedidos.filter { $0.estadoPedido == filtro }
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 14) {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        boton("Todos", activo: filtro == nil) { filtro = nil }
                        ForEach(["PENDIENTE", "PAGADO", "EN_PROCESO", "ENVIADO",
                                 "ENTREGADO", "CANCELADO"], id: \.self) { estado in
                            boton(Etiquetas.estadoPedido(estado).texto,
                                  activo: filtro == estado) { filtro = estado }
                        }
                    }
                }

                ForEach(filtrados) { pedido in
                    NavigationLink {
                        DetallePedidoView(pedidoId: pedido.id)
                    } label: {
                        Tarjeta {
                            VStack(alignment: .leading, spacing: 8) {
                                HStack {
                                    Text("#\(pedido.id) · \(pedido.nombreCliente)")
                                        .font(.system(size: 13, weight: .semibold))
                                        .lineLimit(1)
                                    Spacer()
                                    Text(Tema.soles(pedido.total))
                                        .font(.system(size: 14, weight: .bold))
                                }
                                HStack(spacing: 6) {
                                    let estado = Etiquetas.estadoPedido(pedido.estadoPedido)
                                    EtiquetaEstado(texto: estado.texto, color: estado.color)
                                    let pago = Etiquetas.estadoPago(pedido.pago?.estadoPago)
                                    EtiquetaEstado(texto: pago.texto, color: pago.color)
                                }
                            }
                        }
                    }
                    .buttonStyle(.plain)
                }
            }
            .padding(16)
        }
        .background(Tema.fondo.ignoresSafeArea())
        .navigationTitle("Pedidos")
        .navigationBarTitleDisplayMode(.inline)
        .refreshable { await pedidos.cargar() }
        .task { await pedidos.cargar() }
    }

    private func boton(_ titulo: String, activo: Bool,
                       accion: @escaping () -> Void) -> some View {
        Button(action: accion) {
            Text(titulo)
                .font(.system(size: 12, weight: .semibold))
                .padding(.horizontal, 12)
                .padding(.vertical, 7)
                .background(activo ? Tema.verde : Tema.superficie)
                .foregroundStyle(activo ? .white : Tema.texto)
                .clipShape(Capsule())
        }
    }
}
