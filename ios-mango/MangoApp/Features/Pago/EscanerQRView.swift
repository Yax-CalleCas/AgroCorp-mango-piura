import UIKit
import AVFoundation
import SwiftUI

/// Vista de cámara para escanear el QR de pago.
struct EscanerQRView: View {

    let alDetectar: (String) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var estado = EstadoEscanerQR.inicial
    @State private var errorCamara: String?

    var body: some View {
        NavigationStack {
            ZStack {
                Color.black.ignoresSafeArea()

                switch estado {
                case .inicial, .escaneando:
                    VistaCamaraQR { codigo in
                        alDetectar(codigo)
                        dismiss()
                    }
                    .ignoresSafeArea()

                    reticulado

                case .denegado:
                    mensaje(
                        icono: "camera.fill",
                        titulo: "Cámara no autorizada",
                        mensaje: "Habilita el acceso a la cámara en Ajustes para escanear el QR.",
                        accion: "Abrir Ajustes") {
                            if let url = URL(string: UIApplication.openSettingsURLString) {
                                UIApplication.shared.open(url)
                            }
                        }

                case .error(let detalle):
                    mensaje(icono: "exclamationmark.triangle.fill",
                            titulo: "Código no válido",
                            mensaje: detalle,
                            accion: "Reintentar") {
                        estado = .escaneando
                    }

                case .detectado:
                    EmptyView()
                }
            }
            .navigationTitle("Escanear QR")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancelar") { dismiss() }
                        .foregroundStyle(.white)
                }
            }
            .task {
                // La vista de cámara gestiona su propio permiso; aquí solo se
                // refleja el resultado para dar un mensaje claro al usuario.
                switch AVCaptureDevice.authorizationStatus(for: .video) {
                case .authorized:
                    estado = .escaneando
                case .notDetermined:
                    let concedido = await AVCaptureDevice.requestAccess(for: .video)
                    estado = concedido ? .escaneando : .denegado
                case .denied, .restricted:
                    estado = .denegado
                @unknown default:
                    estado = .escaneando
                }
            }
        }
    }

    private var reticulado: some View {
        VStack(spacing: 16) {
            Spacer()

            RoundedRectangle(cornerRadius: 20)
                .stroke(Color.white, style: StrokeStyle(lineWidth: 3, dash: [20, 10]))
                .frame(width: 250, height: 250)
                .overlay(
                    Image(systemName: "qrcode.viewfinder")
                        .font(.system(size: 44))
                        .foregroundStyle(.white.opacity(0.25))
                )

            Text("Apunta al código QR de pago")
                .font(.system(size: 14, weight: .medium))
                .foregroundStyle(.white)

            Spacer()
        }
    }

    private func mensaje(icono: String, titulo: String, mensaje: String,
                         accion: String, handler: @escaping () -> Void) -> some View {
        VStack(spacing: 14) {
            Image(systemName: icono)
                .font(.system(size: 44))
                .foregroundStyle(.white.opacity(0.7))

            Text(titulo)
                .font(.system(size: 18, weight: .semibold))
                .foregroundStyle(.white)

            Text(mensaje)
                .font(.system(size: 13))
                .foregroundStyle(.white.opacity(0.7))
                .multilineTextAlignment(.center)
                .padding(.horizontal, 40)

            Button(accion, action: handler)
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(Tema.verdeOscuro)
                .padding(.horizontal, 20)
                .padding(.vertical, 10)
                .background(.white)
                .clipShape(Capsule())
        }
    }
}
