import SwiftUI

/// Punto de entrada de la aplicación.
@main
struct MangoApp: App {

    @State private var sesion = SesionStore()
    @State private var carrito = CarritoStore()
    @State private var catalogo = CatalogoStore()
    @State private var pedidos = PedidoStore()

    init() {
        // Notificaciones locales (herramienta nativa #4).
        Task { await NotificacionService.solicitarPermiso() }
    }

    var body: some Scene {
        WindowGroup {
            RaizView()
                .environment(sesion)
                .environment(carrito)
                .environment(catalogo)
                .environment(pedidos)
                .task { await sesion.restaurarSesion() }
                .tint(Tema.verde)
                .preferredColorScheme(.light)
        }
    }
}

/// Decide qué mostrar según el estado de sesión.
///
/// Mientras se restaura el token se muestra un splash para evitar el parpadeo
/// del login en cada arranque.
struct RaizView: View {

    @Environment(SesionStore.self) private var sesion

    var body: some View {
        Group {
            switch sesion.estado {
            case .desconocido:
                SplashView()

            case .sinSesion, .bloqueado:
                LoginView()

            case .autenticado(let usuario):
                if usuario.puedeConciliar {
                    // El admin y el cajero tienen su propia consola.
                    AdminTabView(usuario: usuario)
                } else {
                    TabViewPrincipal(usuario: usuario)
                }
            }
        }
        .animation(.easeInOut(duration: 0.2), value: sesion.autenticado)
    }
}

struct SplashView: View {
    var body: some View {
        ZStack {
            LinearGradient(
                colors: [Tema.verdeOscuro, Tema.verde],
                startPoint: .topLeading, endPoint: .bottomTrailing)
                .ignoresSafeArea()

            VStack(spacing: 16) {
                Image(systemName: "leaf.circle.fill")
                    .font(.system(size: 64))
                    .foregroundStyle(.white)

                Text("AgroCorp Mango")
                    .font(.system(size: 22, weight: .bold, design: .rounded))
                    .foregroundStyle(.white)

                ProgressView()
                    .tint(.white)
                    .padding(.top, 8)
            }
        }
    }
}
