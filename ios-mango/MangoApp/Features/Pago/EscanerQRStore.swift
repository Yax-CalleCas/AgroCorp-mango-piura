import AVFoundation
import SwiftUI
import UIKit

/// Estado del escáner, fuera de la clase para no heredar su aislamiento de actor.
enum EstadoEscanerQR: Equatable {
    case inicial
    case escaneando
    case detectado(String)
    case denegado
    case error(String)
}

/// Decodifica el payload del QR sin depender de la UI.
enum QrPayloadParser {

    /// El payload del backend:
    /// `{"ref":"QR-...","pedidoId":"1","monto":"258.00","moneda":"PEN","expiraEn":"...","firma":"..."}`
    ///
    /// El monto se muestra pero NUNCA se usa para pagar: el servidor manda.
    static func parsear(_ codigo: String) -> (referencia: String?, monto: Decimal?, error: String?) {
        guard let data = codigo.data(using: .utf8),
              let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any]
        else {
            if let referencia = extraerReferenciaDeTexto(codigo) {
                return (referencia, nil, nil)
            }
            return (nil, nil, "El código no es un QR de pago de AgroCorp.")
        }

        let referencia = json["ref"] as? String

        var monto: Decimal?
        if let montoTexto = json["monto"] as? String {
            monto = Decimal(string: montoTexto)
        } else if let numero = json["monto"] as? Double {
            monto = Decimal(numero)
        }

        if referencia == nil {
            return (nil, nil, "El QR no contiene una referencia de pago válida.")
        }
        return (referencia, monto, nil)
    }

    private static func extraerReferenciaDeTexto(_ texto: String) -> String? {
        // Formato del QR estático: "...|REF:QR-123|PEDIDO:4"
        guard let rango = texto.range(of: "REF:") else { return nil }
        let resto = texto[rango.upperBound...]
        let referencia = resto.split(separator: "|").first.map(String.init)
        return referencia?.isEmpty == false ? referencia : nil
    }
}

/// Escáner de QR con la **cámara** (AVFoundation).
///
/// Herramienta nativa #3 de la rúbrica.
///
/// Uso: al pulsar "Escanear QR", la app abre la cámara, lee el payload firmado
/// y precarga la referencia y el monto esperado. El servidor vuelve a validar
/// la referencia: el escaneo es comodidad, no autorización.
@MainActor
@Observable
final class EscanerQRStore {

    private(set) var estado: EstadoEscanerQR = .inicial
    private(set) var referenciaDetectada: String?
    private(set) var montoDetectado: Decimal?

    func solicitarPermiso() async -> Bool {
        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized:
            return true
        case .notDetermined:
            return await AVCaptureDevice.requestAccess(for: .video)
        default:
            estado = .denegado
            return false
        }
    }

    func iniciar() async {
        guard await solicitarPermiso() else { return }
        estado = .escaneando
    }

    func detener() {
        if case .escaneando = estado {
            estado = .inicial
        }
    }

    /// Procesa el texto leído del QR. Delega el decodificado en QrPayloadParser.
    func procesar(codigo: String) {
        let resultado = QrPayloadParser.parsear(codigo)

        if let error = resultado.error {
            estado = .error(error)
            return
        }

        referenciaDetectada = resultado.referencia
        montoDetectado = resultado.monto
        estado = .detectado(codigo)
    }

    func reiniciar() {
        referenciaDetectada = nil
        montoDetectado = nil
        estado = .inicial
    }
}

// MARK: - Vista de cámara

/// `UIViewControllerRepresentable` que muestra la cámara y entrega el primer
/// QR detectado. Se detiene sola al encontrar un código para no consumir batería.
struct VistaCamaraQR: UIViewControllerRepresentable {

    let alDetectar: (String) -> Void

    func makeUIViewController(context: Context) -> ControladorCamara {
        let controlador = ControladorCamara()
        controlador.alDetectar = alDetectar
        return controlador
    }

    func updateUIViewController(_ uiViewController: ControladorCamara, context: Context) {}

    static func dismantleUIViewController(_ uiViewController: ControladorCamara,
                                          coordinator: ()) {
        uiViewController.detener()
    }
}

final class ControladorCamara: UIViewController, AVCaptureMetadataOutputObjectsDelegate {

    var alDetectar: ((String) -> Void)?

    private let sesion = AVCaptureSession()
    private var capa: AVCaptureVideoPreviewLayer?
    private var yaDetecto = false

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .black
        configurar()
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        capa?.frame = view.bounds
    }

    override func viewWillAppear(_ animated: Bool) {
        super.viewWillAppear(animated)
        if !sesion.isRunning {
            DispatchQueue.global(qos: .userInitiated).async { [weak self] in
                self?.sesion.startRunning()
            }
        }
    }

    override func viewWillDisappear(_ animated: Bool) {
        super.viewWillDisappear(animated)
        detener()
    }

    func detener() {
        if sesion.isRunning {
            sesion.stopRunning()
        }
    }

    private func configurar() {
        guard let dispositivo = AVCaptureDevice.default(for: .video),
              let entrada = try? AVCaptureDeviceInput(device: dispositivo),
              sesion.canAddInput(entrada)
        else {
            return
        }
        sesion.addInput(entrada)

        let salida = AVCaptureMetadataOutput()
        guard sesion.canAddOutput(salida) else { return }
        sesion.addOutput(salida)

        salida.setMetadataObjectsDelegate(self, queue: .main)
        salida.metadataObjectTypes = [.qr]

        let capa = AVCaptureVideoPreviewLayer(session: sesion)
        capa.videoGravity = .resizeAspectFill
        capa.frame = view.bounds
        view.layer.addSublayer(capa)
        self.capa = capa
    }

    func metadataOutput(_ output: AVCaptureMetadataOutput,
                        didOutput metadataObjects: [AVMetadataObject],
                        from connection: AVCaptureConnection) {
        guard !yaDetecto,
              let objeto = metadataObjects.first as? AVMetadataMachineReadableCodeObject,
              let valor = objeto.stringValue
        else { return }

        yaDetecto = true
        detener()
        alDetectar?(valor)
    }
}
