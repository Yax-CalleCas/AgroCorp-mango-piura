package com.mango.agricultura.repository;

import com.mango.agricultura.model.PlagaEnfermedad;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlagaEnfermedadRepository extends JpaRepository<PlagaEnfermedad, Integer> {

    Optional<PlagaEnfermedad> findByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);

    List<PlagaEnfermedad> findByTipoIgnoreCase(String tipo);

    @Query("""
            SELECT p FROM PlagaEnfermedad p
            WHERE LOWER(p.nombre) LIKE :patron
               OR LOWER(p.sintomasDescripcion) LIKE :patron
            """)
    List<PlagaEnfermedad> buscarPorNombreOSintomas(@Param("patron") String patron);

    @Query("""
            SELECT DISTINCT p FROM PlagaEnfermedad p
            JOIN p.productos pr
            WHERE pr.id = :productoId
            """)
    List<PlagaEnfermedad> findByProductoId(@Param("productoId") Integer productoId);
}
