package com.mango.agricultura.repository;

import com.mango.agricultura.model.ProductoQuimico;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductoQuimicoRepository extends JpaRepository<ProductoQuimico, Integer> {

    /**
     * Filtro combinable del catálogo. Los parámetros llegan normalizados desde el
     * servicio para que PostgreSQL pueda tipar los nulos sin ambigüedad.
     * Solo devuelve productos activos (borrado lógico).
     */
    @Query("""
            SELECT DISTINCT p FROM ProductoQuimico p
            LEFT JOIN p.plagas pl
            LEFT JOIN p.etapas et
            WHERE p.activo = true
              AND (:patronNombre IS NULL OR LOWER(p.nombre) LIKE :patronNombre)
              AND (:categoria IS NULL OR UPPER(p.categoria) = :categoria)
              AND (:tipo IS NULL OR UPPER(p.tipo) = :tipo)
              AND (:plagaId IS NULL OR pl.id = :plagaId)
              AND (:etapaId IS NULL OR et.id = :etapaId)
              AND (:fase IS NULL OR UPPER(p.etapaFisiologicaIdeal) = :fase)
              AND (:tipoAplicacion IS NULL OR UPPER(p.tipoAplicacion) = :tipoAplicacion)
              AND (:soloConStock = FALSE OR p.stock > 0)
            ORDER BY p.nombre
            """)
    List<ProductoQuimico> buscarConFiltros(@Param("patronNombre") String patronNombre,
                                           @Param("categoria") String categoria,
                                           @Param("tipo") String tipo,
                                           @Param("plagaId") Integer plagaId,
                                           @Param("etapaId") Integer etapaId,
                                           @Param("fase") String fase,
                                           @Param("tipoAplicacion") String tipoAplicacion,
                                           @Param("soloConStock") boolean soloConStock);

    /** Productos activos que combaten una plaga concreta (usado por el chatbot). */
    @Query("""
            SELECT DISTINCT p FROM ProductoQuimico p
            JOIN p.plagas pl
            WHERE pl.id = :plagaId AND p.activo = true
            ORDER BY p.nombre
            """)
    List<ProductoQuimico> findByPlagaId(@Param("plagaId") Integer plagaId);

    /** Productos activos recomendados para una etapa fenológica concreta. */
    @Query("""
            SELECT DISTINCT p FROM ProductoQuimico p
            JOIN p.etapas et
            WHERE et.id = :etapaId AND p.activo = true
            ORDER BY p.nombre
            """)
    List<ProductoQuimico> findByEtapaId(@Param("etapaId") Integer etapaId);

    /**
     * Bloquea la fila durante la transacción de pedido para evitar sobreventa.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM ProductoQuimico p WHERE p.id = :id")
    Optional<ProductoQuimico> findByIdForUpdate(@Param("id") Integer id);

    /** Producto con sus presentaciones precargadas (evita LazyInitialization fuera de sesión). */
    @Query("""
            SELECT DISTINCT p FROM ProductoQuimico p
            LEFT JOIN FETCH p.presentaciones
            WHERE p.id = :id
            """)
    Optional<ProductoQuimico> findByIdConPresentaciones(@Param("id") Integer id);

    @Query("SELECT p FROM ProductoQuimico p WHERE p.activo = true AND p.stock <= :stock")
    List<ProductoQuimico> findByStockLessThanEqual(@Param("stock") BigDecimal stock);

    boolean existsByNombreIgnoreCase(String nombre);

    @Query("SELECT p FROM ProductoQuimico p WHERE p.activo = true ORDER BY p.nombre")
    List<ProductoQuimico> findActivos();

    Optional<ProductoQuimico> findFirstByNombreIgnoreCase(String nombre);
}
