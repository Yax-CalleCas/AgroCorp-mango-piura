package com.mango.agricultura.service;

import com.mango.agricultura.config.AppProperties;
import com.mango.agricultura.dto.ImagenSubidaDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.model.ImagenArchivo;
import com.mango.agricultura.repository.ImagenArchivoRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * R3/R4: guarda imágenes y fichas técnicas PDF en la base de datos (tabla
 * {@code imagenes_archivo}) para que sobrevivan a reinicios/despliegues en
 * Render. Se sirven públicamente en {@code /img/{carpeta}/{archivo}}.
 *
 * <p>Seguridad:
 * <ul>
 *   <li>El tipo real se detecta por magic bytes, nunca por la extensión ni por
 *       el Content-Type que declara el navegador.</li>
 *   <li>SVG no se acepta como subida (puede contener scripts).</li>
 *   <li>Las imágenes incluidas en el classpath ({@code static/img}) y los
 *       archivos heredados del disco se siguen sirviendo como respaldo.</li>
 *   <li>Los PDF se descargan como adjunto ({@code Content-Disposition: attachment}).</li>
 * </ul>
 */
@Service
public class ImagenStorageService {

    /** Subcarpetas públicas permitidas. */
    public static final Set<String> CARPETAS_PERMITIDAS =
            Set.of("etapas", "productos", "variedades", "plagas", "documentos");

    public static final String PREFIJO_PUBLICO = "/img/";

    private static final String MENSAJE_FORMATO =
            "Formato no soportado. Usa JPG, PNG, WEBP o GIF (imágenes) o PDF para fichas técnicas.";

    private enum Tipo {
        JPEG("image/jpeg", ".jpg"),
        PNG("image/png", ".png"),
        WEBP("image/webp", ".webp"),
        GIF("image/gif", ".gif"),
        PDF("application/pdf", ".pdf");

        final String contentType;
        final String extension;

        Tipo(String contentType, String extension) {
            this.contentType = contentType;
            this.extension = extension;
        }
    }

    private static final Map<String, String> TIPOS_POR_EXTENSION = Map.of(
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png",
            "webp", "image/webp",
            "gif", "image/gif",
            "svg", "image/svg+xml",
            "pdf", "application/pdf");

    /** Archivo resuelto para servir por HTTP. */
    public record ArchivoDescargado(byte[] contenido, String contentType,
                                    String nombreArchivo, boolean esPdf, boolean esSvg) {
    }

    private final ImagenArchivoRepository archivoRepository;
    private final Path raiz;
    private final long maxBytes;

    public ImagenStorageService(AppProperties properties,
                                ImagenArchivoRepository archivoRepository) {
        this.archivoRepository = archivoRepository;
        this.raiz = Paths.get(properties.getImagenes().getDir()).toAbsolutePath().normalize();
        this.maxBytes = Math.max(1, properties.getImagenes().getMaxMb()) * 1024 * 1024;
    }

    /**
     * Valida (tamaño y magic bytes) y guarda el archivo en la base de datos.
     * Devuelve la ruta pública con un nombre único.
     */
    @Transactional
    public ImagenSubidaDto guardar(MultipartFile archivo, String carpeta) {
        String carpetaSegura = validarCarpeta(carpeta);

        if (archivo == null || archivo.isEmpty()) {
            throw new BusinessException("Selecciona un archivo de imagen.", HttpStatus.BAD_REQUEST);
        }
        if (archivo.getSize() > maxBytes) {
            throw new BusinessException(
                    "El archivo supera el máximo de " + (maxBytes / (1024 * 1024)) + " MB.",
                    HttpStatus.BAD_REQUEST);
        }

        byte[] bytes;
        try {
            bytes = archivo.getBytes();
        } catch (IOException ex) {
            throw new BusinessException("No se pudo leer el archivo enviado.",
                    HttpStatus.BAD_REQUEST);
        }
        if (bytes.length == 0) {
            throw new BusinessException("El archivo está vacío.", HttpStatus.BAD_REQUEST);
        }

        Tipo tipo = detectarTipo(bytes);
        boolean esDocumentos = "documentos".equals(carpetaSegura);
        if (esDocumentos) {
            if (tipo != Tipo.PDF) {
                throw new BusinessException(
                        "La carpeta documentos solo admite archivos PDF.", HttpStatus.BAD_REQUEST);
            }
        } else if (tipo == null) {
            throw new BusinessException(MENSAJE_FORMATO, HttpStatus.BAD_REQUEST);
        } else if (tipo == Tipo.PDF) {
            throw new BusinessException(
                    "Formato no soportado para imágenes. Usa JPG, PNG, WEBP o GIF.",
                    HttpStatus.BAD_REQUEST);
        }

        String nombreArchivo = UUID.randomUUID().toString().replace("-", "") + tipo.extension;
        ImagenArchivo entidad = ImagenArchivo.builder()
                .carpeta(carpetaSegura)
                .nombreArchivo(nombreArchivo)
                .contentType(tipo.contentType)
                .contenido(bytes)
                .tamanoBytes(bytes.length)
                .creadoEn(LocalDateTime.now())
                .build();
        archivoRepository.save(entidad);

        return ImagenSubidaDto.builder()
                .url(PREFIJO_PUBLICO + carpetaSegura + "/" + nombreArchivo)
                .nombre(archivo.getOriginalFilename())
                .bytes(bytes.length)
                .tipo(tipo.contentType)
                .build();
    }

