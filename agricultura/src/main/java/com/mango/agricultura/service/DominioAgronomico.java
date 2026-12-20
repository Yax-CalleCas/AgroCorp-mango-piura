package com.mango.agricultura.service;

import com.mango.agricultura.exception.BusinessException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reglas y catálogos cerrados compartidos por los servicios.
 * Centraliza los valores válidos para no repetirlos ni permitir inconsistencias.
 */
public final class DominioAgronomico {

    private DominioAgronomico() {
    }

    /** Fases fisiológicas usadas para clasificar productos y etapas. */
    public static final Set<String> FASES = Set.of("ESTRES_NECESARIO", "ENERGIA_BALANCE");

    /** Familias de insumos que muestra el catálogo. */
    public static final Set<String> CATEGORIAS = Set.of(
            "NITROGENADO", "POTASICO", "FOSFORADO", "FOLIAR",
            "MICRONUTRIENTE", "FUNGICIDA", "INSECTICIDA", "HERBICIDA", "OTRO");

    /** Unidades base admitidas para stock y presentación. */
    public static final Set<String> UNIDADES = Set.of("KG", "G", "TM", "L", "ML", "UNIDAD");

    /** Unidades de masa. */
    public static final Set<String> UNIDADES_MASA = Set.of("KG", "G", "TM");

    /** Unidades de volumen. */
    public static final Set<String> UNIDADES_VOLUMEN = Set.of("L", "ML");

    /** Unidades de conteo. */
    public static final Set<String> UNIDADES_CONTEO = Set.of("UNIDAD");

    /**
     * Equivalencia de cada unidad base con la unidad de referencia.
     * Masa → KG ; Volumen → L ; Conteo → UNIDAD.
     */
    private static final Map<String, BigDecimal> FACTOR_A_REFERENCIA = Map.of(
            "KG", BigDecimal.ONE,
            "G", new BigDecimal("0.001"),
            "TM", new BigDecimal("1000"),
            "L", BigDecimal.ONE,
            "ML", new BigDecimal("0.001"),
            "UNIDAD", BigDecimal.ONE);

    /** Categorías que solo admiten masa (fertilizantes de suelo). */
    private static final Set<String> SOLO_MASA = Set.of("NITROGENADO", "POTASICO", "FOSFORADO");

    /** Categorías que solo admiten volumen (formulación foliar líquida). */
    private static final Set<String> SOLO_VOLUMEN = Set.of("FOLIAR");

    /** Niveles de severidad de una plaga o enfermedad. */
    public static final Set<String> NIVELES_RIESGO = Set.of("BAJO", "MEDIO", "ALTO");

