import SwiftUI

/// Catálogo de insumos con búsqueda y filtros.
///
/// El stock se muestra en unidad base y también en presentaciones disponibles,
/// para que el productor entienda cuántos sacos/bidones puede comprar.
struct CatalogoView: View {

    @Environment(CatalogoStore.self) private var catalogo
    @Environment(CarritoStore.self) private var carrito

    @State private var busqueda = ""
    @State private var categoriaSeleccionada: String?
    @State private var soloConStock = true
    @State private var productoParaAgregar: ProductoQuimico?

    private var filtrados: [ProductoQuimico] {
        catalogo.filtrar(texto: busqueda,
                         categoria: categoriaSeleccionada,
                         soloConStock: soloConStock)
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 14) {
                buscador
                filtros

                if catalogo.cargando && catalogo.productos.isEmpty {
                    ProgressView("Cargando catálogo...")
                        .padding(.top, 40)
                } else if filtrados.isEmpty {
                    EstadoVacio(
                        icono: "leaf",
                        titulo: "Sin resultados",
                        mensaje: "Ajusta la búsqueda o los filtros para ver otros insumos.")
                } else {
                    ForEach(filtrados) { producto in
                        filaProducto(producto)
                    }
                }
            }
            .padding(16)
        }
        .background(Tema.fondo.ignoresSafeArea())
        .navigationTitle("Catálogo")
        .navigationBarTitleDisplayMode(.inline)
        .searchable(text: $busqueda, prompt: "Buscar por nombre o composición")
        .refreshable { await catalogo.cargarTodo() }
        .task {
            if catalogo.productos.isEmpty {
                await catalogo.cargarTodo()
            }
        }
        .sheet(item: $productoParaAgregar) { producto in
            AgregarAlPedidoSheet(producto: producto)
                .presentationDetents([.medium])
        }
    }

    // MARK: - Subvistas

    private var buscador: some View {
        HStack {
            Image(systemName: "magnifyingglass")
                .foregroundStyle(Tema.textoSecundario)
            TextField("Buscar insumo", text: $busqueda)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
            if !busqueda.isEmpty {
                Button { busqueda = "" } label: {
                    Image(systemName: "xmark.circle.fill")
                        .foregroundStyle(Tema.textoSecundario)
                }
            }
        }
        .padding(11)
        .background(Tema.superficie)
        .clipShape(RoundedRectangle(cornerRadius: 10))
    }

    private var filtros: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                botonFiltro("Todos", activo: categoriaSeleccionada == nil) {
                    categoriaSeleccionada = nil
                }

                ForEach(catalogo.categorias, id: \.self) { categoria in
                    botonFiltro(etiquetaCategoria(categoria),
                                activo: categoriaSeleccionada == categoria) {
                        categoriaSeleccionada = categoria
                    }
                }

                Divider().frame(height: 20)

                botonFiltro(soloConStock ? "Con stock" : "Ver todo",
                            activo: soloConStock) {
                    soloConStock.toggle()
                }
            }
            .padding(.vertical, 2)
        }
    }

    private func botonFiltro(_ titulo: String, activo: Bool,
                             accion: @escaping () -> Void) -> some View {
        Button(action: accion) {
            Text(titulo)
                .font(.system(size: 12, weight: .semibold))
                .padding(.horizontal, 12)
                .padding(.vertical, 7)
                .background(activo ? Tema.verde : Tema.superficie)
                .foregroundStyle(activo ? .white : Tema.texto)
                .clipShape(Capsule())
                .overlay(
                    Capsule().stroke(Color.black.opacity(activo ? 0 : 0.08), lineWidth: 1))
        }
    }

    private func filaProducto(_ producto: ProductoQuimico) -> some View {
        Tarjeta {
            VStack(alignment: .leading, spacing: 10) {
                NavigationLink {
                    DetalleProductoView(producto: producto)
                } label: {
                    VStack(alignment: .leading, spacing: 8) {
                        HStack(alignment: .top) {
                            VStack(alignment: .leading, spacing: 3) {
                                Text(producto.nombre)
                                    .font(.system(size: 15, weight: .semibold))
                                    .foregroundStyle(Tema.texto)

                                if let composicion = producto.composicion {
                                    Text(composicion)
                                        .font(.system(size: 11))
                                        .foregroundStyle(Tema.textoSecundario)
                                }
                            }

                            Spacer()

                            Text(Tema.soles(producto.precio))
                                .font(.system(size: 16, weight: .bold, design: .rounded))
                        }

                        HStack(spacing: 8) {
                            if let categoria = producto.categoria {
                                EtiquetaEstado(texto: etiquetaCategoria(categoria),
                                               color: Tema.verdeClaro.opacity(0.9))
                            }

                            Spacer()

                            if producto.sinStock {
                                EtiquetaEstado(texto: "Agotado", color: Tema.peligro)
                            } else {
                                Text("\(producto.presentacionesDisponibles) presentación(es)")
                                    .font(.system(size: 11, weight: .medium))
                                    .foregroundStyle(Tema.textoSecundario)
                            }
                        }
                    }
                }
                .buttonStyle(.plain)

                if !producto.sinStock {
                    HStack(spacing: 8) {
                        Button {
                            carrito.agregar(producto)
                        } label: {
                            Label("Agregar 1", systemImage: "plus")
                                .font(.system(size: 12, weight: .semibold))
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 9)
                                .background(Tema.verdeClaro)
                                .foregroundStyle(Tema.verdeOscuro)
                                .clipShape(RoundedRectangle(cornerRadius: 8))
                        }

                        Button {
                            productoParaAgregar = producto
                        } label: {
                            Label("Elegir cantidad", systemImage: "slider.horizontal.3")
                                .font(.system(size: 12, weight: .semibold))
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 9)
                                .background(Tema.verde)
                                .foregroundStyle(.white)
                                .clipShape(RoundedRectangle(cornerRadius: 8))
                        }
                    }
                }
            }
        }
    }

    private func etiquetaCategoria(_ categoria: String) -> String {
        switch categoria {
        case "NITROGENADO": return "Nitrogenado"
        case "POTASICO": return "Potásico"
        case "FOSFORADO": return "Fosforado"
        case "FOLIAR": return "Foliar"
        case "MICRONUTRIENTE": return "Micronutriente"
        case "FUNGICIDA": return "Fungicida"
        case "INSECTICIDA": return "Insecticida"
        case "HERBICIDA": return "Herbicida"
        default: return "Otro"
        }
    }
}

