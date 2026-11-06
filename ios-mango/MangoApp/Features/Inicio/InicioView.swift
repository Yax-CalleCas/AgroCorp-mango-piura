import SwiftUI

/// Pantalla de bienvenida con accesos rápidos y estado del pedido activo.
struct InicioView: View {

    let usuario: Usuario

    @Environment(CatalogoStore.self) private var catalogo
    @Environment(PedidoStore.self) private var pedidos
    @State private var apagon = false

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                saludo
                bannerConexion

                if let pendiente = pedidos.pendientes.first {
                    pedidoActivo(pendiente)
                }

                accesosRapidos
                etapaCampana
                alertaStock
            }
            .padding(16)
        }
        .background(Tema.fondo.ignoresSafeArea())
        .navigationTitle("Inicio")
        .navigationBarTitleDisplayMode(.inline)
        .refreshable {
            await catalogo.cargarTodo()
            await pedidos.cargar()
        }
        .task {
            if catalogo.productos.isEmpty {
                await catalogo.cargarTodo()
            }
            if pedidos.pedidos.isEmpty {
                await pedidos.cargar()
            }
        }
    }

    // MARK: - Subvistas

    private var saludo: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text("Hola, \(usuario.nombre.split(separator: " ").first.map(String.init) ?? "productor")")
                .font(.system(size: 26, weight: .bold, design: .rounded))

            Text("Campaña de mango · Piura")
                .font(.system(size: 13))
                .foregroundStyle(Tema.textoSecundario)
        }
    }

    @ViewBuilder
    private var bannerConexion: some View {
        if catalogo.desactualizado {
            Aviso(tipo: .alerta, titulo: "Sin conexión",
                  mensaje: "Estás viendo el catálogo guardado en el dispositivo. Los precios y el stock pueden haber cambiado.")
        }
    }

    private func pedidoActivo(_ pedido: Pedido) -> some View {
        NavigationLink {
            DetallePedidoView(pedidoId: pedido.id)
        } label: {
            Tarjeta {
                VStack(alignment: .leading, spacing: 10) {
                    HStack {
                        Text("Pedido #\(pedido.id) pendiente")
                            .font(.system(size: 14, weight: .semibold))
                        Spacer()
                        let estado = Etiquetas.estadoPago(pedido.pago?.estadoPago)
                        EtiquetaEstado(texto: estado.texto, color: estado.color)
                    }

                    Text(Tema.soles(pedido.total))
                        .font(.system(size: 24, weight: .bold, design: .rounded))

                    Text("Toca para continuar con el pago")
                        .font(.system(size: 12))
                        .foregroundStyle(Tema.textoSecundario)
                }
            }
        }
        .buttonStyle(.plain)
    }

    private var accesosRapidos: some View {
        HStack(spacing: 12) {
            NavigationLink {
                CatalogoView()
            } label: {
                acceso(icono: "leaf.fill", titulo: "Catálogo",
                       detalle: "\(catalogo.productos.count) insumos")
            }

            NavigationLink {
                MisVariedadesView()
            } label: {
                acceso(icono: "tree.fill", titulo: "Variedades",
                       detalle: "\(catalogo.variedades.count) fichas")
            }
        }
        .buttonStyle(.plain)
    }

    private func acceso(icono: String, titulo: String, detalle: String) -> some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: 8) {
                Image(systemName: icono)
                    .font(.system(size: 20))
                    .foregroundStyle(Tema.verde)

                Text(titulo)
                    .font(.system(size: 14, weight: .semibold))

                Text(detalle)
                    .font(.system(size: 11))
                    .foregroundStyle(Tema.textoSecundario)
            }
        }
    }

    private var etapaCampana: some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: 10) {
                Text("Ciclo del cultivo")
                    .font(.system(size: 14, weight: .semibold))

                Text("Cada variedad tiene su calendario fenológico. Consulta la etapa actual para ajustar riego y nutrición.")
                    .font(.system(size: 12))
                    .foregroundStyle(Tema.textoSecundario)
                    .fixedSize(horizontal: false, vertical: true)

                NavigationLink {
                    MisVariedadesView()
                } label: {
                    HStack(spacing: 4) {
                        Text("Ver etapas fenológicas")
                        Image(systemName: "chevron.right").font(.system(size: 11))
                    }
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(Tema.verde)
                }
            }
        }
    }

    @ViewBuilder
    private var alertaStock: some View {
        let bajos = catalogo.productos.filter { $0.stock > 0 && $0.presentacionesDisponibles <= 3 }

        if !bajos.isEmpty {
            Tarjeta {
                VStack(alignment: .leading, spacing: 8) {
                    HStack(spacing: 6) {
                        Image(systemName: "exclamationmark.triangle.fill")
                            .foregroundStyle(Tema.alerta)
                            .font(.system(size: 13))
                        Text("Stock bajo")
                            .font(.system(size: 13, weight: .semibold))
                    }

                    ForEach(bajos.prefix(3)) { producto in
                        HStack {
                            Text(producto.nombre)
                                .font(.system(size: 12))
                                .lineLimit(1)
                            Spacer()
                            Text("\(producto.presentacionesDisponibles) disp.")
                                .font(.system(size: 11, weight: .semibold))
                                .foregroundStyle(Tema.alerta)
                        }
                    }
                }
            }
        }
    }
}

