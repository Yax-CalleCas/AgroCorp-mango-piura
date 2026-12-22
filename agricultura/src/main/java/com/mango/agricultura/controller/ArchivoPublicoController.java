package com.mango.agricultura.controller;

import com.mango.agricultura.service.ImagenStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/**
 * R3/R4: sirve imágenes y PDF almacenados en la base de datos (y el respaldo
 * del classpath/disco) con cabeceras seguras.
 *
 * <ul>
 *   <li>{@code X-Content-Type-Options: nosniff} siempre.</li>
 *   <li>CSP restrictiva; para SVG del proyecto se añade {@code sandbox}.</li>
 *   <li>PDF como {@code attachment} (nunca se renderiza inline en el dominio).</li>
 * </ul>
 */
@RestController
@RequiredArgsConstructor
public class ArchivoPublicoController {

    private final ImagenStorageService imagenStorage;

    @GetMapping("/img/{carpeta}/{archivo}")
    public ResponseEntity<byte[]> servir(@PathVariable String carpeta,
                                         @PathVariable String archivo) {
        ImagenStorageService.ArchivoDescargado contenido = imagenStorage.cargar(carpeta, archivo);

        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(contenido.contentType());
        } catch (Exception ex) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(mediaType);
        headers.set("X-Content-Type-Options", "nosniff");
        if (contenido.esSvg()) {
            headers.set("Content-Security-Policy",
                    "default-src 'none'; style-src 'unsafe-inline'; sandbox");
            headers.setContentDisposition(ContentDisposition.inline()
                    .filename(contenido.nombreArchivo()).build());
        } else if (contenido.esPdf()) {
            // R4: los PDF nunca se sirven inline para evitar XSS/clickjacking.
            headers.set("Content-Security-Policy", "default-src 'none'; sandbox");
            headers.setContentDisposition(ContentDisposition.attachment()
                    .filename(contenido.nombreArchivo()).build());
        } else {
            headers.set("Content-Security-Policy", "default-src 'none'");
            headers.setContentDisposition(ContentDisposition.inline()
                    .filename(contenido.nombreArchivo()).build());
        }
        headers.setCacheControl(contenido.esPdf()
                ? CacheControl.noStore()
                : CacheControl.maxAge(Duration.ofHours(1)).cachePublic());

        return new ResponseEntity<>(contenido.contenido(), headers, HttpStatus.OK);
    }
}
