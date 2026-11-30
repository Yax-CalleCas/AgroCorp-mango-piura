package com.mango.agricultura.config;

import com.mango.agricultura.model.EtapaFenologica;
import com.mango.agricultura.model.PlagaEnfermedad;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.model.Rol;
import com.mango.agricultura.model.Usuario;
import com.mango.agricultura.model.VariedadMango;
import com.mango.agricultura.repository.EtapaFenologicaRepository;
import com.mango.agricultura.repository.PlagaEnfermedadRepository;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.repository.RolRepository;
import com.mango.agricultura.repository.UsuarioRepository;
import com.mango.agricultura.repository.VariedadMangoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Carga inicial idempotente del sistema adaptada al sector agrícola de Piura, Perú.
 *
 * Orden de arranque:
 * 1. DataInitializer crea los roles.
 * 2. DataSeeder crea usuarios demo y el catálogo agronómico completo.
 *
 * Las imágenes se sirven desde el propio backend en /img/... para no depender
 * de servicios externos. Se puede desactivar con app.seed.enabled=false.
 *
 * BR-A15: usuarios demo documentados en README. Las contraseñas NO se escriben
 * en los logs; solo se informa qué cuentas se crearon.
 */
@Component
@RequiredArgsConstructor
@Order(2)
@Slf4j
public class DataSeeder implements CommandLineRunner {

    /** Base de las imágenes servidas por Spring desde static/img. */
    private static final String IMG = "/img";

    private final VariedadMangoRepository variedadRepository;
    private final EtapaFenologicaRepository etapaRepository;
    private final PlagaEnfermedadRepository plagaRepository;
    private final ProductoQuimicoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    @Override
    @Transactional
    public void run(String... args) {
        if (!appProperties.getSeed().isEnabled()) {
            log.info("Seed deshabilitado por configuración (app.seed.enabled=false)");
            return;
        }

        sembrarUsuarios();

        if (variedadRepository.count() > 0) {
            log.info("Catálogo agronómico ya inicializado, se omite el seed de catálogo");
            return;
        }

        log.info("Cargando catálogo agronómico inicial para Piura...");
        sembrarCatalogo();
    }

    // ------------------------------------------------------------------
    // Usuarios demo (Piura / AgroCorp)
    // ------------------------------------------------------------------

    private void sembrarUsuarios() {
        String passwordDemo = passwordDemo();
        crearUsuarioSiNoExiste("Administrador Piura", "admin@agrocorp.com",
                passwordDemo, "999000111", "ADMIN");
        crearUsuarioSiNoExiste("Cajero Piura", "cajero@agrocorp.com",
                passwordDemo, "999000112", "CAJERO");
        crearUsuarioSiNoExiste("Ing. Agrónomo Piura", "agronomo@agrocorp.com",
                passwordDemo, "999000222", "AGRONOMO");
        crearUsuarioSiNoExiste("Productor Local Sullana", "cliente@agrocorp.com",
                passwordDemo, "999000333", "CLIENTE");
        crearUsuarioSiNoExiste("María Torres", "maria@agrocorp.com",
                passwordDemo, "999000444", "CLIENTE");
        crearUsuarioSiNoExiste("Juan Quispe", "juan@agrocorp.com",
                passwordDemo, "999000555", "CLIENTE");
    }

