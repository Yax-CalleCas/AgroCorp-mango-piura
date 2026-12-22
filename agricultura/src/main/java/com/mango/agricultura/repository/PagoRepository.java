package com.mango.agricultura.repository;

import com.mango.agricultura.model.Pago;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PagoRepository extends JpaRepository<Pago, Integer> {

    /** Historial completo de intentos del pedido, del más reciente al más antiguo. */
    List<Pago> findByPedidoIdOrderByIdDesc(Integer pedidoId);

    /** N6/N2: true si el pedido tiene un pago esperando revisión humana. */
    default boolean tienePagoEnVerificacion(Integer pedidoId) {
        return findActivoPorPedido(pedidoId)
                .map(p -> com.mango.agricultura.model.EstadoPago.EN_VERIFICACION
                        .equalsIgnoreCase(p.getEstadoPago()))
                .orElse(false);
    }

    /**
     * BR-P05: el pago activo (PENDIENTE / EN_VERIFICACION / COMPLETADO).
     * El índice único parcial de base de datos garantiza que haya como máximo uno.
     */
    @Query("""
            SELECT p FROM Pago p
            WHERE p.pedido.id = :pedidoId
              AND UPPER(p.estadoPago) IN ('PENDIENTE', 'EN_VERIFICACION', 'COMPLETADO')
            ORDER BY p.id DESC
            """)
    Optional<Pago> findActivoPorPedido(@Param("pedidoId") Integer pedidoId);

    Optional<Pago> findFirstByPedidoIdOrderByIdDesc(Integer pedidoId);

    Optional<Pago> findByReferenciaQr(String referenciaQr);

    Optional<Pago> findByCodigoOperacionIgnoreCase(String codigoOperacion);

    boolean existsByCodigoOperacionIgnoreCase(String codigoOperacion);

    boolean existsByPedidoId(Integer pedidoId);

    /**
     * BR-P16: bloqueo pesimista del pago para confirmaciones concurrentes.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Pago p WHERE p.id = :id")
    Optional<Pago> findByIdForUpdate(@Param("id") Integer id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM Pago p
            WHERE p.pedido.id = :pedidoId
              AND UPPER(p.estadoPago) IN ('PENDIENTE', 'EN_VERIFICACION', 'COMPLETADO')
            ORDER BY p.id DESC
            """)
    Optional<Pago> findActivoPorPedidoForUpdate(@Param("pedidoId") Integer pedidoId);

    /**
     * N2/N3: solo expiran pagos PENDIENTE de TRANSFERENCIA_QR cuyo QR venció.
     * Un pago EN_VERIFICACION (el cliente ya declaró la transferencia) queda en
     * la cola de conciliación hasta que un humano lo apruebe o rechace; un pago
     * de caja (PAGO_EN_TIENDA) no expira por QR: su vigencia es la del pedido.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM Pago p
            WHERE UPPER(p.estadoPago) = 'PENDIENTE'
              AND UPPER(p.metodoPago) = 'TRANSFERENCIA_QR'
              AND p.qrExpiraEn < :ahora
            ORDER BY p.qrExpiraEn
            """)
    List<Pago> findVencidosParaExpirar(@Param("ahora") LocalDateTime ahora);

    /**
     * S4/F1: cola de caja para ADMIN/CAJERO. Pagos PENDIENTE de tienda de
     * pedidos PENDIENTE (los que el cajero puede cobrar).
     */
    @Query("""
            SELECT p FROM Pago p
            JOIN FETCH p.pedido pe
            JOIN FETCH pe.cliente
            WHERE UPPER(p.estadoPago) = 'PENDIENTE'
              AND UPPER(p.metodoPago) = 'PAGO_EN_TIENDA'
              AND UPPER(pe.estadoPedido) = 'PENDIENTE'
            ORDER BY p.fechaPago ASC, p.id ASC
            """)
    List<Pago> findPendientesCaja();

    /** Cola de conciliación del panel admin. */
    @Query("""
            SELECT p FROM Pago p
            JOIN FETCH p.pedido pe
            JOIN FETCH pe.cliente
            WHERE (:estado IS NULL OR UPPER(p.estadoPago) = :estado)
            ORDER BY p.fechaPago DESC
            """)
    List<Pago> buscarParaAdmin(@Param("estado") String estado);

    @Query("""
            SELECT p FROM Pago p
            JOIN FETCH p.pedido pe
            JOIN FETCH pe.cliente
            WHERE p.id = :id
            """)
    Optional<Pago> findByIdConPedido(@Param("id") Integer id);

    long countByEstadoPagoIgnoreCase(String estadoPago);
}
