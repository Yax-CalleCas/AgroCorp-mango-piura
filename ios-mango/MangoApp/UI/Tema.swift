import SwiftUI

/// Paleta y componentes visuales de AgroCorp Mango.
///
/// Replica el lenguaje del frontend web (verde profundo + acentos cálidos)
/// para que el producto se sienta consistente entre plataformas.
enum Tema {

    // MARK: - Colores

    static let verde = Color(red: 0.02, green: 0.36, blue: 0.27)
    static let verdeOscuro = Color(red: 0.01, green: 0.20, blue: 0.16)
    static let verdeClaro = Color(red: 0.86, green: 0.95, blue: 0.91)

    static let dorado = Color(red: 0.85, green: 0.65, blue: 0.13)

    static let fondo = Color(red: 0.97, green: 0.97, blue: 0.96)
    static let superficie = Color.white

    static let texto = Color(red: 0.09, green: 0.11, blue: 0.10)
    static let textoSecundario = Color(red: 0.42, green: 0.45, blue: 0.43)

    static let exito = Color(red: 0.02, green: 0.47, blue: 0.34)
    static let alerta = Color(red: 0.78, green: 0.45, blue: 0.03)
    static let peligro = Color(red: 0.72, green: 0.14, blue: 0.14)
    static let info = Color(red: 0.11, green: 0.36, blue: 0.60)

    // MARK: - Métricas

    static let radio: CGFloat = 16
    static let radioPequeno: CGFloat = 10
    static let espaciado: CGFloat = 16

    // MARK: - Formato de moneda

    static func soles(_ valor: Decimal) -> String {
        let formatter = NumberFormatter()
        formatter.numberStyle = .currency
        formatter.currencyCode = "PEN"
        formatter.currencySymbol = "S/"
        formatter.locale = Locale(identifier: "es_PE")
        formatter.minimumFractionDigits = 2
        formatter.maximumFractionDigits = 2
        return formatter.string(from: NSDecimalNumber(decimal: valor)) ?? "S/ 0.00"
    }

    static func cantidad(_ valor: Decimal) -> String {
        let formatter = NumberFormatter()
        formatter.numberStyle = .decimal
        formatter.locale = Locale(identifier: "es_PE")
        formatter.minimumFractionDigits = 0
        formatter.maximumFractionDigits = 3
        return formatter.string(from: NSDecimalNumber(decimal: valor)) ?? "\(valor)"
    }
}

// MARK: - Componentes reutilizables

/// Tarjeta con borde suave, usada en toda la app.
struct Tarjeta<Contenido: View>: View {
    var padding: CGFloat = Tema.espaciado
    @ViewBuilder var contenido: Contenido

    var body: some View {
        contenido
            .padding(padding)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Tema.superficie)
            .clipShape(RoundedRectangle(cornerRadius: Tema.radio, style: .continuous))
            .overlay(
                RoundedRectangle(cornerRadius: Tema.radio, style: .continuous)
                    .stroke(Color.black.opacity(0.06), lineWidth: 1))
    }
}

/// Etiqueta de estado con color semántico.
struct EtiquetaEstado: View {
    let texto: String
    let color: Color
    var icono: String?

    var body: some View {
        HStack(spacing: 4) {
            if let icono {
                Image(systemName: icono).font(.system(size: 10, weight: .bold))
            }
            Text(texto)
                .font(.system(size: 11, weight: .semibold))
        }
        .padding(.horizontal, 9)
        .padding(.vertical, 5)
        .background(color.opacity(0.12))
        .foregroundStyle(color)
        .clipShape(Capsule())
    }
}

/// Mensaje informativo con icono.
struct Aviso: View {
    enum Tipo {
        case info, exito, alerta, peligro

        var color: Color {
            switch self {
            case .info: return Tema.info
            case .exito: return Tema.exito
            case .alerta: return Tema.alerta
            case .peligro: return Tema.peligro
            }
        }

        var icono: String {
            switch self {
            case .info: return "info.circle.fill"
            case .exito: return "checkmark.seal.fill"
            case .alerta: return "exclamationmark.triangle.fill"
            case .peligro: return "xmark.octagon.fill"
            }
        }
    }

    let tipo: Tipo
    let titulo: String?
    let mensaje: String

    var body: some View {
        HStack(alignment: .top, spacing: 10) {
            Image(systemName: tipo.icono)
                .foregroundStyle(tipo.color)
                .font(.system(size: 16))

            VStack(alignment: .leading, spacing: 3) {
                if let titulo {
                    Text(titulo).font(.system(size: 13, weight: .semibold))
                }
                Text(mensaje)
                    .font(.system(size: 12))
                    .foregroundStyle(Tema.textoSecundario)
                    .fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: 0)
        }
        .padding(12)
        .background(tipo.color.opacity(0.08))
        .overlay(
            RoundedRectangle(cornerRadius: Tema.radioPequeno)
                .stroke(tipo.color.opacity(0.25), lineWidth: 1))
        .clipShape(RoundedRectangle(cornerRadius: Tema.radioPequeno))
    }
}