/// Ficha técnica del insumo.
struct DetalleProductoView: View {

    let producto: ProductoQuimico

    @Environment(CarritoStore.self) private var carrito
    @State private var cantidad = 1

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Tarjeta {
                    VStack(alignment: .leading, spacing: 10) {
                        Text(producto.nombre)
                            .font(.system(size: 22, weight: .bold, design: .rounded))

                        HStack {
                            Text(Tema.soles(producto.precio))
                                .font(.system(size: 26, weight: .bold, design: .rounded))
                                .foregroundStyle(Tema.verde)

                            Text("por presentación")
                                .font(.system(size: 12))
                                .foregroundStyle(Tema.textoSecundario)
                        }

                        if let presentacion = producto.presentacion {
                            Label(presentacion, systemImage: "shippingbox")
                                .font(.system(size: 12))
                                .foregroundStyle(Tema.textoSecundario)
                        }

                        if let unidad = producto.unidadMedida {
                            Label("Stock: \(Tema.cantidad(producto.stock)) \(unidad)",
                                  systemImage: "cube.box")
                                .font(.system(size: 12))
                                .foregroundStyle(Tema.textoSecundario)
                        }
                    }
                }

                if let dosis = producto.dosisRecomendada {
                    Tarjeta {
                        VStack(alignment: .leading, spacing: 6) {
                            Label("Dosis recomendada", systemImage: "drop.fill")
                                .font(.system(size: 13, weight: .semibold))
                            Text(dosis)
                                .font(.system(size: 13))
                                .foregroundStyle(Tema.textoSecundario)
                        }
                    }
                }

