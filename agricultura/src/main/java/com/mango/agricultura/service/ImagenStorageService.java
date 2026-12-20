package com.mango.agricultura.service;

import com.mango.agricultura.config.AppProperties;
import com.mango.agricultura.dto.ImagenSubidaDto;
import com.mango.agricultura.exception.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Guarda las imágenes que el administrador sube desde su equipo.
 *
 * <p>Los archivos se escriben en la carpeta configurada en
 * {@code app.imagenes.dir} (por defecto {@code uploads/}) y se sirven como
 * recursos estáticos en {@code /img/**}. Así una etapa puede reemplazar su
 * ilustración sin tocar el código ni volver a desplegar la aplicación.
 */
@Service
public class ImagenStorageService {

    /** Subcarpetas públicas permitidas para evitar escrituras arbitrarias. */
    public static final Set<String> CARPETAS_PERMITIDAS =
            Set.of("etapas", "productos", "variedades", "plagas");

    /** Prefijo público bajo el que WebConfig expone la carpeta de subidas. */
    public static final String PREFIJO_PUBLICO = "/img/";

    private static final Map<String, String> EXTENSIONES = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif",
            "image/svg+xml", ".svg");

    private final Path raiz;
    private final long maxBytes;

    public ImagenStorageService(AppProperties properties) {
        this.raiz = Paths.get(properties.getImagenes().getDir()).toAbsolutePath().normalize();
        this.maxBytes = Math.max(1, properties.getImagenes().getMaxMb()) * 1024 * 1024;
    }

    /**
     * Valida y guarda el archivo. Devuelve la ruta pública con un nombre único
     * para que el navegador no muestre una imagen vieja en caché.
     */
    public ImagenSubidaDto guardar(MultipartFile archivo, String carpeta) {
        String carpetaSegura = validarCarpeta(carpeta);

        if (archivo == null || archivo.isEmpty()) {
            throw new BusinessException("Selecciona un archivo de imagen.", HttpStatus.BAD_REQUEST);
        }
        if (archivo.getSize() > maxBytes) {
            throw new BusinessException(
                    "La imagen supera el máximo de " + (maxBytes / (1024 * 1024)) + " MB.",
                    HttpStatus.BAD_REQUEST);
        }

        String tipo = archivo.getContentType() == null
                ? ""
                : archivo.getContentType().toLowerCase(Locale.ROOT);
        String extension = EXTENSIONES.get(tipo);
        if (extension == null) {
            throw new BusinessException(
                    "Formato no soportado. Usa JPG, PNG, WEBP, GIF o SVG.",
                    HttpStatus.BAD_REQUEST);
        }

        String nombreArchivo = UUID.randomUUID().toString().replace("-", "") + extension;
        Path destino = resolverSeguro(carpetaSegura, nombreArchivo);

        try {
            Files.createDirectories(destino.getParent());
            try (InputStream entrada = archivo.getInputStream()) {
                Files.copy(entrada, destino, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new BusinessException("No se pudo guardar la imagen en el servidor.",
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }

        return ImagenSubidaDto.builder()
                .url(PREFIJO_PUBLICO + carpetaSegura + "/" + nombreArchivo)
                .nombre(archivo.getOriginalFilename())
                .bytes(archivo.getSize())
                .tipo(tipo)
                .build();
    }

    /**
     * Borra una imagen previamente subida. Ignora rutas externas o fuera de la
     * carpeta gestionada, de modo que quitar una URL de un registro nunca borre
     * archivos del propio proyecto.
     */
    public void eliminar(String urlPublica) {
        if (!StringUtils.hasText(urlPublica) || !urlPublica.startsWith(PREFIJO_PUBLICO)) {
            return;
        }
        String relativa = urlPublica.substring(PREFIJO_PUBLICO.length());
        if (relativa.contains("..")) {
            return;
        }
        Path destino = raiz.resolve(relativa).normalize();
        if (!destino.startsWith(raiz)) {
            return;
        }
        try {
            Files.deleteIfExists(destino);
        } catch (IOException ignored) {
            // Si no se puede borrar, la imagen queda huérfana pero no rompe la operación.
        }
    }

    /** Ruta absoluta normalizada de la carpeta de subidas. */
    public Path raiz() {
        return raiz;
    }

    private static String validarCarpeta(String carpeta) {
        String valor = carpeta == null ? "" : carpeta.trim().toLowerCase(Locale.ROOT);
        if (!CARPETAS_PERMITIDAS.contains(valor)) {
            throw new BusinessException("Carpeta de imágenes no válida.", HttpStatus.BAD_REQUEST);
        }
        return valor;
    }

    private Path resolverSeguro(String carpeta, String nombreArchivo) {
        Path destino = raiz.resolve(carpeta).resolve(nombreArchivo).normalize();
        if (!destino.startsWith(raiz)) {
            throw new BusinessException("Ruta de imagen no válida.", HttpStatus.BAD_REQUEST);
        }
        return destino;
    }
}
