package com.mango.agricultura.repository;

import com.mango.agricultura.model.EtapaFenologica;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EtapaFenologicaRepository extends JpaRepository<EtapaFenologica, Integer> {

    List<EtapaFenologica> findByVariedadId(Integer variedadId);

    List<EtapaFenologica> findByFaseFisiologicaIgnoreCase(String faseFisiologica);

    List<EtapaFenologica> findByVariedadIdAndFaseFisiologicaIgnoreCase(Integer variedadId, String faseFisiologica);

    boolean existsByVariedadIdAndNombreEtapaIgnoreCase(Integer variedadId, String nombreEtapa);

    /** Etapa siguiente dentro del ciclo de una variedad, según el campo orden. */
    Optional<EtapaFenologica> findFirstByVariedadIdAndOrdenGreaterThanOrderByOrdenAsc(
            Integer variedadId, Integer orden);

    /**
     * Catálogo de etapas con variedad precargada. Los parámetros llegan
     * normalizados (fase en mayúsculas) para evitar funciones sobre nulos.
     */
    @Query("""
            SELECT e FROM EtapaFenologica e
            JOIN FETCH e.variedad
            WHERE (:variedadId IS NULL OR e.variedad.id = :variedadId)
              AND (:fase IS NULL OR UPPER(e.faseFisiologica) = :fase)
            ORDER BY e.variedad.nombre, e.orden, e.id
            """)
    List<EtapaFenologica> buscarConFiltros(@Param("variedadId") Integer variedadId,
                                           @Param("fase") String faseFisiologica);

    long countByVariedadId(Integer variedadId);
}
