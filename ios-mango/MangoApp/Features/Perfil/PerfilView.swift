import SwiftUI

/// Cuenta del usuario: datos, biometría y cierre de sesión.
struct PerfilView: View {

    let usuario: Usuario

    @Environment(SesionStore.self) private var sesion
    @Environment(CatalogoStore.self) private var catalogo
    @State private var confirmarSalida = false
    @State private var biometriaActiva = true
    @State private var mensajeBiometria: String?

    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                cabecera

                Tarjeta {
                    VStack(alignment: .leading, spacing: 12) {
                        Text("Seguridad")
                            .font(.system(size: 13, weight: .semibold))

                        Toggle(isOn: $biometriaActiva) {
                            HStack(spacing: 10) {
                                Image(systemName: "faceid")
                                    .foregroundStyle(Tema.verde)
                                VStack(alignment: .leading, spacing: 2) {
                                    Text(BiometriaService.biometriaDescripcion)
                                        .font(.system(size: 13, weight: .medium))
                                    Text("Protege el acceso y la confirmación de pagos")
                                        .font(.system(size: 10))
                                        .foregroundStyle(Tema.textoSecundario)
                                }
                            }
                        }
                        .tint(Tema.verde)
                        .onChange(of: biometriaActiva) { _, activo in
                            if activo {
                                Task {
                                    let resultado = await BiometriaService.autenticar(
                                        motivo: "Activa \(BiometriaService.biometriaDescripcion)")
                                    if case .exito = resultado {
                                        mensajeBiometria = "Biometría activada."
                                    } else {
                                        biometriaActiva = false
                                        mensajeBiometria = "No se pudo verificar. La biometría sigue desactivada."
                                    }
                                }
                            }
                        }

                        if let mensajeBiometria {
                            Text(mensajeBiometria)
                                .font(.system(size: 11))
                                .foregroundStyle(Tema.textoSecundario)
                        }

                        if !BiometriaService.disponible {
                            Aviso(tipo: .info, titulo: nil,
                                  mensaje: "Este dispositivo no tiene \(BiometriaService.biometriaDescripcion) configurado. Puedes seguir usando tu contraseña.")
                        }
                    }
                }

                Tarjeta {
                    VStack(alignment: .leading, spacing: 10) {
                        Text("Datos de la cuenta")
                            .font(.system(size: 13, weight: .semibold))

                        fila("Nombre", usuario.nombre)
                        fila("Correo", usuario.email)
                        fila("Rol", usuario.rol.nombre)
                        if let telefono = usuario.telefono {
                            fila("Teléfono", telefono)
                        }
                    }
                }

                Tarjeta {
                    VStack(alignment: .leading, spacing: 10) {
                        Text("Sincronización")
                            .font(.system(size: 13, weight: .semibold))

                        Text("El catálogo guardado en el dispositivo permite consultar fichas técnicas sin conexión. Los pedidos y pagos requieren red para confirmarse.")
                            .font(.system(size: 11))
                            .foregroundStyle(Tema.textoSecundario)
                            .fixedSize(horizontal: false, vertical: true)

                        HStack {
                            Text("\(catalogo.productos.count) insumos en caché")
                                .font(.system(size: 11))
                                .foregroundStyle(Tema.textoSecundario)
                            Spacer()
                            if catalogo.desactualizado {
                                EtiquetaEstado(texto: "Desactualizado", color: Tema.alerta)
                            } else {
                                EtiquetaEstado(texto: "Al día", color: Tema.exito)
                            }
                        }

                        Button {
                            Task { await catalogo.cargarTodo() }
                        } label: {
                            Label("Actualizar catálogo", systemImage: "arrow.clockwise")
                                .font(.system(size: 12, weight: .medium))
                                .foregroundStyle(Tema.verde)
                        }
                    }
                }

                Button(role: .destructive) {
                    confirmarSalida = true
                } label: {
                    Label("Cerrar sesión", systemImage: "rectangle.portrait.and.arrow.right")
                        .font(.system(size: 14, weight: .medium))
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 14)
                        .background(Tema.peligro.opacity(0.08))
                        .foregroundStyle(Tema.peligro)
                        .clipShape(RoundedRectangle(cornerRadius: 12))
                }

                Text("AgroCorp Mango · v1.0 · Piura, Perú")
                    .font(.system(size: 10))
                    .foregroundStyle(Tema.textoSecundario)
                    .padding(.top, 4)
            }
            .padding(16)
        }
        .background(Tema.fondo.ignoresSafeArea())
        .navigationTitle("Perfil")
        .navigationBarTitleDisplayMode(.inline)
        .confirmationDialog("¿Cerrar sesión?",
                            isPresented: $confirmarSalida, titleVisibility: .visible) {
            Button("Cerrar sesión", role: .destructive) {
                Task { await sesion.cerrarSesion() }
            }
            Button("Cancelar", role: .cancel) {}
        } message: {
            Text("Se borrarán los datos locales y deberás iniciar sesión de nuevo.")
        }
    }

    private var cabecera: some View {
        VStack(spacing: 10) {
            ZStack {
                Circle()
                    .fill(Tema.verdeClaro)
                    .frame(width: 84, height: 84)

                Text(String(usuario.nombre.prefix(1)).uppercased())
                    .font(.system(size: 34, weight: .bold, design: .rounded))
                    .foregroundStyle(Tema.verdeOscuro)
            }

            Text(usuario.nombre)
                .font(.system(size: 20, weight: .bold, design: .rounded))

            Text(usuario.email)
                .font(.system(size: 12))
                .foregroundStyle(Tema.textoSecundario)

            EtiquetaEstado(texto: usuario.rol.nombre, color: Tema.verde, icono: "person.badge.key")
        }
        .padding(.vertical, 20)
    }

    private func fila(_ etiqueta: String, _ valor: String) -> some View {
        HStack {
            Text(etiqueta)
                .font(.system(size: 12))
                .foregroundStyle(Tema.textoSecundario)
            Spacer()
            Text(valor)
                .font(.system(size: 12, weight: .medium))
                .multilineTextAlignment(.trailing)
        }
    }
}