                if !producto.plagasNombres.isEmpty {
                    Tarjeta {
                        VStack(alignment: .leading, spacing: 8) {
                            Label("Controla", systemImage: "ladybug.fill")
                                .font(.system(size: 13, weight: .semibold))

                            ForEach(producto.plagasNombres, id: \.self) { plaga in
                                HStack(spacing: 6) {
                                    Image(systemName: "circle.fill")
                                        .font(.system(size: 4))
                                        .foregroundStyle(Tema.verde)
                                    Text(plaga).font(.system(size: 12))
                                }
                            }
                        }
                    }
                }

                if let descripcion = producto.descripcion {
                    Tarjeta {
                        VStack(alignment: .leading, spacing: 6) {
                            Label("Descripción", systemImage: "text.alignleft")
                                .font(.system(size: 13, weight: .semibold))
                            Text(descripcion)
                                .font(.system(size: 12))
                                .foregroundStyle(Tema.textoSecundario)
                        }
                    }
                }

                if let factor = producto.unidadesPorPresentacion, factor > 1 {
                    Aviso(tipo: .info, titulo: "Cálculo de stock",
                          mensaje: "Cada presentación contiene \(Tema.cantidad(factor)) \(producto.unidadMedida ?? "unidades"). El pedido descuenta ese equivalente por cada presentación.")
                }

                if producto.sinStock {
                    Aviso(tipo: .peligro, titulo: "Sin stock",
                          mensaje: "Este insumo no está disponible en este momento.")
                } else {
                    Tarjeta {
                        VStack(spacing: 12) {
                            Stepper(value: $cantidad,
                                    in: 1...max(1, producto.presentacionesDisponibles)) {
                                HStack {
                                    Text("Presentaciones")
                                        .font(.system(size: 13, weight: .semibold))
                                    Spacer()
                                    Text("\(cantidad)")
                                        .font(.system(size: 15, weight: .bold))
                                }
                            }

                            HStack {
                                Text("Subtotal estimado")
                                    .font(.system(size: 12))
                                    .foregroundStyle(Tema.textoSecundario)
                                Spacer()
                                Text(Tema.soles(producto.precio * Decimal(cantidad)))
                                    .font(.system(size: 16, weight: .bold))
                            }

                            BotonPrincipal(titulo: "Agregar al pedido", icono: "cart.badge.plus") {
                                carrito.agregar(producto, cantidad: cantidad)
                            }
                        }
                    }
                }
            }
            .padding(16)
        }
        .background(Tema.fondo.ignoresSafeArea())
        .navigationTitle("Ficha técnica")
        .navigationBarTitleDisplayMode(.inline)
    }
}

/// Hoja rápida para agregar desde el catálogo.
struct AgregarAlPedidoSheet: View {

    let producto: ProductoQuimico

    @Environment(CarritoStore.self) private var carrito
    @Environment(\.dismiss) private var dismiss

    @State private var cantidad = 1

    var body: some View {
        VStack(spacing: 18) {
            Capsule()
                .fill(Color.black.opacity(0.15))
                .frame(width: 36, height: 4)
                .padding(.top, 8)

            Text(producto.nombre)
                .font(.system(size: 18, weight: .semibold))
                .multilineTextAlignment(.center)

            if let presentacion = producto.presentacion {
                Text(presentacion)
                    .font(.system(size: 13))
                    .foregroundStyle(Tema.textoSecundario)
            }

            Stepper(value: $cantidad,
                    in: 1...max(1, producto.presentacionesDisponibles)) {
                HStack {
                    Text("Cantidad")
                    Spacer()
                    Text("\(cantidad)").bold()
                }
                .font(.system(size: 14))
            }
            .padding(.horizontal)

            HStack {
                Text("Total estimado")
                    .foregroundStyle(Tema.textoSecundario)
                Spacer()
                Text(Tema.soles(producto.precio * Decimal(cantidad)))
                    .font(.system(size: 18, weight: .bold))
            }
            .font(.system(size: 13))
            .padding(.horizontal)

            Spacer()

            BotonPrincipal(titulo: "Agregar al pedido", icono: "plus.circle.fill") {
                carrito.agregar(producto, cantidad: cantidad)
                dismiss()
            }
            .padding(.horizontal)
            .padding(.bottom, 16)
        }
        .background(Tema.fondo)
    }
}
