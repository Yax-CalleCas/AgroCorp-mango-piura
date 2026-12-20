package com.mango.agricultura.controller;

import com.mango.agricultura.dto.ImagenSubidaDto;
import com.mango.agricultura.service.ImagenStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Subida de imágenes desde el equipo del administrador.
 *
 * <p>El panel envía el archivo, recibe una ruta pública
 * ({@code /img/etapas/<uuid>.jpg}) y la guarda en el registro correspondiente.
 * Las carpetas permitidas están limitadas en {@link ImagenStorageService}.
 */
@RestController
@RequestMapping("/api/imagenes")
@RequiredArgsConstructor
public class ImagenController {

    private final ImagenStorageService imagenStorage;

    @PostMapping(value = "/{carpeta}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImagenSubidaDto> subir(@PathVariable String carpeta,
                                                 @RequestParam("archivo") MultipartFile archivo) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(imagenStorage.guardar(archivo, carpeta));
    }
}
