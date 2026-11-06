package com.mango.agricultura.repository;

import com.mango.agricultura.model.MensajeProcesado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MensajeProcesadoRepository
        extends JpaRepository<MensajeProcesado, MensajeProcesado.Clave> {

    boolean existsByMensajeIdAndConsumidor(String mensajeId, String consumidor);
}
