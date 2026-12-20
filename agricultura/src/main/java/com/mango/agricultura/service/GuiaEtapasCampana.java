package com.mango.agricultura.service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Guía agronómica de las etapas de la campaña de mango (ciclo Kent).
 *
 * Centraliza los textos de imagen, recomendaciones generales, errores comunes
 * e insumos sugeridos para que el seed inicial y el backfill de bases de datos
 * existentes entreguen exactamente el mismo contenido.
 */
public final class GuiaEtapasCampana {

    /** Ruta pública de las ilustraciones servidas por el backend. */
    public static final String CARPETA_IMAGENES = "/img/etapas";

    public record Contenido(
            String codigo,
            String imagenUrl,
            String recomendacionesGenerales,
            String erroresComunes,
            List<String> insumosSugeridos) {
    }

    private static final Contenido BROTACION = new Contenido(
            "BROTACION",
            CARPETA_IMAGENES + "/brotacion.svg",
            "Realiza la poda de postcosecha y mantén riegos ligeros y frecuentes durante las primeras "
                    + "3 semanas para estimular brotes sanos y uniformes. Protege los brotes tiernos de la antracnosis.",
            "Podar en plena brotación o eliminar más del 20-30 % del dosel; descuidar el control de "
                    + "antracnosis en brotes nuevos y aplicar herbicidas con deriva sobre el follaje joven.",
            List.of("Urea agrícola 46%", "Mancozeb 80 WP"));

    private static final Contenido FLORACION = new Contenido(
            "FLORACION",
            CARPETA_IMAGENES + "/floracion.svg",
            "Suspende el riego de forma gradual para provocar un estrés hídrico controlado y favorecer "
                    + "una floración uniforme. Refuerza boro y fósforo antes de la apertura floral.",
            "Aplicar un estrés hídrico excesivo o prolongado; fumigar en plena floración o con abejas "
                    + "polinizando, y abandonar el monitoreo de trips y mosca de la fruta.",
            List.of("Boro foliar 15%", "Fosfato diamónico DAP", "Lambdacialotrina 10 EC"));

    private static final Contenido CUAJADO = new Contenido(
            "CUAJADO",
            CARPETA_IMAGENES + "/cuajado.svg",
            "Reanuda el riego de forma constante sin encharcar y asegura boro y calcio para mejorar la "
                    + "retención de los frutos recién cuajados.",
            "Dejar el suelo completamente seco después de la floración o aplicar dosis altas de nitrógeno, "
                    + "que provocan caída de frutos y crecimiento vegetativo excesivo.",
            List.of("Boro foliar 15%", "Nitrato de potasio", "Mancozeb 80 WP"));

    private static final Contenido DESARROLLO_FRUTO = new Contenido(
            "DESARROLLO_FRUTO",
            CARPETA_IMAGENES + "/desarrollo-fruto.svg",
            "Mantén riegos tecnificados regulares y aplica potasio cada 15 días para favorecer el llenado "
                    + "del fruto y el calibre comercial.",
            "Alternar déficit hídrico severo con riegos abundantes (rajado y caída de fruto); descuidar el "
                    + "monitoreo de mosca de la fruta y trips.",
            List.of("Nitrato de potasio", "Azufre micronizado"));

    private static final Contenido MADURACION_COSECHA = new Contenido(
            "MADURACION_COSECHA",
            CARPETA_IMAGENES + "/maduracion-cosecha.svg",
            "Reduce la humedad del suelo días antes de la cosecha para concentrar azúcares (grados Brix) "
                    + "y planifica la cosecha en horas frescas.",
            "Cosechar con lluvia o rocío, demorar el traslado a empaque o aplicar insumos sin respetar el "
                    + "periodo de carencia antes de la cosecha.",
            List.of("Nitrato de potasio"));

    private static final Map<String, Contenido> POR_CODIGO = Map.of(
            "BROTACION", BROTACION,
            "INDUCCION_FLORAL", new Contenido("INDUCCION_FLORAL", FLORACION.imagenUrl(),
                    FLORACION.recomendacionesGenerales(), FLORACION.erroresComunes(),
                    FLORACION.insumosSugeridos()),
            "FLORACION", FLORACION,
            "CUAJADO", CUAJADO,
            "DESARROLLO_FRUTO", DESARROLLO_FRUTO,
            "MADURACION_COSECHA", MADURACION_COSECHA);

    private GuiaEtapasCampana() {
    }

    /** Busca la guía por código operativo o, si falta, por nombre de etapa. */
    public static Optional<Contenido> porEtapa(String codigo, String nombreEtapa) {
        String clave = normalizarCodigo(codigo, nombreEtapa);
        return clave == null ? Optional.empty() : Optional.ofNullable(POR_CODIGO.get(clave));
    }

    /**
     * Devuelve el código de guía para una etapa legada. Primero usa el código
     * estable y, si es null, lo deduce del nombre (sin tildes ni mayúsculas).
     */
    public static String normalizarCodigo(String codigo, String nombreEtapa) {
        if (codigo != null && !codigo.isBlank()) {
            String limpio = codigo.trim().toUpperCase(Locale.ROOT);
            if (POR_CODIGO.containsKey(limpio)) {
                return limpio;
            }
        }
        if (nombreEtapa == null || nombreEtapa.isBlank()) {
            return null;
        }
        String nombre = Normalizer.normalize(nombreEtapa, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .trim()
                .toLowerCase(Locale.ROOT);
        if (nombre.startsWith("brotacion")) {
            return "BROTACION";
        }
        if (nombre.startsWith("induccion floral")) {
            return "INDUCCION_FLORAL";
        }
        if (nombre.startsWith("floracion")) {
            return "FLORACION";
        }
        if (nombre.startsWith("cuajado")) {
            return "CUAJADO";
        }
        if (nombre.startsWith("desarrollo")) {
            return "DESARROLLO_FRUTO";
        }
        if (nombre.startsWith("maduracion") || nombre.startsWith("cosecha")) {
            return "MADURACION_COSECHA";
        }
        return null;
    }
}
