package com.mango.agricultura.repository;

import com.mango.agricultura.model.IntentoLogin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface IntentoLoginRepository extends JpaRepository<IntentoLogin, Long> {

    /** BR-A10: fallos de una IP dentro de la ventana de conteo. */
    long countByIpAndExitoFalseAndCreadoEnAfter(String ip, LocalDateTime desde);

    /** Fallos ordenados para localizar el instante en que se alcanzó el umbral. */
    List<IntentoLogin> findByIpAndExitoFalseAndCreadoEnAfterOrderByCreadoEnAsc(
            String ip, LocalDateTime desde);

    /** BR-A16: registros creados desde una IP dentro de la ventana. */
    long countByIpAndCreadoEnAfter(String ip, LocalDateTime desde);

    long countByIpAndMotivoAndCreadoEnAfter(String ip, String motivo, LocalDateTime desde);

    long countByEmailHashAndExitoFalseAndCreadoEnAfter(String emailHash, LocalDateTime desde);
}
