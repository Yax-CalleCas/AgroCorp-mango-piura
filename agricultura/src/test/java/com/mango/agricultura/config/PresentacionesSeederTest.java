package com.mango.agricultura.config;

import com.mango.agricultura.model.ProductoPresentacion;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Regresión del bug de stock: PresentacionesSeeder se ejecuta en cada arranque
 * y antes multiplicaba por el factor cualquier stock menor que una presentación
 * (45 kg de nitrato de potasio → 2 250 kg). El seed debe ser idempotente y no
 * tocar el inventario.
 */
class PresentacionesSeederTest {

    private ProductoQuimicoRepository productoRepository;
    private PresentacionesSeeder seeder;

    @BeforeEach
    void setUp() {
        productoRepository = mock(ProductoQuimicoRepository.class);
        seeder = new PresentacionesSeeder(productoRepository);
    }

    @Test
    @DisplayName("un producto con presentaciones y stock menor al factor conserva su stock")
    void noMultiplicaStockEnCadaReinicio() {
        ProductoPresentacion saco = ProductoPresentacion.builder()
                .id(1).nombre("Saco 50 kg")
                .factorBase(new BigDecimal("50"))
                .precio(new BigDecimal("240.00")).orden(1).activo(true).build();
        ProductoQuimico nitrato = producto(
                new BigDecimal("45"), new BigDecimal("50"),
                new ArrayList<>(List.of(saco)));
        saco.setProducto(nitrato);
        when(productoRepository.findActivos()).thenReturn(List.of(nitrato));

        seeder.run();
        seeder.run();
        seeder.run();

        assertThat(nitrato.getStock()).isEqualByComparingTo("45");
        assertThat(nitrato.getPresentaciones()).hasSize(1);
    }

    @Test
    @DisplayName("al completar presentaciones no altera el stock y es idempotente")
    void completaPresentacionesSinTocarStock() {
        ProductoQuimico nitrato = producto(
                new BigDecimal("45"), new BigDecimal("25"), new ArrayList<>());
        when(productoRepository.findActivos()).thenReturn(List.of(nitrato));

        seeder.run();

        assertThat(nitrato.getStock()).isEqualByComparingTo("45");
        assertThat(nitrato.getPresentaciones()).hasSize(5);
        assertThat(nitrato.getPresentaciones().get(0).getNombre()).isEqualTo("Saco 50 kg");
        assertThat(nitrato.getUnidadesPorPresentacion()).isEqualByComparingTo("50");

        seeder.run();

        assertThat(nitrato.getStock()).isEqualByComparingTo("45");
        assertThat(nitrato.getPresentaciones()).hasSize(5);
    }

    private ProductoQuimico producto(BigDecimal stock, BigDecimal factor,
                                     List<ProductoPresentacion> presentaciones) {
        return ProductoQuimico.builder()
                .id(4)
                .nombre("Nitrato de potasio")
                .tipo("FERTILIZANTE")
                .categoria("POTASICO")
                .unidadMedida("KG")
                .precio(new BigDecimal("120.00"))
                .stock(stock)
                .unidadesPorPresentacion(factor)
                .presentacion("Saco 25 kg")
                .activo(true)
                .presentaciones(presentaciones)
                .build();
    }
}
