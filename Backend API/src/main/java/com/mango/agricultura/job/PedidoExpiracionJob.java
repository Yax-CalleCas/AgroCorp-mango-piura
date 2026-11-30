package com.mango.agricultura.job;

import com.mango.agricultura.mapper.PedidoMapper;
import com.mango.agricultura.model.Pedido;
import com.mango.agricultura.repository.PedidoRepository;
import com.mango.agricultura.service.impl.PedidoServiceImpl;
import com.mango.agricultura.service.payment.ContextoPeticion;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * BR-P21: cancela pedidos impagos vencidos y devuelve stock.
 *
 * La consulta usa PESSIMISTIC_WRITE y el flag {@code stockDevuelto} garantiza
 * la idempotencia incluso si el job se ejecuta dos veces.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PedidoExpiracionJob {

    private final PedidoRepository pedidoRepository;
    private final PedidoServiceImpl pedidoService;
    private final PedidoMapper pedidoMapper;

    @Scheduled(fixedDelayString = "${app.pedido.expiracion-job-ms:300000}")
    @Transactional
    public void cancelarImpagos() {
        List<Pedido> vencidos =
                pedidoRepository.findImpagosVencidosParaCancelar(LocalDateTime.now());

        for (Pedido pedido : vencidos) {
            try {
                pedidoService.cambiarEstado(pedido.getId(), "CANCELADO");
                log.info("Pedido {} cancelado por expiración (impago)", pedido.getId());
            } catch (Exception ex) {
                log.warn("No se pudo cancelar el pedido {} por expiración: {}",
                        pedido.getId(), ex.getMessage());
            }
        }
    }
}
