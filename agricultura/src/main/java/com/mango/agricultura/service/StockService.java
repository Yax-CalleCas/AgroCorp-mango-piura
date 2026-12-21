package com.mango.agricultura.service;

import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.exception.StockInsuficienteException;
import com.mango.agricultura.model.ProductoQuimico;
import com.mango.agricultura.repository.ProductoQuimicoRepository;
import com.mango.agricultura.service.messaging.EventoEnvelope;
import com.mango.agricultura.service.messaging.OutboxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Control de inventario en unidad base.
 *
 * BR-P20: el stock se descuenta al crear el pedido y se devuelve al cancelar.
 * El cliente compra presentaciones enteras; el consumo real es
 * {@code cantidad × unidadesPorPresentacion} (factor null = 1).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StockService {

    private static final BigDecimal UNO = BigDecimal.ONE;
    private static final int ESCALA_STOCK = 3;

    private final ProductoQuimicoRepository productoRepository;
    private final OutboxService outboxService;

    /**
     * Descuenta el stock de una línea de pedido con la fila bloqueada.
     * Devuelve el snapshot del factor aplicado.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public BigDecimal descontar(Integer productoId, int cantidad) {
        return descontar(productoId, cantidad, null);
    }

    /**
     * Igual que {@link #descontar(Integer, int)} pero con el factor de la
     * presentación elegida por el cliente (saco 50 kg, frasco 250 ml...).
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public BigDecimal descontar(Integer productoId, int cantidad, BigDecimal factorSolicitado) {
        ProductoQuimico producto = productoRepository.findByIdForUpdate(productoId)
                .orElseThrow(() -> new BusinessException(
                        "El producto " + productoId + " no existe", HttpStatus.NOT_FOUND));

        if (!Boolean.TRUE.equals(producto.getActivo())) {
            throw new BusinessException("El producto '" + producto.getNombre()
                    + "' ya no está disponible en el catálogo", HttpStatus.CONFLICT);
        }

        BigDecimal factor = factorSolicitado != null
                ? validarFactor(producto, factorSolicitado)
                : factor(producto);
        BigDecimal consumo = factor.multiply(BigDecimal.valueOf(cantidad))
                .setScale(ESCALA_STOCK, RoundingMode.HALF_UP);

        BigDecimal stock = producto.getStock() == null ? BigDecimal.ZERO : producto.getStock();
        if (stock.compareTo(consumo) < 0) {
            throw new StockInsuficienteException(producto.getNombre(), cantidad,
                    stock.stripTrailingZeros().toPlainString(),
                    consumo.stripTrailingZeros().toPlainString(), producto.getUnidadMedida());
        }

        producto.setStock(stock.subtract(consumo).setScale(ESCALA_STOCK, RoundingMode.HALF_UP));
        productoRepository.save(producto);

        if (producto.getStock().compareTo(BigDecimal.TEN) <= 0) {
            publicarStockBajo(producto);
        }

        return factor;
    }

    /**
     * Devuelve al inventario el consumo de una línea.
     * La idempotencia la garantiza el flag {@code pedido.stockDevuelto},
     * que el llamador verifica dentro de la misma transacción.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void devolver(Integer productoId, int cantidad, BigDecimal factor) {
        ProductoQuimico producto = productoRepository.findByIdForUpdate(productoId)
                .orElseThrow(() -> new BusinessException(
                        "El producto " + productoId + " no existe", HttpStatus.NOT_FOUND));

        BigDecimal factorAplicado = factor != null ? factor : factor(producto);
        BigDecimal consumo = factorAplicado.multiply(BigDecimal.valueOf(cantidad))
                .setScale(ESCALA_STOCK, RoundingMode.HALF_UP);

        BigDecimal stock = producto.getStock() == null ? BigDecimal.ZERO : producto.getStock();
        producto.setStock(stock.add(consumo).setScale(ESCALA_STOCK, RoundingMode.HALF_UP));
        productoRepository.save(producto);
    }

    /** Factor efectivo de una presentación (null → 1). */
    public BigDecimal factor(ProductoQuimico producto) {
        if (producto.getUnidadesPorPresentacion() == null) {
            return UNO;
        }
        return validarFactor(producto, producto.getUnidadesPorPresentacion());
    }

    private BigDecimal validarFactor(ProductoQuimico producto, BigDecimal factor) {
        if (factor.compareTo(new BigDecimal("0.001")) < 0) {
            throw new BusinessException("El producto '" + producto.getNombre()
                    + "' tiene un factor de presentación inválido", HttpStatus.UNPROCESSABLE_ENTITY);
        }
        return factor;
    }

    /** Cantidad en unidad base de una línea. */
    public BigDecimal cantidadBase(int cantidad, BigDecimal factor) {
        BigDecimal factorAplicado = factor != null ? factor : UNO;
        return factorAplicado.multiply(BigDecimal.valueOf(cantidad))
                .setScale(ESCALA_STOCK, RoundingMode.HALF_UP);
    }

    private void publicarStockBajo(ProductoQuimico producto) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("productoId", producto.getId());
        payload.put("nombre", producto.getNombre());
        payload.put("stock", producto.getStock());
        payload.put("unidadMedida", producto.getUnidadMedida());

        outboxService.encolar("PRODUCTO", String.valueOf(producto.getId()),
                EventoEnvelope.Tipo.INVENTARIO_STOCK_BAJO, null, payload);

        log.warn("Stock bajo: {} ({}) queda en {} {}",
                producto.getNombre(), producto.getId(),
                producto.getStock(), producto.getUnidadMedida());
    }
}
