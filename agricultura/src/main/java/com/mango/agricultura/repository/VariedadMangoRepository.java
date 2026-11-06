package com.mango.agricultura.repository;

import com.mango.agricultura.model.VariedadMango;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface VariedadMangoRepository extends JpaRepository<VariedadMango, Integer> {

    Optional<VariedadMango> findByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCase(String nombre);
}
