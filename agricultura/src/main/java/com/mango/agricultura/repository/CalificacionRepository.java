package com.mango.agricultura.repository;

import com.mango.agricultura.model.Calificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CalificacionRepository extends JpaRepository<Calificacion, Integer> {

    List<Calificacion> findByClienteId(Integer clienteId);

    Optional<Calificacion> findByPedidoId(Integer pedidoId);

    boolean existsByPedidoId(Integer pedidoId);

    /** Listado público de reseñas, de la más reciente a la más antigua. */
    @Query("""
            SELECT c FROM Calificacion c
            JOIN FETCH c.cliente
            WHERE (:puntuacion IS NULL OR c.puntuacion = :puntuacion)
            ORDER BY c.fechaCalificacion DESC
            """)
    List<Calificacion> findTodasConCliente(@Param("puntuacion") Integer puntuacion);

    @Query("SELECT AVG(c.puntuacion) FROM Calificacion c")
    Double promedioGeneral();

    @Query("SELECT AVG(c.puntuacion) FROM Calificacion c WHERE c.cliente.id = :clienteId")
    Double promedioPorCliente(@Param("clienteId") Integer clienteId);
}