/// Fichas de variedades de mango con sus etapas.
struct MisVariedadesView: View {

    @Environment(CatalogoStore.self) private var catalogo

    var body: some View {
        ScrollView {
            VStack(spacing: 14) {
                if catalogo.variedades.isEmpty {
                    EstadoVacio(
                        icono: "tree",
                        titulo: "Sin variedades",
                        mensaje: "No se pudieron cargar las variedades. Desliza para reintentar.")
                } else {
                    ForEach(catalogo.variedades) { variedad in
                        NavigationLink {
                            DetalleVariedadView(variedad: variedad)
                        } label: {
                            Tarjeta {
                                VStack(alignment: .leading, spacing: 10) {
                                    HStack {
                                        Text(variedad.nombre)
                                            .font(.system(size: 17, weight: .semibold))
                                        Spacer()
                                        EtiquetaEstado(
                                            texto: "\(variedad.totalEtapas) etapas",
                                            color: Tema.verde,
                                            icono: "calendar")
                                    }

                                    if let temporada = variedad.temporada {
                                        Label(temporada, systemImage: "calendar.badge.clock")
                                            .font(.system(size: 12))
                                            .foregroundStyle(Tema.textoSecundario)
                                    }

                                    if let origen = variedad.origen {
                                        Label(origen, systemImage: "mappin.and.ellipse")
                                            .font(.system(size: 12))
                                            .foregroundStyle(Tema.textoSecundario)
                                    }

                                    if let descripcion = variedad.descripcion {
                                        Text(descripcion)
                                            .font(.system(size: 12))
                                            .foregroundStyle(Tema.textoSecundario)
                                            .lineLimit(3)
                                    }
                                }
                            }
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
            .padding(16)
        }
        .background(Tema.fondo.ignoresSafeArea())
        .navigationTitle("Variedades")
        .navigationBarTitleDisplayMode(.inline)
        .task {
            if catalogo.variedades.isEmpty {
                await catalogo.cargarTodo()
            }
        }
    }
}

struct DetalleVariedadView: View {

    let variedad: VariedadMango

    @Environment(CatalogoStore.self) private var catalogo

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Tarjeta {
                    VStack(alignment: .leading, spacing: 8) {
                        Text(variedad.nombre)
                            .font(.system(size: 24, weight: .bold, design: .rounded))

                        if let descripcion = variedad.descripcion {
                            Text(descripcion)
                                .font(.system(size: 13))
                                .foregroundStyle(Tema.textoSecundario)
                        }
                    }
                }

                if !catalogo.etapas.isEmpty {
                    Text("Etapas fenológicas")
                        .font(.system(size: 16, weight: .semibold))

                    ForEach(catalogo.etapas) { etapa in
                        Tarjeta {
                            VStack(alignment: .leading, spacing: 8) {
                                HStack {
                                    Text(etapa.nombreEtapa)
                                        .font(.system(size: 14, weight: .semibold))
                                    Spacer()
                                    EtiquetaEstado(
                                        texto: Etiquetas.fase(etapa.faseFisiologica),
                                        color: etapa.faseFisiologica == "ESTRES_NECESARIO"
                                            ? Tema.alerta : Tema.verde)
                                }

                                if let dias = etapa.diasDuracion {
                                    Label("\(dias) días", systemImage: "clock")
                                        .font(.system(size: 11))
                                        .foregroundStyle(Tema.textoSecundario)
                                }

                                if let descripcion = etapa.descripcion {
                                    Text(descripcion)
                                        .font(.system(size: 12))
                                        .foregroundStyle(Tema.textoSecundario)
                                }

                                if let riego = etapa.recomendacionesRiego {
                                    Aviso(tipo: .info, titulo: "Manejo de riego", mensaje: riego)
                                }
                            }
                        }
                    }
                }
            }
            .padding(16)
        }
        .background(Tema.fondo.ignoresSafeArea())
        .navigationTitle(variedad.nombre)
        .navigationBarTitleDisplayMode(.inline)
        .task {
            await catalogo.cargarEtapas(variedadId: variedad.id)
        }
    }
}
