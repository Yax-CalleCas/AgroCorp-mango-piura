package com.mango.agricultura.repository;

import com.mango.agricultura.model.PagoEvento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * La auditoría de pagos solo se inserta y se lee: no se actualiza ni borra
 * (lo impide también un trigger de base de datos).
 */
@Repository
public interface PagoEventoRepository extends JpaRepository<PagoEvento, Long> {

    List<PagoEvento> findByPagoIdOrderByCreadoEnAsc(Integer pagoId);
}