    /**
     * Resuelve un archivo público: primero la base de datos, luego los recursos
     * del classpath ({@code static/img}) y por último archivos heredados del
     * disco. Rechaza rutas inválidas o intentos de traversal.
     */
    @Transactional(readOnly = true)
    public ArchivoDescargado cargar(String carpeta, String archivo) {
        String carpetaSegura = validarCarpeta(carpeta);
        String nombreSeguro = validarNombreArchivo(archivo);

        ImagenArchivo enBd = archivoRepository
                .findByCarpetaAndNombreArchivo(carpetaSegura, nombreSeguro)
                .orElse(null);
        if (enBd != null) {
            String ct = enBd.getContentType() != null
                    ? enBd.getContentType() : "application/octet-stream";
            return new ArchivoDescargado(enBd.getContenido(), ct, nombreSeguro,
                    "application/pdf".equalsIgnoreCase(ct), false);
        }

        // Respaldo 1: ilustraciones incluidas en el proyecto (classpath).
        ClassPathResource recurso = new ClassPathResource(
                "static/img/" + carpetaSegura + "/" + nombreSeguro);
        if (recurso.exists()) {
            try (InputStream in = recurso.getInputStream()) {
                return construirDesdeRespaldo(in.readAllBytes(), carpetaSegura, nombreSeguro);
            } catch (IOException ignored) {
                // continúa con el respaldo en disco
            }
        }

        // Respaldo 2: archivos heredados del almacenamiento en disco.
        Path enDisco = raiz.resolve(carpetaSegura).resolve(nombreSeguro).normalize();
        if (enDisco.startsWith(raiz) && Files.isRegularFile(enDisco)) {
            try {
                return construirDesdeRespaldo(Files.readAllBytes(enDisco), carpetaSegura, nombreSeguro);
            } catch (IOException ignored) {
                // cae al 404
            }
        }

        throw new BusinessException("Archivo no encontrado.", HttpStatus.NOT_FOUND, "ARCHIVO_NO_ENCONTRADO");
    }

    private ArchivoDescargado construirDesdeRespaldo(byte[] bytes, String carpeta, String archivo) {
        String extension = extensionDe(archivo);
        String contentType = TIPOS_POR_EXTENSION.getOrDefault(extension, "application/octet-stream");
        boolean esPdf = "application/pdf".equals(contentType);
        boolean esSvg = "image/svg+xml".equals(contentType);
        return new ArchivoDescargado(bytes, contentType, archivo, esPdf, esSvg);
    }

    /**
     * Borra un archivo previamente subido (BD) o heredado del disco. Ignora
     * rutas externas o con traversal.
     */
    @Transactional
    public void eliminar(String urlPublica) {
        if (!StringUtils.hasText(urlPublica) || !urlPublica.startsWith(PREFIJO_PUBLICO)) {
            return;
        }
        String relativa = urlPublica.substring(PREFIJO_PUBLICO.length());
        if (relativa.contains("..")) {
            return;
        }
        String[] partes = relativa.split("/");
        if (partes.length != 2) {
            return;
        }
        String carpeta;
        String archivo;
        try {
            carpeta = validarCarpeta(partes[0]);
            archivo = validarNombreArchivo(partes[1]);
        } catch (BusinessException ex) {
            return;
        }

        archivoRepository.findByCarpetaAndNombreArchivo(carpeta, archivo)
                .ifPresent(archivoRepository::delete);

        Path enDisco = raiz.resolve(carpeta).resolve(archivo).normalize();
        if (enDisco.startsWith(raiz)) {
            try {
                Files.deleteIfExists(enDisco);
            } catch (IOException ignored) {
                // Si no se puede borrar, el archivo queda huérfano pero no rompe la operación.
            }
        }
    }

    /** Ruta absoluta normalizada de la carpeta de subidas heredada. */
    public Path raiz() {
        return raiz;
    }

    private static Tipo detectarTipo(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8
                && (b[2] & 0xFF) == 0xFF) {
            return Tipo.JPEG;
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 0x50 && b[2] == 0x4E && b[3] == 0x47
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return Tipo.PNG;
        }
        if (b.length >= 6) {
            String cabecera = new String(b, 0, 6, StandardCharsets.US_ASCII);
            if ("GIF87a".equals(cabecera) || "GIF89a".equals(cabecera)) {
                return Tipo.GIF;
            }
        }
        if (b.length >= 12 && startsWith(b, 0, "RIFF") && startsWith(b, 8, "WEBP")) {
            return Tipo.WEBP;
        }
        if (b.length >= 5 && startsWith(b, 0, "%PDF-")) {
            return Tipo.PDF;
        }
        return null;
    }

    private static boolean startsWith(byte[] datos, int offset, String texto) {
        byte[] esperado = texto.getBytes(StandardCharsets.US_ASCII);
        if (datos.length < offset + esperado.length) {
            return false;
        }
        for (int i = 0; i < esperado.length; i++) {
            if (datos[offset + i] != esperado[i]) {
                return false;
            }
        }
        return true;
    }

    private static String validarCarpeta(String carpeta) {
        String valor = carpeta == null ? "" : carpeta.trim().toLowerCase(Locale.ROOT);
        if (!CARPETAS_PERMITIDAS.contains(valor)) {
            throw new BusinessException("Carpeta de imágenes no válida.", HttpStatus.BAD_REQUEST);
        }
        return valor;
    }

    private static String validarNombreArchivo(String archivo) {
        String valor = archivo == null ? "" : archivo.trim();
        if (valor.isEmpty() || valor.length() > 80
                || valor.contains("..") || valor.contains("/") || valor.contains("\\")
                || !valor.matches("[A-Za-z0-9._-]+")) {
            throw new BusinessException("Nombre de archivo no válido.", HttpStatus.BAD_REQUEST);
        }
        return valor;
    }

    private static String extensionDe(String archivo) {
        int punto = archivo.lastIndexOf('.');
        return punto >= 0 ? archivo.substring(punto + 1).toLowerCase(Locale.ROOT) : "";
    }
}
