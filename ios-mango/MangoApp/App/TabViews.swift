import SwiftUI

/// Navegación principal del cliente.
struct TabViewPrincipal: View {

    let usuario: Usuario

    @State private var seleccion: Int = 0
    @Environment(CarritoStore.self) private var carrito

    var body: some View {
        TabView(selection: $seleccion) {
            NavigationStack { InicioView(usuario: usuario) }
                .tabItem { Label("Inicio", systemImage: "house.fill") }
                .tag(0)

            NavigationStack { CatalogoView() }
                .tabItem { Label("Catálogo", systemImage: "leaf.fill") }
                .tag(1)

            NavigationStack { CarritoCheckoutView() }
                .tabItem { Label("Pedido", systemImage: "cart.fill") }
                .badge(carrito.cantidadTotal)
                .tag(2)

            NavigationStack { PedidosView() }
                .tabItem { Label("Mis pedidos", systemImage: "shippingbox.fill") }
                .tag(3)

            NavigationStack { PerfilView(usuario: usuario) }
                .tabItem { Label("Perfil", systemImage: "person.crop.circle.fill") }
                .tag(4)
        }
    }
}

/// Consola de administración / caja.
struct AdminTabView: View {

    let usuario: Usuario

    var body: some View {
        TabView {
            NavigationStack { AdminDashboardView(usuario: usuario) }
                .tabItem { Label("Panel", systemImage: "chart.bar.fill") }

            NavigationStack { ConciliacionPagosView() }
                .tabItem { Label("Conciliación", systemImage: "checkmark.seal.fill") }

            NavigationStack { AdminPedidosView() }
                .tabItem { Label("Pedidos", systemImage: "shippingbox.fill") }

            NavigationStack { PerfilView(usuario: usuario) }
                .tabItem { Label("Perfil", systemImage: "person.crop.circle.fill") }
        }
    }
}
