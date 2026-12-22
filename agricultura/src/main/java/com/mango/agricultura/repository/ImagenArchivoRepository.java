package com.mango.agricultura.repository;

import com.mango.agricultura.model.ImagenArchivo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ImagenArchivoRepository extends JpaRepository<ImagenArchivo, Integer> {

    Optional<ImagenArchivo> findByCarpetaAndNombreArchivo(String carpeta, String nombreArchivo);

    boolean existsByCarpetaAndNombreArchivo(String carpeta, String nombreArchivo);
}
