package com.mango.agricultura.repository;

import com.mango.agricultura.model.Pedido;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    List<Pedido> findByClienteIdOrderByFechaCreacionDesc(Integer clienteId);

    List<Pedido> findByEstadoPedidoIgnoreCase(String estadoPedido);

    /** Pedido con cliente y detalles precargados para el detalle. */
    @Query("""
            SELECT DISTINCT p FROM Pedido p
            JOIN FETCH p.cliente
            LEFT JOIN FETCH p.detalles d
            LEFT JOIN FETCH d.producto
            WHERE p.id = :id
            """)
    Optional<Pedido> findByIdConDetalles(@Param("id") Integer id);

    /** Pedido con historial de pagos precargado. */
    @Query("""
            SELECT DISTINCT p FROM Pedido p
            JOIN FETCH p.cliente
            LEFT JOIN FETCH p.detalles d
            LEFT JOIN FETCH d.producto
            LEFT JOIN FETCH p.pagos
            WHERE p.id = :id
            """)
    Optional<Pedido> findByIdConPagos(@Param("id") Integer id);

    /**
     * BR-P16: bloqueo pesimista del pedido. Toda decisión de pago se toma con
     * esta fila bloqueada para que dos confirmaciones concurrentes no creen
     * dos pagos COMPLETADOS.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pedido p WHERE p.id = :id")
    Optional<Pedido> findByIdForUpdate(@Param("id") Integer id);

    /** Pedidos de un cliente con detalles precargados. */
    @Query("""
            SELECT DISTINCT p FROM Pedido p
            JOIN FETCH p.cliente
            LEFT JOIN FETCH p.detalles d
            LEFT JOIN FETCH d.producto
            WHERE p.cliente.id = :clienteId
            ORDER BY p.fechaCreacion DESC
            """)
    List<Pedido> findByClienteIdConDetalles(@Param("clienteId") Integer clienteId);

    /** Listado global para administración. */
    @Query("""
            SELECT DISTINCT p FROM Pedido p
            JOIN FETCH p.cliente
            LEFT JOIN FETCH p.detalles d
            LEFT JOIN FETCH d.producto
            ORDER BY p.fechaCreacion DESC
            """)
    List<Pedido> findAllConDetalles();

    boolean existsByIdAndClienteId(Integer id, Integer clienteId);

    boolean existsByClienteIdAndEstadoPedidoIgnoreCase(Integer clienteId, String estadoPedido);

    /**
     * BR-P23: solo suma como venta el pedido que tiene al menos un pago
     * COMPLETADO (o REEMBOLSADO por cancelación posterior) y cuyo estado no es
     * PENDIENTE, RECHAZADO, EXPIRADO ni CANCELADO.
     */
    @Query("""
            SELECT COALESCE(SUM(p.total), 0) FROM Pedido p
            WHERE UPPER(p.estadoPedido) IN ('PAGADO', 'EN_PROCESO', 'ENVIADO', 'ENTREGADO')
              AND EXISTS (
                  SELECT 1 FROM Pago pg
                  WHERE pg.pedido = p
                    AND UPPER(pg.estadoPago) IN ('COMPLETADO', 'REEMBOLSADO')
              )
            """)
    BigDecimal sumarVentas();

    long countByEstadoPedidoIgnoreCase(String estadoPedido);

    /** Conteo agrupado por estado para el dashboard. */
    @Query("""
            SELECT p.estadoPedido, COUNT(p) FROM Pedido p
            GROUP BY p.estadoPedido
            """)
    List<Object[]> contarPorEstado();

    /**
     * N1/N2: IDs de pedidos impagos vencidos que el job puede cancelar.
     * Se excluyen los pedidos con un pago EN_VERIFICACION (el cliente ya
     * declaró la transferencia y espera revisión humana). La consulta no
     * bloquea filas: cada pedido se procesa después en su propia transacción
     * con {@code PedidoService.cancelarPorSistema(id)}.
     */
    @Query("""
            SELECT p.id FROM Pedido p
            WHERE UPPER(p.estadoPedido) = 'PENDIENTE'
              AND p.expiraEn IS NOT NULL
              AND p.expiraEn < :ahora
              AND p.stockDevuelto = false
              AND NOT EXISTS (
                  SELECT 1 FROM Pago pg
                  WHERE pg.pedido = p
                    AND UPPER(pg.estadoPago) = 'EN_VERIFICACION'
              )
            ORDER BY p.expiraEn
            """)
    List<Integer> findIdsImpagosVencidosParaCancelar(@Param("ahora") LocalDateTime ahora);

    long countByClienteIdAndEstadoPedidoIgnoreCase(Integer clienteId, String estadoPedido);

    /** Pedidos pagados/en curso que pueden cancelarse con reembolso. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pedido p WHERE p.id = :id")
    Optional<Pedido> findByIdForUpdateConReembolso(@Param("id") Integer id);
}
