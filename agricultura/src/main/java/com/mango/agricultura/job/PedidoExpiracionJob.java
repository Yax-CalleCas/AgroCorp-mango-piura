package com.mango.agricultura.job;

import com.mango.agricultura.dto.PedidoDto;
import com.mango.agricultura.repository.PedidoRepository;
import com.mango.agricultura.service.PedidoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * BR-P21: cancela pedidos impagos vencidos y devuelve stock.
 *
 * <p>N1: el job no tiene usuario autenticado, así que no puede llamar a
 * {@code cambiarEstado}. Consulta solo los IDs candidatos (sin transacción
 * exterior) y delega cada pedido a {@code PedidoService.cancelarPorSistema},
 * que corre en su propia transacción REQUIRES_NEW. Así un fallo en un pedido
 * no marca el lote como rollback-only ni bloquea a los demás.
 *
 * <p>N2: la consulta excluye los pedidos con un pago EN_VERIFICACION.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PedidoExpiracionJob {

    private final PedidoRepository pedidoRepository;
    private final PedidoService pedidoService;

    @Scheduled(fixedDelayString = "${app.pedido.expiracion-job-ms:300000}")
    public void cancelarImpagos() {
        List<Integer> ids = pedidoRepository.findIdsImpagosVencidosParaCancelar(LocalDateTime.now());

        for (Integer id : ids) {
            try {
                PedidoDto cancelado = pedidoService.cancelarPorSistema(id);
                if (cancelado != null) {
                    log.info("Pedido {} cancelado por expiración (impago)", id);
                }
            } catch (Exception ex) {
                log.warn("No se pudo cancelar el pedido {} por expiración: {}", id, ex.getMessage());
            }
        }
    }
}
