package com.mango.agricultura.service;

import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.model.ProductoPresentacion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Reglas de negocio de las presentaciones comerciales.
 *
 * <p>Agrupa los formatos según el estado físico del producto para que el
 * catálogo no mezcle medidas incompatibles:
 * <ul>
 *   <li><b>Abonos sólidos</b> (kg): saco 50 kg, quintal 46 kg y bolsas fraccionadas.</li>
 *   <li><b>Foliares y líquidos</b> (L): bidón 5 L, botella 1 L, frascos de 500/250 ml.</li>
 *   <li><b>Polvos y gránulos</b> (kg): bolsa 1 kg y sobres de 500/250/100 g.</li>
 * </ul>
 * El inventario siempre se lleva en la unidad base del producto (kg o L) y
 * cada presentación declara cuántas unidades base contiene.
 */
public final class PresentacionesCatalogo {

    private static final BigDecimal PRECIO_MINIMO = new BigDecimal("0.10");

    private static final Set<String> CATEGORIAS_POLVO = Set.of(
            "FUNGICIDA", "INSECTICIDA", "HERBICIDA");

    private PresentacionesCatalogo() {
    }

    /** Grupo comercial de un producto según su unidad base y familia. */
    public enum Grupo {
        SOLIDO, LIQUIDO, POLVO, GENERICO
    }

    /** Presentación sugerida antes de asignarle precio. */
    public record Sugerida(String nombre, BigDecimal factorBase) {
    }

    public static Grupo grupo(ProductoQuimico producto) {
        String unidad = producto.getUnidadMedida() == null
                ? "" : producto.getUnidadMedida().trim().toUpperCase(Locale.ROOT);
        String categoria = producto.getCategoria() == null
                ? "" : producto.getCategoria().trim().toUpperCase(Locale.ROOT);

        if ("L".equals(unidad) || "ML".equals(unidad)) {
            return Grupo.LIQUIDO;
        }
        if (CATEGORIAS_POLVO.contains(categoria)) {
            return Grupo.POLVO;
        }
        if ("KG".equals(unidad) || "G".equals(unidad) || "TM".equals(unidad)) {
            return Grupo.SOLIDO;
        }
        return Grupo.GENERICO;
    }

    /**
     * Formatos sugeridos para un producto. Los factores están expresados en la
     * unidad base del insumo (kg o L); los gramos y mililitros se convierten a
     * fracciones (100 g = 0.1 kg, 250 ml = 0.25 L).
     */
    public static List<Sugerida> sugeridas(ProductoQuimico producto) {
        return switch (grupo(producto)) {
            case LIQUIDO -> List.of(
                    new Sugerida("Bidón 5 L", new BigDecimal("5")),
                    new Sugerida("Botella 1 L", new BigDecimal("1")),
                    new Sugerida("Frasco 500 ml", new BigDecimal("0.5")),
                    new Sugerida("Frasco 250 ml", new BigDecimal("0.25")));
            case POLVO -> List.of(
                    new Sugerida("Bolsa 1 kg", new BigDecimal("1")),
                    new Sugerida("Sobre 500 g", new BigDecimal("0.5")),
                    new Sugerida("Sobre 250 g", new BigDecimal("0.25")),
                    new Sugerida("Sobre 100 g", new BigDecimal("0.1")));
            case SOLIDO -> List.of(
                    new Sugerida("Saco 50 kg", new BigDecimal("50")),
                    new Sugerida("Quintal 46 kg", new BigDecimal("46")),
                    new Sugerida("Bolsa 10 kg", new BigDecimal("10")),
                    new Sugerida("Bolsa 5 kg", new BigDecimal("5")),
                    new Sugerida("Bolsa 1 kg", new BigDecimal("1")));
            case GENERICO -> List.of(
                    new Sugerida("Unidad", BigDecimal.ONE));
        };
    }

    /**
     * Precio por unidad base a partir del precio y factor actuales del
     * producto. Si no hay factor válido se usa el precio como precio unitario.
     */
    public static BigDecimal precioPorUnidadBase(ProductoQuimico producto) {
        BigDecimal precio = producto.getPrecio() == null ? BigDecimal.ZERO : producto.getPrecio();
        BigDecimal factor = producto.getUnidadesPorPresentacion();
        if (factor == null || factor.compareTo(BigDecimal.ZERO) <= 0) {
            return precio;
        }
        return precio.divide(factor, 4, RoundingMode.HALF_UP);
    }

    /** Precio de una presentación proporcional al contenido, mínimo S/ 0.10. */
    public static BigDecimal precioPara(BigDecimal precioPorUnidadBase, BigDecimal factorBase) {
        BigDecimal precio = precioPorUnidadBase.multiply(factorBase)
                .setScale(2, RoundingMode.HALF_UP);
        return precio.compareTo(PRECIO_MINIMO) < 0 ? PRECIO_MINIMO : precio;
    }

    /**
     * Empaque legible a partir del nombre ("Saco 50 kg" → "Saco").
     * El frontend lo usa para agrupar el selector de compra.
     */
    public static String empaque(String nombre) {
        if (nombre == null) {
            return "Unidad";
        }
        String limpio = nombre.trim();
        if (limpio.toLowerCase(Locale.ROOT).startsWith("bidón")
                || limpio.toLowerCase(Locale.ROOT).startsWith("bidon")
                || limpio.toLowerCase(Locale.ROOT).startsWith("galonera")) {
            return "Bidón";
        }
        int espacio = limpio.indexOf(' ');
        String primera = espacio > 0 ? limpio.substring(0, espacio) : limpio;
        return primera.isEmpty() ? "Unidad" : primera;
    }

    /** Factor de la presentación principal (primera de la lista) o null. */
    public static BigDecimal factorPrincipal(ProductoQuimico producto) {
        List<ProductoPresentacion> presentaciones = producto.getPresentaciones();
        if (presentaciones == null || presentaciones.isEmpty()) {
            return producto.getUnidadesPorPresentacion();
        }
        return presentaciones.get(0).getFactorBase();
    }

    /** Disponibles (presentaciones completas) según el stock en unidad base. */
    public static int disponibles(BigDecimal stock, BigDecimal factorBase) {
        if (stock == null || factorBase == null || factorBase.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        int disponibles = stock.divide(factorBase, 0, RoundingMode.FLOOR).intValue();
        return Math.max(disponibles, 0);
    }

    /** Etiqueta del tamaño de una presentación ("Saco 50 kg" → "50 kg"). */
    public static String tamanio(String nombre) {
        if (nombre == null) {
            return null;
        }
        int espacio = nombre.trim().lastIndexOf(' ');
        return espacio > 0 ? nombre.trim().substring(espacio + 1) : null;
    }
}
