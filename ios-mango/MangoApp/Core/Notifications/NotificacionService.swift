import Foundation
import UserNotifications

/// Notificaciones locales de estado de pago.
///
/// Herramienta nativa #4 de la rúbrica (`UserNotifications`).
/// Se usan para avisar cuando:
///  - El QR está por expirar.
///  - El pago pasó a COMPLETADO o RECHAZADO mientras la app estaba en segundo plano.
enum NotificacionService {

    static let identificadorQr = "pago.qr.expira"
    static let identificadorEstado = "pago.estado"

    /// Pide permiso una sola vez. Si el usuario lo niega, la app sigue funcionando.
    static func solicitarPermiso() async {
        let centro = UNUserNotificationCenter.current()
        _ = try? await centro.requestAuthorization(options: [.alert, .sound, .badge])
    }

    /// Programa un aviso 60 s antes de que venza el QR.
    static func programarAvisoExpiracionQr(referencia: String, expiraEn: Date) {
        let centro = UNUserNotificationCenter.current()
        centro.removePendingNotificationRequests(withIdentifiers: [identificadorQr])

        let aviso = expiraEn.addingTimeInterval(-60)
        guard aviso > Date() else { return }

        let contenido = UNMutableNotificationContent()
        contenido.title = "Tu QR está por expirar"
        contenido.body = "La referencia \(referencia) vence pronto. Si ya transferiste, declara el pago."
        contenido.sound = .default

        let componentes = Calendar.current.dateComponents(
            [.year, .month, .day, .hour, .minute, .second], from: aviso)
        let disparador = UNCalendarNotificationTrigger(dateMatching: componentes, repeats: false)

        centro.add(UNNotificationRequest(
            identifier: identificadorQr, content: contenido, trigger: disparador))
    }

    /// Aviso inmediato de cambio de estado del pago.
    static func notificarEstadoPago(pedidoId: Int, estado: String, motivo: String?) async {
        let centro = UNUserNotificationCenter.current()

        let contenido = UNMutableNotificationContent()
        contenido.sound = .default

        switch estado {
        case "COMPLETADO":
            contenido.title = "Pago confirmado"
            contenido.body = "Tu pedido #\(pedidoId) ya está pagado."
        case "RECHAZADO":
            contenido.title = "Pago rechazado"
            contenido.body = "Pedido #\(pedidoId): \(traducirMotivo(motivo)). Revisa el monto e inténtalo de nuevo."
        case "EXPIRADO":
            contenido.title = "QR expirado"
            contenido.body = "Genera un nuevo QR para el pedido #\(pedidoId)."
        default:
            return
        }

        centro.add(UNNotificationRequest(
            identifier: "\(identificadorEstado).\(pedidoId)",
            content: contenido,
            trigger: nil))
    }

    static func cancelarAvisos() {
        UNUserNotificationCenter.current().removeAllPendingNotificationRequests()
    }

    private static func traducirMotivo(_ motivo: String?) -> String {
        switch motivo {
        case "MONTO_NO_COINCIDE": return "el monto no coincide"
        case "QR_EXPIRADO": return "el QR expiró"
        case "CODIGO_DUPLICADO": return "el código de operación ya fue usado"
        case "ORDEN_INVALIDA": return "el pedido no admite pagos"
        case "NO_VERIFICABLE": return "no se pudo verificar el abono"
        default: return "revisa el estado del pago"
        }
    }
}