    /** Contraseña de los usuarios demo: solo por entorno, nunca en el código. */
    private static String passwordDemo() {
        String value = System.getenv("DEMO_PASSWORD");
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Define DEMO_PASSWORD para sembrar los usuarios demo, o desactiva app.seed.enabled.");
        }
        return value;
    }

    private void crearUsuarioSiNoExiste(String nombre, String email, String password,
                                        String telefono, String rolNombre) {
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            return;
        }

        Rol rol = rolRepository.findByNombreIgnoreCase(rolNombre)
                .orElseThrow(() -> new IllegalStateException("Rol no configurado: " + rolNombre));

        usuarioRepository.save(Usuario.builder()
                .nombre(nombre)
                .email(email.toLowerCase())
                .password(passwordEncoder.encode(password))
                .telefono(telefono)
                .activo(true)
                .rol(rol)
                .intentosFallidos(0)
                .nivelBloqueo((short) 0)
                .build());

        log.info("Usuario demo creado: {} ({})", email, rolNombre);
    }

    // ------------------------------------------------------------------
    // Catálogo agronómico enfocado en la campaña de exportación de Piura
    // ------------------------------------------------------------------

    private void sembrarCatalogo() {
        VariedadMango kent = crearVariedad(
                "Kent",
                "La variedad estrella de exportación en los valles de Piura y San Lorenzo. Pulpa firme, "
                        + "excelente dulzor y bajo contenido de fibra. Muy cotizada en los mercados de "
                        + "Estados Unidos y Europa por su gran vida poscosecha.",
                IMG + "/variedades/kent.jpg",
                "Valle de San Lorenzo, Piura - Perú", "Octubre - Enero", 4, 2, 2, 3);

        VariedadMango edward = crearVariedad(
                "Edward",
                "Variedad con cosecha temprana en la costa norte peruana, destacada por su aroma "
                        + "intenso y textura suave. Muy rentable por hectárea en valles de Piura.",
                IMG + "/variedades/edward.jpg",
                "Piura, Perú", "Octubre - Diciembre", 3, 3, 2, 4);

        VariedadMango haden = crearVariedad(
                "Haden",
                "Clásico mango de coloración roja intensa cultivado en la región norte. Agradable "
                        + "aroma y perfil floral, ideal para consumo en fresco y comercialización local/exportación.",
                IMG + "/variedades/haden.jpg",
                "Piura, Perú", "Noviembre - Enero", 5, 2, 3, 5);

        // --- Etapas fenológicas de Kent (ciclo adaptado a la costa norte) ---
        crearEtapa(kent, "Brotación", "ENERGIA_BALANCE", 1, 30,
                "Emisión de brotes vegetativos nuevos tras la poda de postcosecha en los campos de Piura.",
                "Riegos ligeros y frecuentes; monitoreo constante de brotes tiernos.");
        crearEtapa(kent, "Floración", "ESTRES_NECESARIO", 2, 45,
                "Inducción floral aprovechando las bajas temperaturas nocturnas características del invierno piurano.",
                "Suspender el riego gradualmente (estrés hídrico controlado); reanudar al cuajado.");
        crearEtapa(kent, "Cuajado de fruto", "ENERGIA_BALANCE", 3, 40,
                "Fijación y crecimiento inicial del fruto bajo radiación solar intensa.",
                "Riego constante y soporte nutricional con boro y calcio para asegurar la retención.");
        crearEtapa(kent, "Desarrollo de fruto", "ENERGIA_BALANCE", 4, 60,
                "Llenado masivo del fruto y acumulación de azúcares antes de la campaña de exportación.",
                "Riegos tecnificados regulares; aplicación de potasio foliar y edáfico cada 15 días.");
        crearEtapa(kent, "Maduración y cosecha", "ENERGIA_BALANCE", 5, 30,
                "Madurez fisiológica óptima para el empaque y cadena de frío en Piura.",
                "Reducir humedad en el suelo días antes de la cosecha para elevar grados Brix.");

        // --- Etapas de Edward ---
        crearEtapa(edward, "Floración", "ESTRES_NECESARIO", 1, 40,
                "Inducción floral temprana en condiciones de la costa norte.",
                "Control riguroso del suministro hídrico.");
        crearEtapa(edward, "Cuajado de fruto", "ENERGIA_BALANCE", 2, 45,
                "Fijación y desarrollo inicial de frutos.",
                "Mantener humedad adecuada sin encharcamientos.");
        crearEtapa(edward, "Desarrollo de fruto", "ENERGIA_BALANCE", 3, 55,
                "Crecimiento final y preparación para cosecha.",
                "Aplicación de nutrientes y riego controlado.");

        // --- Etapas de Haden ---
        crearEtapa(haden, "Floración", "ESTRES_NECESARIO", 1, 42,
                "Floración principal de Haden en valles piuranos.",
                "Estrés hídrico regulado para favorecer panículas uniformes.");
        crearEtapa(haden, "Desarrollo de fruto", "ENERGIA_BALANCE", 2, 65,
                "Llenado y toma de coloración roja típica de la variedad.",
                "Riego constante y manejo de luz para la coloración externa.");

        // --- Plagas y enfermedades comunes en Piura ---
        PlagaEnfermedad antracnosis = crearPlaga("Antracnosis", "Enfermedad", "ALTO",
                "Manchas oscuras y hundidas en panículas florales y frutos; muy activa en campañas húmedas en Piura.");
        PlagaEnfermedad oidio = crearPlaga("Oídio", "Enfermedad", "MEDIO",
                "Crecimiento fungoso blanquecino en hojas y brotes nuevos que afecta el normal desarrollo de la floración.");
        PlagaEnfermedad mosca = crearPlaga("Mosca de la fruta (Ceratitis capitata)", "Plaga", "ALTO",
                "Picaduras y perforaciones en la epidermis del mango con presencia de larvas en la pulpa. Crítica para exportación.");
        PlagaEnfermedad trips = crearPlaga("Trips", "Plaga", "MEDIO",
                "Daños superficiales argéntidos y cicatrices plateadas o russeting en la cáscara del fruto.");
        PlagaEnfermedad carenciaBoro = crearPlaga("Carencia de boro", "Carencia Nutricional", "BAJO",
                "Brotes deformados, brotación en manojos y caída masiva de flores por baja asimilación de micronutrientes.");

        // --- Insumos recomendados para la agricultura en Piura ---
        // El factor de presentación permite convertir presentaciones enteras a
        // unidad base: "Saco 25 kg" → 25.000 KG.
        List<ProductoQuimico> productos = new ArrayList<>();

        productos.add(producto("Mancozeb 80 WP", "FUNGICIDA", "FUNGICIDA", "Mancozeb 80%",
                "Saco 1 kg", "KG", "2.5 g/L de agua", "ENERGIA_BALANCE",
                "Fungicida preventivo de amplio uso en campos de mango en Piura para el control de antracnosis.",
                "45.90", "120", "1", IMG + "/productos/mancozeb.jpg",
                List.of(antracnosis), List.of()));

        productos.add(producto("Azufre micronizado", "FUNGICIDA", "FUNGICIDA", "Azufre 80%",
                "Saco 25 kg", "KG", "3.0 g/L de agua", "ENERGIA_BALANCE",
                "Control efectivo contra oídio y ácaros en condiciones de clima seco y cálido costeño.",
                "28.00", "85", "25", IMG + "/productos/azufre.jpg",
                List.of(oidio), List.of()));

        productos.add(producto("Lambdacialotrina 10 EC", "INSECTICIDA", "INSECTICIDA",
                "Lambdacialotrina 10%", "Bidón 1 L", "L", "1.0 mL/L de agua", "ESTRES_NECESARIO",
                "Insecticida de contacto e ingestión para el manejo integrado de mosca de la fruta y trips.",
                "62.50", "60", "1", IMG + "/productos/lambdacialotrina.jpg",
                List.of(mosca, trips), List.of()));

        productos.add(producto("Nitrato de potasio", "FERTILIZANTE", "POTASICO", "N 13% - K2O 46%",
                "Saco 25 kg", "KG", "5 kg/ha por aplicación", "ENERGIA_BALANCE",
                "Nutriente clave en los fundos de Piura para maximizar el calibre, consistencia y grados Brix del mango Kent.",
                "120.00", "45", "25", IMG + "/productos/nitrato-potasio.jpg",
                List.of(), List.of()));

        productos.add(producto("Urea agrícola 46%", "FERTILIZANTE", "NITROGENADO", "N 46%",
                "Saco 50 kg", "KG", "3 kg/ha en brotación", "ENERGIA_BALANCE",
                "Fuente nitrogenada para estimular la recuperación rápida y el crecimiento vegetativo post-cosecha.",
                "95.00", "8", "50", IMG + "/productos/urea.jpg",
                List.of(), List.of()));

        productos.add(producto("Boro foliar 15%", "FERTILIZANTE", "FOLIAR", "B 15%",
                "Bidón 1 L", "L", "1.5 mL/L de agua", "ESTRES_NECESARIO",
                "Corrector nutricional indispensable durante la pre-floración y floración en valles norteños.",
                "38.50", "30", "1", IMG + "/productos/boro-foliar.jpg",
                List.of(carenciaBoro), List.of()));

        productos.add(producto("Fosfato diamónico DAP", "FERTILIZANTE", "FOSFORADO",
                "N 18% - P2O5 46%", "Saco 50 kg", "KG", "2 kg/ha", "ENERGIA_BALANCE",
                "Aporte de fósforo altamente asimilable para el desarrollo radicular y estímulo floral.",
                "140.00", "25", "50", IMG + "/productos/dap.jpg",
                List.of(), List.of()));

        productoRepository.saveAll(productos);

        log.info("Catálogo cargado exitosamente para Piura: {} variedades, {} etapas, {} plagas, {} insumos",
                variedadRepository.count(), etapaRepository.count(),
                plagaRepository.count(), productoRepository.count());
    }

    private ProductoQuimico producto(String nombre, String tipo, String categoria,
                                     String composicion, String presentacion, String unidad,
                                     String dosis, String fase, String descripcion,
                                     String precio, String stock, String factor,
                                     String imagen, List<PlagaEnfermedad> plagas,
                                     List<EtapaFenologica> etapas) {
        return ProductoQuimico.builder()
                .nombre(nombre)
                .tipo(tipo)
                .categoria(categoria)
                .composicion(composicion)
                .presentacion(presentacion)
                .unidadMedida(unidad)
                .dosisRecomendada(dosis)
                .etapaFisiologicaIdeal(fase)
                .descripcion(descripcion)
                .precio(new BigDecimal(precio))
                .stock(new BigDecimal(stock))
                .unidadesPorPresentacion(new BigDecimal(factor))
                .imagenUrl(imagen)
                .activo(true)
                .plagas(new ArrayList<>(plagas))
                .etapas(new ArrayList<>(etapas))
                .build();
    }

    private VariedadMango crearVariedad(String nombre, String descripcion, String imagen,
                                        String origen, String temporada, int dulzor, int acidez,
                                        int fibra, int aroma) {
        return variedadRepository.save(VariedadMango.builder()
                .nombre(nombre)
                .descripcion(descripcion)
                .imagenPerfil(imagen)
                .origen(origen)
                .temporada(temporada)
                .caracteristicasClimaticas("Clima árido subtropical de la costa norte (Piura), alta insolación, "
                        + "temperaturas de 22-34 °C y baja humedad relativa.")
                .dulzor(dulzor).acidez(acidez).fibra(fibra).aroma(aroma)
                .build());
    }

    private EtapaFenologica crearEtapa(VariedadMango variedad, String nombre, String fase,
                                       int orden, int dias, String descripcion, String riego) {
        return etapaRepository.save(EtapaFenologica.builder()
                .variedad(variedad)
                .nombreEtapa(nombre)
                .faseFisiologica(fase)
                .orden(orden)
                .diasDuracion(dias)
                .descripcion(descripcion)
                .recomendacionesRiego(riego)
                .build());
    }

    private PlagaEnfermedad crearPlaga(String nombre, String tipo, String riesgo, String sintomas) {
        return plagaRepository.save(PlagaEnfermedad.builder()
                .nombre(nombre)
                .tipo(tipo)
                .nivelRiesgo(riesgo)
                .sintomasDescripcion(sintomas)
                .build());
    }
}