    /**
     * Presentación comercial con envase + tamaño: "Saco 25 kg", "Bidón 1 L",
     * "Frasco 100 g", "Bolsa 50 kg", "Litro 1 L".
     */
    private static final Pattern PATRON_ENVASE = Pattern.compile(
            "^(saco|bolsa|bid[oó]n|frasco|litro|gal[oó]n|caja|tanque|balde)\\s+(.+)$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    /**
     * Normaliza una fase fisiológica y falla con 400 si no es válida.
     * Devuelve null cuando no se envía valor (filtro opcional).
     */
    public static String normalizarFase(String fase) {
        if (fase == null || fase.isBlank()) {
            return null;
        }
        String normalizada = fase.trim().toUpperCase();
        if (!FASES.contains(normalizada)) {
            throw new BusinessException(
                    "Fase fisiológica inválida. Valores permitidos: ESTRES_NECESARIO, ENERGIA_BALANCE");
        }
        return normalizada;
    }

    /** Valida y normaliza la categoría de un insumo. */
    public static String normalizarCategoria(String categoria) {
        if (categoria == null || categoria.isBlank()) {
            return null;
        }
        String normalizada = categoria.trim().toUpperCase();
        if (!CATEGORIAS.contains(normalizada)) {
            throw new BusinessException("Categoría inválida. Valores permitidos: "
                    + String.join(", ", CATEGORIAS));
        }
        return normalizada;
    }

    /** Valida la unidad de medida del stock. */
    public static String normalizarUnidad(String unidad) {
        if (unidad == null || unidad.isBlank()) {
            return null;
        }
        String normalizada = unidad.trim().toUpperCase();
        if (!UNIDADES.contains(normalizada)) {
            throw new BusinessException("Unidad inválida. Valores permitidos: "
                    + String.join(", ", UNIDADES));
        }
        return normalizada;
    }

    /**
     * Valida que la unidad sea coherente con la categoría del insumo.
     * Incoherente → 400 (sección 8, "Unidades y stock").
     */
    public static void validarCompatibilidadUnidad(String categoria, String unidad) {
        if (categoria == null || unidad == null) {
            return;
        }
        boolean esMasa = UNIDADES_MASA.contains(unidad);
        boolean esVolumen = UNIDADES_VOLUMEN.contains(unidad);
        boolean esConteo = UNIDADES_CONTEO.contains(unidad);

        if (SOLO_MASA.contains(categoria) && !esMasa) {
            throw new BusinessException("La categoría " + categoria
                    + " requiere una unidad de masa (KG, G o TM); recibido: " + unidad);
        }
        if (SOLO_VOLUMEN.contains(categoria) && !esVolumen) {
            throw new BusinessException("La categoría " + categoria
                    + " requiere una unidad de volumen (L o ML); recibido: " + unidad);
        }
        if (!esMasa && !esVolumen && !esConteo) {
            throw new BusinessException("Unidad no soportada: " + unidad);
        }
        if (esConteo && "FOLIAR".equals(categoria)) {
            throw new BusinessException("La categoría FOLIAR no admite la unidad UNIDAD");
        }
    }

    /** Factor de la unidad con respecto a su referencia (KG, L o UNIDAD). */
    public static BigDecimal factorReferencia(String unidad) {
        BigDecimal factor = FACTOR_A_REFERENCIA.get(unidad);
        if (factor == null) {
            throw new BusinessException("Unidad no soportada: " + unidad);
        }
        return factor;
    }

    /** Valida el nivel de riesgo de una plaga. */
    public static String normalizarNivelRiesgo(String nivel) {
        if (nivel == null || nivel.isBlank()) {
            return null;
        }
        String normalizada = nivel.trim().toUpperCase();
        if (!NIVELES_RIESGO.contains(normalizada)) {
            throw new BusinessException("Nivel de riesgo inválido. Valores permitidos: BAJO, MEDIO, ALTO");
        }
        return normalizada;
    }

    /**
     * Infiere el tamaño de presentación a partir del texto comercial.
     * "Saco 50 kg" → "50 kg"; "Polvo" o "Granel" → null (no aplica).
     */
    public static String inferirTamanioPresentacion(String presentacion) {
        if (presentacion == null || presentacion.isBlank()) {
            return null;
        }
        Matcher matcher = PATRON_ENVASE.matcher(presentacion.trim());
        if (!matcher.matches()) {
            return null;
        }
        String tamanio = matcher.group(2).trim();
        return tamanio.isEmpty() ? null : tamanio;
    }

    /**
     * Infiere el tipo de empaque principal a partir del texto comercial.
     * "Saco 50 kg" → "Bolsa"; "Bidón 1 L" → "Bidón"; "Polvo" → null.
     */
    public static String inferirPresentacionPrincipal(String presentacion) {
        if (presentacion == null || presentacion.isBlank()) {
            return null;
        }
        Matcher matcher = PATRON_ENVASE.matcher(presentacion.trim());
        if (!matcher.matches()) {
            return null;
        }
        String envase = matcher.group(1).toLowerCase(Locale.ROOT);
        return switch (envase) {
            case "saco", "bolsa" -> "Bolsa";
            case "bidón" -> "Bidón";
            case "frasco" -> "Frasco";
            case "litro" -> "Litro";
            case "galón" -> "Galón";
            case "caja" -> "Caja";
            case "tanque" -> "Tanque";
            case "balde" -> "Balde";
            default -> null;
        };
    }

    /** Valida que la unidad de un producto sea válida para conservar el stock. */
    public static String unidadParaStock(String unidad) {
        String normalizada = normalizarUnidad(unidad);
        if (normalizada == null) {
            throw new BusinessException("La unidad de medida es obligatoria para controlar stock",
                    HttpStatus.BAD_REQUEST);
        }
        return normalizada;
    }
}
