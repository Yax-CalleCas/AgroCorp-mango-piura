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
import com.mango.agricultura.service.DominioAgronomico;
import com.mango.agricultura.service.GuiaEtapasCampana;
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
 * BR-A15: en producción el seed está desactivado (APP_SEED_ENABLED=false).
 * Las cuentas demo de desarrollo solo se crean si además se define la variable
 * DEMO_PASSWORD (mínimo 12 caracteres); no hay contraseñas fijas en el código.
 * Las contraseñas nunca se escriben en los logs.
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
    // Usuarios demo (solo desarrollo, con DEMO_PASSWORD explícito)
    // ------------------------------------------------------------------

    private void sembrarUsuarios() {
        String demoPassword = appProperties.getSeed().getDemoPassword();
        if (demoPassword == null || demoPassword.isBlank()) {
            log.info("Usuarios demo omitidos: define DEMO_PASSWORD (solo desarrollo) para crearlos");
            return;
        }
        if (demoPassword.length() < 12) {
            log.warn("Usuarios demo omitidos: DEMO_PASSWORD debe tener al menos 12 caracteres");
            return;
        }

        crearUsuarioSiNoExiste("Administrador Piura", "admin@agrocorp.com",
                demoPassword, "999000111", "ADMIN");
        crearUsuarioSiNoExiste("Cajero Piura", "cajero@agrocorp.com",
                demoPassword, "999000112", "CAJERO");
        crearUsuarioSiNoExiste("Ing. Agrónomo Piura", "agronomo@agrocorp.com",
                demoPassword, "999000222", "AGRONOMO");
        crearUsuarioSiNoExiste("Productor Local Sullana", "cliente@agrocorp.com",
                demoPassword, "999000333", "CLIENTE");
        crearUsuarioSiNoExiste("María Torres", "maria@agrocorp.com",
                demoPassword, "999000444", "CLIENTE");
        crearUsuarioSiNoExiste("Juan Quispe", "juan@agrocorp.com",
                demoPassword, "999000555", "CLIENTE");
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
        // Se conservan las referencias para vincular los insumos recomendados
        // de cada fase (insumosRecomendados en /api/etapas/campana-mango).
        EtapaFenologica brotacionKent = crearEtapa(kent, "BROTACION", "Brotación", "ENERGIA_BALANCE", 1, 30,
                "Emisión de brotes vegetativos nuevos tras la poda de postcosecha en los campos de Piura.",
                "Riegos ligeros y frecuentes; monitoreo constante de brotes tiernos.");
        EtapaFenologica floracionKent = crearEtapa(kent, "INDUCCION_FLORAL", "Floración", "ESTRES_NECESARIO", 2, 45,
                "Inducción floral aprovechando las bajas temperaturas nocturnas características del invierno piurano.",
                "Suspender el riego gradualmente (estrés hídrico controlado); reanudar al cuajado.");
        EtapaFenologica cuajadoKent = crearEtapa(kent, "CUAJADO", "Cuajado de fruto", "ENERGIA_BALANCE", 3, 40,
                "Fijación y crecimiento inicial del fruto bajo radiación solar intensa.",
                "Riego constante y soporte nutricional con boro y calcio para asegurar la retención.");
        EtapaFenologica desarrolloKent = crearEtapa(kent, "DESARROLLO_FRUTO", "Desarrollo de fruto", "ENERGIA_BALANCE", 4, 60,
                "Llenado masivo del fruto y acumulación de azúcares antes de la campaña de exportación.",
                "Riegos tecnificados regulares; aplicación de potasio foliar y edáfico cada 15 días.");
        EtapaFenologica maduracionKent = crearEtapa(kent, "MADURACION_COSECHA", "Maduración y cosecha", "ENERGIA_BALANCE", 5, 30,
                "Madurez fisiológica óptima para el empaque y cadena de frío en Piura.",
                "Reducir humedad en el suelo días antes de la cosecha para elevar grados Brix.");

        // --- Etapas de Edward ---
        crearEtapa(edward, "INDUCCION_FLORAL", "Floración", "ESTRES_NECESARIO", 1, 40,
                "Inducción floral temprana en condiciones de la costa norte.",
                "Control riguroso del suministro hídrico.");
        crearEtapa(edward, "CUAJADO", "Cuajado de fruto", "ENERGIA_BALANCE", 2, 45,
                "Fijación y desarrollo inicial de frutos.",
                "Mantener humedad adecuada sin encharcamientos.");
        crearEtapa(edward, "DESARROLLO_FRUTO", "Desarrollo de fruto", "ENERGIA_BALANCE", 3, 55,
                "Crecimiento final y preparación para cosecha.",
                "Aplicación de nutrientes y riego controlado.");

        // --- Etapas de Haden ---
        crearEtapa(haden, "FLORACION", "Floración", "ESTRES_NECESARIO", 1, 42,
                "Floración principal de Haden en valles piuranos.",
                "Estrés hídrico regulado para favorecer panículas uniformes.");
        crearEtapa(haden, "DESARROLLO_FRUTO", "Desarrollo de fruto", "ENERGIA_BALANCE", 2, 65,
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
                "45.90", "120", "1", IMG + "/productos/insumo-generico.svg",
                List.of(antracnosis), List.of(brotacionKent, cuajadoKent)));

        productos.add(producto("Azufre micronizado", "FUNGICIDA", "FUNGICIDA", "Azufre 80%",
                "Saco 25 kg", "KG", "3.0 g/L de agua", "ENERGIA_BALANCE",
                "Control efectivo contra oídio y ácaros en condiciones de clima seco y cálido costeño.",
                "28.00", "85", "25", IMG + "/productos/insumo-generico.svg",
                List.of(oidio), List.of(desarrolloKent)));

        productos.add(producto("Lambdacialotrina 10 EC", "INSECTICIDA", "INSECTICIDA",
                "Lambdacialotrina 10%", "Bidón 1 L", "L", "1.0 mL/L de agua", "ESTRES_NECESARIO",
                "Insecticida de contacto e ingestión para el manejo integrado de mosca de la fruta y trips.",
                "62.50", "60", "1", IMG + "/productos/insumo-generico.svg",
                List.of(mosca, trips), List.of(floracionKent)));

        productos.add(producto("Nitrato de potasio", "FERTILIZANTE", "POTASICO", "N 13% - K2O 46%",
                "Saco 25 kg", "KG", "5 kg/ha por aplicación", "ENERGIA_BALANCE",
                "Nutriente clave en los fundos de Piura para maximizar el calibre, consistencia y grados Brix del mango Kent.",
                "120.00", "45", "25", IMG + "/productos/insumo-generico.svg",
                List.of(), List.of(cuajadoKent, desarrolloKent, maduracionKent)));

        productos.add(producto("Urea agrícola 46%", "FERTILIZANTE", "NITROGENADO", "N 46%",
                "Saco 50 kg", "KG", "3 kg/ha en brotación", "ENERGIA_BALANCE",
                "Fuente nitrogenada para estimular la recuperación rápida y el crecimiento vegetativo post-cosecha.",
                "95.00", "8", "50", IMG + "/productos/insumo-generico.svg",
                List.of(), List.of(brotacionKent)));

        productos.add(producto("Boro foliar 15%", "FERTILIZANTE", "FOLIAR", "B 15%",
                "Bidón 1 L", "L", "1.5 mL/L de agua", "ESTRES_NECESARIO",
                "Corrector nutricional indispensable durante la pre-floración y floración en valles norteños.",
                "38.50", "30", "1", IMG + "/productos/insumo-generico.svg",
                List.of(carenciaBoro), List.of(floracionKent, cuajadoKent)));

        productos.add(producto("Fosfato diamónico DAP", "FERTILIZANTE", "FOSFORADO",
                "N 18% - P2O5 46%", "Saco 50 kg", "KG", "2 kg/ha", "ENERGIA_BALANCE",
                "Aporte de fósforo altamente asimilable para el desarrollo radicular y estímulo floral.",
                "140.00", "25", "50", IMG + "/productos/insumo-generico.svg",
                List.of(), List.of(floracionKent)));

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
                .tamanioPresentacion(DominioAgronomico.inferirTamanioPresentacion(presentacion))
                .presentacionPrincipal(DominioAgronomico.inferirPresentacionPrincipal(presentacion))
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

    private EtapaFenologica crearEtapa(VariedadMango variedad, String codigo, String nombre,
                                       String fase, int orden, int dias, String descripcion,
                                       String riego) {
        GuiaEtapasCampana.Contenido guia = GuiaEtapasCampana.porEtapa(codigo, nombre).orElse(null);
        return etapaRepository.save(EtapaFenologica.builder()
                .variedad(variedad)
                .codigo(codigo)
                .nombreEtapa(nombre)
                .faseFisiologica(fase)
                .orden(orden)
                .diasDuracion(dias)
                .descripcion(descripcion)
                .recomendacionesRiego(riego)
                .imagenUrl(guia != null ? guia.imagenUrl() : null)
                .recomendacionesGenerales(guia != null ? guia.recomendacionesGenerales() : null)
                .erroresComunes(guia != null ? guia.erroresComunes() : null)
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
