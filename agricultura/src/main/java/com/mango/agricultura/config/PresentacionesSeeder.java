package com.mango.agricultura.config;

import com.mango.agricultura.model.ProductoPresentacion;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.service.PresentacionesCatalogo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Backfill idempotente de las presentaciones comerciales.
 *
 * <p>Para cada insumo sin presentaciones crea los formatos de su grupo
 * (sacos y bolsas para sólidos, frascos y bidones para líquidos, sobres para
 * polvos) con precio proporcional al contenido.
 *
 * <p>Además normaliza el inventario heredado: si el stock guardado es menor
 * que una presentación completa, se asume que el valor histórico contaba
 * presentaciones y se convierte a unidad base (8 sacos de 50 kg → 400 kg).
 * Esa conversión solo ocurre una vez, porque después el producto ya tiene
 * presentaciones y el seed no vuelve a tocarlo.
 */
@Component
@Order(4)
@RequiredArgsConstructor
@Slf4j
public class PresentacionesSeeder implements CommandLineRunner {

    private final ProductoQuimicoRepository productoRepository;

    @Override
    @Transactional
    public void run(String... args) {
        List<ProductoQuimico> productos = productoRepository.findActivos();
        int creadas = 0;
        int normalizados = 0;

        for (ProductoQuimico producto : productos) {
            normalizados += normalizarStock(producto);

            if (producto.getPresentaciones() != null && !producto.getPresentaciones().isEmpty()) {
                continue;
            }

            BigDecimal precioBase = PresentacionesCatalogo.precioPorUnidadBase(producto);
            List<ProductoPresentacion> nuevas = new ArrayList<>();
            int orden = 1;
            for (PresentacionesCatalogo.Sugerida sugerida
                    : PresentacionesCatalogo.sugeridas(producto)) {
                nuevas.add(ProductoPresentacion.builder()
                        .producto(producto)
                        .nombre(sugerida.nombre())
                        .factorBase(sugerida.factorBase())
                        .precio(PresentacionesCatalogo.precioPara(
                                precioBase, sugerida.factorBase()))
                        .orden(orden++)
                        .activo(true)
                        .build());
            }
            // Se muta la colección gestionada (nunca se reemplaza la instancia):
            // con orphanRemoval, sustituir la lista rompe el flush de Hibernate.
            if (producto.getPresentaciones() == null) {
                producto.setPresentaciones(new ArrayList<>());
            }
            producto.getPresentaciones().clear();
            producto.getPresentaciones().addAll(nuevas);
            sincronizarPresentacionHeredada(producto, nuevas.get(0));
            creadas++;
        }

        if (creadas > 0 || normalizados > 0) {
            log.info("Presentaciones comerciales: {} productos completados, {} stocks "
                    + "normalizados a unidad base", creadas, normalizados);
        }
    }

    /** Interpreta stocks históricos que en realidad contaban presentaciones. */
    private int normalizarStock(ProductoQuimico producto) {
        BigDecimal factor = producto.getUnidadesPorPresentacion();
        BigDecimal stock = producto.getStock();
        if (factor == null || stock == null || factor.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        if (stock.compareTo(BigDecimal.ZERO) > 0 && stock.compareTo(factor) < 0) {
            producto.setStock(stock.multiply(factor));
            log.info("Stock normalizado: '{}' {} → {} {} (se interpretaba en presentaciones)",
                    producto.getNombre(), stock, producto.getStock(), producto.getUnidadMedida());
            return 1;
        }
        return 0;
    }

    /** Mantiene compatibles los campos heredados con la primera presentación. */
    private void sincronizarPresentacionHeredada(ProductoQuimico producto,
                                                  ProductoPresentacion principal) {
        producto.setPresentacion(principal.getNombre());
        producto.setUnidadesPorPresentacion(principal.getFactorBase());
        producto.setTamanioPresentacion(
                PresentacionesCatalogo.tamanio(principal.getNombre()));
        producto.setPresentacionPrincipal(
                PresentacionesCatalogo.empaque(principal.getNombre()));
    }
}
