package com.mango.agricultura.repository;

import com.mango.agricultura.model.HistorialChat;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HistorialChatRepository extends JpaRepository<HistorialChat, Integer> {

    List<HistorialChat> findByClienteIdOrderByFechaConsultaDesc(Integer clienteId);

    @Query("""
            SELECT h FROM HistorialChat h
            WHERE h.cliente.id = :clienteId
            ORDER BY h.fechaConsulta DESC
            """)
    List<HistorialChat> findUltimosPorCliente(@Param("clienteId") Integer clienteId, Pageable pageable);
}
