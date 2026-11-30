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
     * BR-P07 / job: pagos activos cuyo QR venció.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p FROM Pago p
            WHERE UPPER(p.estadoPago) IN ('PENDIENTE', 'EN_VERIFICACION')
              AND p.qrExpiraEn < :ahora
            ORDER BY p.qrExpiraEn
            """)
    List<Pago> findVencidosParaExpirar(@Param("ahora") LocalDateTime ahora);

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
