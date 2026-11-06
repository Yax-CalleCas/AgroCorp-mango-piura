import SwiftUI

/// Login con bloqueo progresivo.
///
/// Refleja fielmente BR-A03/A04/A14:
///  - Fallos 1 y 2: mensaje genérico + intentos restantes.
///  - Fallo 3: cuenta bloqueada con countdown y submit deshabilitado.
///  - Nunca se revela si el correo existe.
struct LoginView: View {

    @Environment(SesionStore.self) private var sesion

    @State private var email = ""
    @State private var password = ""
    @State private var mostrarPassword = false
    @State private var error: String?
    @State private var intentosRestantes: Int?
    @State private var segundosBloqueo = 0
    @State private var temporizador: Timer?
    @State private var mostrarRegistro = false

    private var formularioValido: Bool {
        email.contains("@") && email.contains(".") && password.count >= 6
    }

    private var bloqueado: Bool { segundosBloqueo > 0 }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 24) {
                    encabezado

                    VStack(alignment: .leading, spacing: 14) {
                        campoEmail
                        campoPassword

                        if let error {
                            avisoError(error)
                        }

                        BotonPrincipal(
                            titulo: bloqueado
                                ? "Bloqueado · \(formatearSegundos(segundosBloqueo))"
                                : "Iniciar sesión",
                            icono: bloqueado ? "lock.fill" : "arrow.right",
                            cargando: sesion.cargando,
                            deshabilitado: !formularioValido || bloqueado
                        ) {
                            Task { await entrar() }
                        }

                        Button {
                            mostrarRegistro = true
                        } label: {
                            HStack(spacing: 3) {
                                Text("¿No tienes cuenta?")
                                    .foregroundStyle(Tema.textoSecundario)
                                Text("Regístrate")
                                    .foregroundStyle(Tema.verde)
                                    .bold()
                            }
                            .font(.system(size: 13))
                            .frame(maxWidth: .infinity)
                        }
                        .padding(.top, 4)
                    }
                    .padding(20)
                    .background(Tema.superficie)
                    .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
                    .shadow(color: .black.opacity(0.06), radius: 12, y: 4)

                    Text("Demo: cliente@agrocorp.com · AgroCorp2026")
                        .font(.system(size: 11))
                        .foregroundStyle(Tema.textoSecundario)
                }
                .padding(20)
            }
            .background(Tema.fondo.ignoresSafeArea())
            .scrollDismissesKeyboard(.interactively)
            .sheet(isPresented: $mostrarRegistro) {
                RegistroView()
            }
            .onDisappear { detenerTemporizador() }
        }
    }

    // MARK: - Subvistas

    private var encabezado: some View {
        VStack(spacing: 10) {
            ZStack {
                RoundedRectangle(cornerRadius: 18, style: .continuous)
                    .fill(LinearGradient(colors: [Tema.verde, Tema.verdeOscuro],
                                         startPoint: .topLeading, endPoint: .bottomTrailing))
                    .frame(width: 64, height: 64)

                Image(systemName: "leaf.fill")
                    .font(.system(size: 28))
                    .foregroundStyle(.white)
            }

            Text("AgroCorp Mango")
                .font(.system(size: 24, weight: .bold, design: .rounded))

            Text("Gestión agronómica para la campaña de Piura")
                .font(.system(size: 13))
                .foregroundStyle(Tema.textoSecundario)
                .multilineTextAlignment(.center)
        }
        .padding(.top, 24)
    }

    private var campoEmail: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("Correo electrónico")
                .font(.system(size: 12, weight: .semibold))

            HStack {
                Image(systemName: "envelope").foregroundStyle(Tema.textoSecundario)
                TextField("tu@correo.com", text: $email)
                    .textContentType(.emailAddress)
                    .keyboardType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
            }
            .padding(12)
            .background(Tema.fondo)
            .clipShape(RoundedRectangle(cornerRadius: 10))
        }
    }

    private var campoPassword: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text("Contraseña")
                .font(.system(size: 12, weight: .semibold))

            HStack {
                Image(systemName: "lock").foregroundStyle(Tema.textoSecundario)

                if mostrarPassword {
                    TextField("Mínimo 6 caracteres", text: $password)
                        .textContentType(.password)
                } else {
                    SecureField("Mínimo 6 caracteres", text: $password)
                        .textContentType(.password)
                }

                Button {
                    mostrarPassword.toggle()
                } label: {
                    Image(systemName: mostrarPassword ? "eye.slash" : "eye")
                        .foregroundStyle(Tema.textoSecundario)
                }
            }
            .padding(12)
            .background(Tema.fondo)
            .clipShape(RoundedRectangle(cornerRadius: 10))
        }
    }

    private func avisoError(_ mensaje: String) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(alignment: .top, spacing: 8) {
                Image(systemName: "exclamationmark.triangle.fill")
                    .foregroundStyle(Tema.peligro)
                    .font(.system(size: 14))

                Text(mensaje)
                    .font(.system(size: 12))
                    .foregroundStyle(Tema.peligro)
                    .fixedSize(horizontal: false, vertical: true)
            }

            if let intentosRestantes, intentosRestantes > 0 {
                Text("Te \(intentosRestantes == 1 ? "queda" : "quedan") \(intentosRestantes) intento\(intentosRestantes == 1 ? "" : "s") antes del bloqueo temporal.")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(Tema.peligro)
            }

            if bloqueado {
                Text("Podrás intentar de nuevo en \(formatearSegundos(segundosBloqueo)).")
                    .font(.system(size: 11))
                    .foregroundStyle(Tema.peligro)
            }
        }
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Tema.peligro.opacity(0.08))
        .clipShape(RoundedRectangle(cornerRadius: 10))
    }

    // MARK: - Acciones

    private func entrar() async {
        error = nil
        intentosRestantes = nil

        let resultado = await sesion.iniciarSesion(email: email, password: password)

        switch resultado {
        case .exito:
            email = ""
            password = ""

        case .fallo(let mensaje, let restantes, _):
            error = mensaje
            intentosRestantes = restantes

        case .bloqueado(let segundos, let mensaje, _):
            error = mensaje
            iniciarCountdown(segundos)
        }
    }

    private func iniciarCountdown(_ segundos: Int) {
        detenerTemporizador()
        segundosBloqueo = max(0, segundos)

        let deadline = Date().addingTimeInterval(TimeInterval(segundos))

        temporizador = Timer.scheduledTimer(withTimeInterval: 1, repeats: true) { timer in
            Task { @MainActor in
                let restante = Int(deadline.timeIntervalSinceNow)
                if restante > 0 {
                    segundosBloqueo = restante
                } else {
                    timer.invalidate()
                    segundosBloqueo = 0
                    error = "Ya puedes intentar iniciar sesión nuevamente."
                    temporizador = nil
                }
            }
        }
    }

    private func detenerTemporizador() {
        temporizador?.invalidate()
        temporizador = nil
    }

    private func formatearSegundos(_ total: Int) -> String {
        let minutos = total / 60
        let segundos = total % 60
        return String(format: "%02d:%02d", minutos, segundos)
    }
}
