package com.mango.agricultura.repository;

import com.mango.agricultura.model.Usuario;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    Optional<Usuario> findByEmailIgnoreCaseAndActivoTrue(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<Usuario> findByRolNombreIgnoreCase(String rol);

    /** Carga el usuario con su rol en una sola consulta al autenticar. */
    @Query("SELECT u FROM Usuario u JOIN FETCH u.rol WHERE LOWER(u.email) = LOWER(:email)")
    Optional<Usuario> findByEmailWithRol(@Param("email") String email);

    /**
     * BR-A09: lectura con bloqueo pesimista para que el conteo de intentos sea
     * atómico bajo concurrencia. Dos hilos no pueden leer el mismo contador.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u JOIN FETCH u.rol WHERE LOWER(u.email) = LOWER(:email)")
    Optional<Usuario> findByEmailForUpdate(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u JOIN FETCH u.rol WHERE u.id = :id")
    Optional<Usuario> findByIdForUpdate(@Param("id") Integer id);

    /** Listado de usuarios con rol para el panel de administración. */
    @Query("""
            SELECT u FROM Usuario u
            JOIN FETCH u.rol
            WHERE (:rol IS NULL OR UPPER(u.rol.nombre) = :rol)
              AND (:activo IS NULL OR u.activo = :activo)
            ORDER BY u.nombre
            """)
    List<Usuario> buscarParaAdmin(@Param("rol") String rol, @Param("activo") Boolean activo);

    /** Cuentas actualmente bloqueadas, para la vista de administración. */
    @Query("""
            SELECT u FROM Usuario u
            JOIN FETCH u.rol
            WHERE u.bloqueadoHasta IS NOT NULL
            ORDER BY u.bloqueadoHasta DESC
            """)
    List<Usuario> findBloqueados();

    long countByRolNombreIgnoreCase(String rol);
}
