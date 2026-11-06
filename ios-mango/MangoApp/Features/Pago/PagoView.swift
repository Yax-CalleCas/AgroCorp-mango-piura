import SwiftUI
import UIKit

/// Flujo de pago de un pedido.
///
/// Respeta estrictamente el contrato del backend:
///  - Solo dos modalidades: TRANSFERENCIA_QR y PAGO_EN_TIENDA.
///  - El QR lo genera el servidor y el monto viene en `montoEsperado`.
///  - El cliente declara el comprobante; el backend decide EN_VERIFICACION.
///  - PAGO_EN_TIENDA nunca se muestra como pagado.
///  - Polling cada 5 s mientras está en verificación.
struct PagoView: View {

    let pedido: Pedido

    @Environment(PedidoStore.self) private var pedidos
    @Environment(\.dismiss) private var dismiss

    @State private var modalidad = "TRANSFERENCIA_QR"
    @State private var intencion: PagoIntencionResponse?
    @State private var imagenQR: UIImage?
    @State private var generando = false
    @State private var declarando = false
    @State private var error: String?
    @State private var detalleError: APIError?
    @State private var codigoOperacion = ""
    @State private var montoDeclarado = ""
    @State private var segundosRestantes = 0
    @State private var temporizadorQR: Timer?
    @State private var tareaPolling: Task<Void, Never>?
    @State private var mostrarEscaner = false

    private var qrVencido: Bool { segundosRestantes <= 0 && intencion != nil }

