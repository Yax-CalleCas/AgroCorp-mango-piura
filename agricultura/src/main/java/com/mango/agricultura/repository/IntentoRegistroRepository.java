package com.mango.agricultura.repository;

import com.mango.agricultura.model.IntentoRegistro;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface IntentoRegistroRepository extends JpaRepository<IntentoRegistro, Long> {

    /** H16: intentos de registro de una IP dentro de la ventana. */
    long countByIpAndCreadoEnAfter(String ip, LocalDateTime desde);
}
