package com.mango.agricultura.repository;

import com.mango.agricultura.model.OutboxEvento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OutboxEventoRepository extends JpaRepository<OutboxEvento, Long> {

    /**
     * BR-M09: el relay toma un lote con FOR UPDATE SKIP LOCKED. En un cluster,
     * dos instancias nunca publican la misma fila.
     *
     * El bloqueo se declara en el propio SQL: @Lock no es válido para
     * consultas nativas.
     */
    @Query(value = """
            SELECT * FROM outbox_evento
            WHERE estado = 'PENDIENTE'
              AND disponible_en <= :ahora
            ORDER BY disponible_en
            LIMIT :limite
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxEvento> findPendientesParaPublicar(@Param("ahora") LocalDateTime ahora,
                                                  @Param("limite") int limite);

    long countByEstado(String estado);

    /** Reproceso manual desde administración. */
    @Modifying
    @Query("""
            UPDATE OutboxEvento o
            SET o.estado = 'PENDIENTE', o.intentos = 0, o.disponibleEn = :ahora
            WHERE o.estado = 'FALLIDO'
            """)
    int rehabilitarFallidos(@Param("ahora") LocalDateTime ahora);
}