/// Botón principal de la app.
struct BotonPrincipal: View {
    let titulo: String
    var icono: String?
    var cargando = false
    var deshabilitado = false
    let accion: () -> Void

    var body: some View {
        Button(action: accion) {
            HStack(spacing: 8) {
                if cargando {
                    ProgressView().tint(.white)
                } else if let icono {
                    Image(systemName: icono)
                }
                Text(cargando ? "Procesando..." : titulo)
                    .font(.system(size: 15, weight: .semibold))
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 14)
            .background(deshabilitado || cargando ? Tema.verde.opacity(0.45) : Tema.verde)
            .foregroundStyle(.white)
            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
        }
        .disabled(deshabilitado || cargando)
    }
}

/// Estado vacío consistente.
struct EstadoVacio: View {
    let icono: String
    let titulo: String
    let mensaje: String
    var accion: (titulo: String, handler: () -> Void)?

    var body: some View {
        VStack(spacing: 12) {
            Image(systemName: icono)
                .font(.system(size: 34))
                .foregroundStyle(Tema.verde.opacity(0.5))

            Text(titulo)
                .font(.system(size: 16, weight: .semibold))

            Text(mensaje)
                .font(.system(size: 13))
                .foregroundStyle(Tema.textoSecundario)
                .multilineTextAlignment(.center)

            if let accion {
                Button(accion.titulo, action: accion.handler)
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundStyle(Tema.verde)
                    .padding(.top, 4)
            }
        }
        .padding(28)
        .frame(maxWidth: .infinity)
        .background(Tema.superficie)
        .clipShape(RoundedRectangle(cornerRadius: Tema.radio))
    }
}

// MARK: - Etiquetas de negocio

enum Etiquetas {

    static func estadoPedido(_ estado: String) -> (texto: String, color: Color) {
        switch estado {
        case "PENDIENTE": return ("Pendiente", Tema.alerta)
        case "PAGADO": return ("Pagado", Tema.exito)
        case "EN_PROCESO": return ("En proceso", Tema.verde)
        case "ENVIADO": return ("Enviado", Tema.verde)
        case "ENTREGADO": return ("Entregado", Tema.textoSecundario)
        case "CANCELADO": return ("Cancelado", Tema.peligro)
        default: return (estado, Tema.textoSecundario)
        }
    }

    static func estadoPago(_ estado: String?) -> (texto: String, color: Color) {
        guard let estado else { return ("Sin pago", Tema.textoSecundario) }
        switch estado {
        case "PENDIENTE": return ("Pendiente de pago", Tema.alerta)
        case "EN_VERIFICACION": return ("En verificación", Tema.info)
        case "COMPLETADO": return ("Pago confirmado", Tema.exito)
        case "RECHAZADO": return ("Pago rechazado", Tema.peligro)
        case "EXPIRADO": return ("Pago expirado", Tema.textoSecundario)
        case "REEMBOLSADO": return ("Reembolsado", Tema.textoSecundario)
        default: return (estado, Tema.textoSecundario)
        }
    }

    static func modalidad(_ modalidad: String?) -> String {
        switch modalidad {
        case "TRANSFERENCIA_QR": return "Transferencia QR"
        case "PAGO_EN_TIENDA": return "Pago en tienda"
        default: return "Sin definir"
        }
    }

    static func motivoRechazo(_ motivo: String?) -> String {
        switch motivo {
        case "MONTO_NO_COINCIDE": return "El monto no coincide"
        case "QR_EXPIRADO": return "El QR expiró"
        case "CODIGO_DUPLICADO": return "Código de operación duplicado"
        case "ORDEN_INVALIDA": return "El pedido no admite pagos"
        case "NO_VERIFICABLE": return "No se pudo verificar"
        case "PROVEEDOR_ERROR": return "Error del proveedor"
        case "MONEDA_INVALIDA": return "Moneda no admitida"
        case "REFERENCIA_INVALIDA": return "Referencia inválida"
        default: return motivo ?? "Motivo no especificado"
        }
    }

    static func fase(_ fase: String?) -> String {
        switch fase {
        case "ESTRES_NECESARIO": return "Estrés necesario"
        case "ENERGIA_BALANCE": return "Energía / balance"
        default: return "Sin definir"
        }
    }
}