    private var montoEsperadoTexto: String {
        guard let intencion else { return Tema.soles(pedido.total) }
        return Tema.soles(intencion.montoEsperado)
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    encabezadoMonto

                    if intencion == nil {
                        selectorModalidad
                    } else if intencion?.modalidadPago == "PAGO_EN_TIENDA" {
                        vistaTienda
                    } else {
                        vistaQR
                    }
                }
                .padding(16)
            }
            .background(Tema.fondo.ignoresSafeArea())
            .navigationTitle("Pagar pedido")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cerrar") {
                        detenerTodo()
                        dismiss()
                    }
                }
            }
            .sheet(isPresented: $mostrarEscaner) {
                EscanerQRView { codigo in
                    mostrarEscaner = false
                    procesarCodigoEscaneado(codigo)
                }
            }
            .onDisappear { detenerTodo() }
        }
    }

    // MARK: - Encabezado

    private var encabezadoMonto: some View {
        Tarjeta {
            VStack(spacing: 8) {
                Text("Pedido #\(pedido.id)")
                    .font(.system(size: 12, weight: .medium))
                    .foregroundStyle(Tema.textoSecundario)

                Text(montoEsperadoTexto)
                    .font(.system(size: 34, weight: .bold, design: .rounded))
                    .foregroundStyle(Tema.verde)

                Text("Monto exacto a transferir")
                    .font(.system(size: 11))
                    .foregroundStyle(Tema.textoSecundario)
            }
            .frame(maxWidth: .infinity)
        }
    }

    // MARK: - Selector

    private var selectorModalidad: some View {
        VStack(spacing: 12) {
            opcionModalidad(
                valor: "TRANSFERENCIA_QR",
                icono: "qrcode",
                titulo: "Transferencia QR",
                detalle: "El sistema genera un QR con el monto exacto. Escanéalo, transfiere y declara el número de operación.")

            opcionModalidad(
                valor: "PAGO_EN_TIENDA",
                icono: "building.columns",
                titulo: "Pagar en tienda",
                detalle: "Pagas en caja. Tu pedido quedará NO PAGADO hasta que el cajero confirme el cobro.")

            Aviso(tipo: .info, titulo: "Pago verificado",
                  mensaje: "No se aceptan pagos parciales ni montos distintos. Si transfieres otro importe, el pago se rechaza y deberás pagar el monto exacto.")

            if let error {
                Aviso(tipo: .peligro, titulo: "Error", mensaje: error)
            }

            BotonPrincipal(
                titulo: modalidad == "PAGO_EN_TIENDA" ? "Confirmar pago en tienda" : "Generar QR",
                icono: modalidad == "PAGO_EN_TIENDA" ? "checkmark" : "qrcode",
                cargando: generando) {
                    Task { await crearIntencion() }
                }
        }
    }

    private func opcionModalidad(valor: String, icono: String, titulo: String,
                                 detalle: String) -> some View {
        Button {
            modalidad = valor
        } label: {
            HStack(alignment: .top, spacing: 12) {
                Image(systemName: icono)
                    .font(.system(size: 20))
                    .foregroundStyle(modalidad == valor ? .white : Tema.verde)
                    .frame(width: 40, height: 40)
                    .background(modalidad == valor ? Tema.verde : Tema.verdeClaro)
                    .clipShape(RoundedRectangle(cornerRadius: 10))

                VStack(alignment: .leading, spacing: 4) {
                    Text(titulo)
                        .font(.system(size: 14, weight: .semibold))
                        .foregroundStyle(Tema.texto)
                    Text(detalle)
                        .font(.system(size: 11))
                        .foregroundStyle(Tema.textoSecundario)
                        .multilineTextAlignment(.leading)
                        .fixedSize(horizontal: false, vertical: true)
                }

                Spacer(minLength: 0)
            }
            .padding(14)
            .background(Tema.superficie)
            .clipShape(RoundedRectangle(cornerRadius: Tema.radio))
            .overlay(
                RoundedRectangle(cornerRadius: Tema.radio)
                    .stroke(modalidad == valor ? Tema.verde : Color.black.opacity(0.06),
                            lineWidth: modalidad == valor ? 2 : 1))
        }
        .buttonStyle(.plain)
    }

    // MARK: - Pago en tienda

    private var vistaTienda: some View {
        VStack(spacing: 14) {
            Aviso(tipo: .alerta, titulo: "Pedido NO PAGADO",
                  mensaje: intencion?.instrucciones
                    ?? "Acércate a caja para pagar. El pedido sigue pendiente hasta que se confirme el cobro.")

            Tarjeta {
                VStack(spacing: 10) {
                    HStack {
                        Text("Monto a pagar en caja")
                            .font(.system(size: 13))
                            .foregroundStyle(Tema.textoSecundario)
                        Spacer()
                        Text(montoEsperadoTexto)
                            .font(.system(size: 20, weight: .bold))
                    }

                    Divider()

                    HStack {
                        Text("Estado del pedido")
                            .font(.system(size: 13))
                            .foregroundStyle(Tema.textoSecundario)
                        Spacer()
                        EtiquetaEstado(texto: "Pendiente", color: Tema.alerta)
                    }
                }
            }

            BotonPrincipal(titulo: "Entendido", icono: "checkmark") {
                dismiss()
            }
        }
    }

    // MARK: - QR

    private var vistaQR: some View {
        VStack(spacing: 14) {
            Tarjeta {
                VStack(spacing: 14) {
                    if let imagenQR {
                        Image(uiImage: imagenQR)
                            .interpolation(.none)
                            .resizable()
                            .scaledToFit()
                            .frame(width: 200, height: 200)
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    } else {
                        ProgressView()
                            .frame(width: 200, height: 200)
                    }

                    if let referencia = intencion?.qr?.referencia {
                        VStack(spacing: 4) {
                            Text("Referencia")
                                .font(.system(size: 10, weight: .medium))
                                .foregroundStyle(Tema.textoSecundario)
                            Text(referencia)
                                .font(.system(size: 13, weight: .semibold, design: .monospaced))
                                .textSelection(.enabled)
                        }
                    }

                    contadorQR

                    Button {
                        mostrarEscaner = true
                    } label: {
                        Label("Escanear el QR con la cámara", systemImage: "camera.viewfinder")
                            .font(.system(size: 12, weight: .medium))
                            .foregroundStyle(Tema.verde)
                    }
                }
                .frame(maxWidth: .infinity)
            }

            if qrVencido {
                Aviso(tipo: .peligro, titulo: "QR expirado",
                      mensaje: "Por seguridad el QR tiene vigencia limitada. Genera uno nuevo para continuar.")

                BotonPrincipal(titulo: "Regenerar QR", icono: "arrow.clockwise") {
                    Task { await regenerar() }
                }
            } else {
                formularioComprobante
            }
        }
    }

    private var contadorQR: some View {
        HStack(spacing: 6) {
            Image(systemName: qrVencido ? "exclamationmark.triangle.fill" : "clock")
                .font(.system(size: 12))
                .foregroundStyle(qrVencido ? Tema.peligro : Tema.textoSecundario)

            if qrVencido {
                Text("El QR expiró")
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(Tema.peligro)
            } else {
                Text("Expira en \(formatear(segundosRestantes))")
                    .font(.system(size: 12, weight: .medium))
                    .foregroundStyle(Tema.textoSecundario)
            }
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 5)
        .background(Tema.fondo)
        .clipShape(Capsule())
    }

    private var formularioComprobante: some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: 12) {
                Text("Ya realicé el pago")
                    .font(.system(size: 14, weight: .semibold))

                Text("Declara el número de operación y el monto que transferiste. El servidor comprobará que coincida exactamente.")
                    .font(.system(size: 11))
                    .foregroundStyle(Tema.textoSecundario)
                    .fixedSize(horizontal: false, vertical: true)

                VStack(alignment: .leading, spacing: 5) {
                    Text("N° de operación")
                        .font(.system(size: 11, weight: .semibold))
                    TextField("Ej. 123456789", text: $codigoOperacion)
                        .textInputAutocapitalization(.characters)
                        .autocorrectionDisabled()
                        .padding(10)
                        .background(Tema.fondo)
                        .clipShape(RoundedRectangle(cornerRadius: 8))
                }

                VStack(alignment: .leading, spacing: 5) {
                    Text("Monto transferido (S/)")
                        .font(.system(size: 11, weight: .semibold))
                    TextField("0.00", text: $montoDeclarado)
                        .keyboardType(.decimalPad)
                        .padding(10)
                        .background(Tema.fondo)
                        .clipShape(RoundedRectangle(cornerRadius: 8))
                }

                if let error {
                    bannerRechazo
                }

                BotonPrincipal(
                    titulo: "Declarar pago",
                    icono: "paperplane.fill",
                    cargando: declarando,
                    deshabilitado: !puedeDeclarar) {
                        Task { await declarar() }
                    }
            }
        }
    }

    private var bannerRechazo: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(alignment: .top, spacing: 8) {
                Image(systemName: "xmark.octagon.fill")
                    .foregroundStyle(Tema.peligro)
                    .font(.system(size: 14))
                Text(error ?? "")
                    .font(.system(size: 12, weight: .medium))
                    .foregroundStyle(Tema.peligro)
                    .fixedSize(horizontal: false, vertical: true)
            }

            if let detalleError, detalleError.motivo == "MONTO_NO_COINCIDE" {
                Divider()

                HStack {
                    Text("Esperado")
                        .font(.system(size: 11))
                        .foregroundStyle(Tema.textoSecundario)
                    Spacer()
                    Text(Tema.soles(detalleError.montoEsperado ?? pedido.total))
                        .font(.system(size: 12, weight: .bold))
                }

                if let recibido = detalleError.montoRecibido {
                    HStack {
                        Text("Declarado")
                            .font(.system(size: 11))
                            .foregroundStyle(Tema.textoSecundario)
                        Spacer()
                        Text(Tema.soles(recibido))
                            .font(.system(size: 12, weight: .semibold))
                            .foregroundStyle(Tema.peligro)
                    }
                }

                if let accion = detalleError.accionSugerida {
                    Text(accion)
                        .font(.system(size: 11))
                        .foregroundStyle(Tema.textoSecundario)
                }
            }
        }
        .padding(10)
        .background(Tema.peligro.opacity(0.07))
        .clipShape(RoundedRectangle(cornerRadius: 8))
    }

    // MARK: - Acciones

    private var decimalDeclarado: Decimal? {
        let limpio = montoDeclarado
            .replacingOccurrences(of: ",", with: ".")
            .trimmingCharacters(in: .whitespaces)
        guard let valor = Decimal(string: limpio), valor > 0 else { return nil }
        return valor
    }

    /// Comparación tolerante para habilitar el botón sin exigir formato exacto.
    private var puedeDeclarar: Bool {
        !codigoOperacion.trimmingCharacters(in: .whitespaces).isEmpty
            && decimalDeclarado != nil
    }

    private func crearIntencion() async {
        generando = true
        error = nil
        detalleError = nil

        do {
            let respuesta = try await pedidos.crearIntencion(
                pedidoId: pedido.id, modalidad: modalidad)
            intencion = respuesta

            if respuesta.modalidadPago == "TRANSFERENCIA_QR" {
                await cargarQR()

                if let expira = respuesta.qr?.expiraEn,
                   let fecha = FechaAPI.parsear(expira) {
                    iniciarContador(hasta: fecha)
                    NotificacionService.programarAvisoExpiracionQr(
                        referencia: respuesta.qr?.referencia ?? "",
                        expiraEn: fecha)
                }
                iniciarPolling()
            } else {
                // PAGO_EN_TIENDA: no hay QR ni polling; se confirma en caja.
                detenerTodo()
            }
        } catch let apiError as APIError {
            error = apiError.message
            detalleError = apiError
        } catch {
            error = "No se pudo iniciar el pago."
        }

        generando = false
    }

    private func regenerar() async {
        detenerTodo()
        intencion = nil
        imagenQR = nil
        await crearIntencion()
    }

    private func cargarQR() async {
        do {
            let data = try await pedidos.qr(pedidoId: pedido.id)
            if let imagen = UIImage(data: data) {
                imagenQR = imagen
            }
        } catch let apiError as APIError {
            error = apiError.message
        } catch {
            error = "No se pudo cargar el QR."
        }
    }

    private func declarar() async {
        guard let intencion, let monto = decimalDeclarado else { return }

        declarando = true
        error = nil
        detalleError = nil

        // Confirmación biométrica antes de enviar el comprobante.
        if BiometriaService.disponible {
            let resultado = await BiometriaService.autenticar(
                motivo: "Confirma el pago del pedido #\(pedido.id) por \(Tema.soles(monto))")
            if case .cancelado = resultado {
                declarando = false
                return
            }
        }

        do {
            let pago = try await pedidos.declararPago(
                pedidoId: pedido.id,
                codigoOperacion: codigoOperacion.trimmingCharacters(in: .whitespaces).uppercased(),
                montoDeclarado: monto,
                referenciaQr: intencion.qr?.referencia ?? "")

            await NotificacionService.notificarEstadoPago(
                pedidoId: pedido.id,
                estado: pago.estadoPago,
                motivo: pago.motivoRechazo)

            detenerTodo()
            dismiss()
        } catch let apiError as APIError {
            detalleError = apiError
            error = apiError.message
            await NotificacionService.notificarEstadoPago(
                pedidoId: pedido.id,
                estado: "RECHAZADO",
                motivo: apiError.motivo)
        } catch {
            error = "No se pudo declarar el pago."
        }

        declarando = false
    }

    private func procesarCodigoEscaneado(_ codigo: String) {
        let resultado = QrPayloadParser.parsear(codigo)

        if let errorCodigo = resultado.error {
            error = errorCodigo
            return
        }

        if let monto = resultado.monto {
            montoDeclarado = NSDecimalNumber(decimal: monto).stringValue
        }

        error = nil

        // La referencia se valida contra el servidor al declarar.
        if let referencia = resultado.referencia,
           referencia != intencion?.qr?.referencia {
            error = "Este QR no corresponde al pago vigente. Verifica el pedido."
        }
    }

    // MARK: - Temporizadores

    private func iniciarContador(hasta fecha: Date) {
        temporizadorQR?.invalidate()
        actualizarSegundos(hasta: fecha)

        temporizadorQR = Timer.scheduledTimer(withTimeInterval: 1, repeats: true) { timer in
            Task { @MainActor in
                let restantes = Int(fecha.timeIntervalSinceNow)
                segundosRestantes = max(0, restantes)

                if restantes <= 0 {
                    timer.invalidate()
                    temporizadorQR = nil
                }
            }
        }
    }

    private func actualizarSegundos(hasta fecha: Date) {
        let restantes = Int(fecha.timeIntervalSinceNow)
        segundosRestantes = max(0, restantes)

        if restantes <= 0 {
            temporizadorQR?.invalidate()
            temporizadorQR = nil
        }
    }

    private func iniciarPolling() {
        tareaPolling?.cancel()

        // Nota: `self` es un struct (View). No se puede usar `[weak self]`;
        // el almacenamiento de @State es compartido, así que las mutaciones
        // desde la Task sí actualizan la vista.
        tareaPolling = Task {
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: AppConfig.pollingPagoSegundos * 1_000_000_000)
                if Task.isCancelled { return }
                if qrVencido { return }

                do {
                    let pago = try await pedidos.estadoPago(pedidoId: pedido.id)

                    if pago.completo {
                        await NotificacionService.notificarEstadoPago(
                            pedidoId: pedido.id, estado: pago.estadoPago, motivo: nil)
                        detenerTodo()
                        dismiss()
                        return
                    }

                    if pago.fueRechazado || pago.expirado {
                        error = pago.fueRechazado
                            ? Etiquetas.motivoRechazo(pago.motivoRechazo)
                            : "El QR expiró. Genera uno nuevo."
                        return
                    }
                } catch {
                    // Un fallo transitorio de red no rompe el polling.
                }
            }
        }
    }

    private func detenerTodo() {
        temporizadorQR?.invalidate()
        temporizadorQR = nil
        tareaPolling?.cancel()
        tareaPolling = nil
    }

    private func formatear(_ total: Int) -> String {
        String(format: "%02d:%02d", total / 60, total % 60)
    }
}
