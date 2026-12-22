package com.mango.agricultura.service;

import com.mango.agricultura.config.AppProperties;
import com.mango.agricultura.dto.ImagenSubidaDto;
import com.mango.agricultura.exception.BusinessException;
import com.mango.agricultura.model.ImagenArchivo;
import com.mango.agricultura.repository.ImagenArchivoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * R3/R4: subida por magic bytes, sin SVG, PDF solo en {@code documentos},
 * almacenamiento en BD y borrado seguro.
 */
class ImagenStorageServiceTest {

    private static final byte[] PNG = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47,
            0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4};
    private static final byte[] JPEG = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1};
    private static final byte[] PDF = "%PDF-1.4 contenido".getBytes(StandardCharsets.US_ASCII);

    @TempDir
    Path tempDir;

    private final Map<String, ImagenArchivo> almacen = new HashMap<>();
    private ImagenStorageService servicio;

    @BeforeEach
    void setUp() {
        ImagenArchivoRepository repo = mock(ImagenArchivoRepository.class);
        when(repo.save(any(ImagenArchivo.class))).thenAnswer(inv -> {
            ImagenArchivo a = inv.getArgument(0);
            almacen.put(a.getCarpeta() + "/" + a.getNombreArchivo(), a);
            return a;
        });
        when(repo.findByCarpetaAndNombreArchivo(anyString(), anyString()))
                .thenAnswer(inv -> Optional.ofNullable(
                        almacen.get(inv.getArgument(0) + "/" + inv.getArgument(1))));
        doAnswer(inv -> {
            ImagenArchivo a = inv.getArgument(0);
            almacen.remove(a.getCarpeta() + "/" + a.getNombreArchivo());
            return null;
        }).when(repo).delete(any(ImagenArchivo.class));

        AppProperties props = new AppProperties();
        props.getImagenes().setDir(tempDir.toString());
        props.getImagenes().setMaxMb(1);
        servicio = new ImagenStorageService(props, repo);
    }

    @Test
    @DisplayName("Guarda un PNG real (magic bytes) en la BD y devuelve su URL")
    void guardaImagenValida() {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "etapa.png", "image/png", PNG);

        ImagenSubidaDto dto = servicio.guardar(archivo, "etapas");

        assertThat(dto.getUrl()).startsWith("/img/etapas/").endsWith(".png");
        assertThat(dto.getTipo()).isEqualTo("image/png");
        assertThat(almacen).hasSize(1);

        var cargado = servicio.cargar("etapas", dto.getUrl().substring("/img/etapas/".length()));
        assertThat(cargado.contenido()).isEqualTo(PNG);
        assertThat(cargado.contentType()).isEqualTo("image/png");
    }

    @Test
    @DisplayName("Rechaza un archivo que dice ser imagen pero no tiene magic bytes válidos")
    void rechazaContenidoFalso() {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "etapa.png", "image/png", "contenido".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> servicio.guardar(archivo, "etapas"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Formato no soportado");
    }

    @Test
    @DisplayName("Rechaza SVG aunque el navegador diga image/svg+xml")
    void rechazaSvg() {
        MockMultipartFile archivo = new MockMultipartFile("archivo", "x.svg", "image/svg+xml",
                "<svg xmlns='http://www.w3.org/2000/svg'><script>alert(1)</script></svg>"
                        .getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> servicio.guardar(archivo, "etapas"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Formato no soportado");
    }

    @Test
    @DisplayName("Rechaza PDF en carpeta de imágenes y lo acepta en documentos")
    void pdfSoloEnDocumentos() {
        MockMultipartFile pdf = new MockMultipartFile("archivo", "ficha.pdf", "application/pdf", PDF);

        assertThatThrownBy(() -> servicio.guardar(pdf, "etapas"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Formato no soportado");

        ImagenSubidaDto dto = servicio.guardar(pdf, "documentos");
        assertThat(dto.getUrl()).startsWith("/img/documentos/").endsWith(".pdf");
        assertThat(dto.getTipo()).isEqualTo("application/pdf");

        var cargado = servicio.cargar("documentos", dto.getUrl().substring("/img/documentos/".length()));
        assertThat(cargado.esPdf()).isTrue();
    }

    @Test
    @DisplayName("Rechaza archivos que superan el máximo configurado")
    void rechazaArchivoGrande() {
        byte[] grande = new byte[2 * 1024 * 1024];
        grande[0] = JPEG[0];
        grande[1] = JPEG[1];
        grande[2] = JPEG[2];
        MockMultipartFile archivo = new MockMultipartFile("archivo", "foto.jpg", "image/jpeg", grande);

        assertThatThrownBy(() -> servicio.guardar(archivo, "etapas"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("supera el máximo");
    }

    @Test
    @DisplayName("Rechaza carpetas fuera de la lista permitida y rutas con traversal")
    void rechazaCarpetaYTraversal() {
        MockMultipartFile archivo = new MockMultipartFile("archivo", "foto.jpg", "image/jpeg", JPEG);

        assertThatThrownBy(() -> servicio.guardar(archivo, "../secretos"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Carpeta de imágenes no válida");

        assertThatThrownBy(() -> servicio.cargar("etapas", "../secretos.txt"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Sirve respaldo del classpath (imágenes del proyecto) y borra solo archivos gestionados")
    void respaldoClasspathYBorradoSeguro() {
        // Se usa un recurso que sí está versionado en static/img (productos solo
        // tiene insumo-generico.svg, y un SVG no serviría para validar image/jpeg).
        var respaldo = servicio.cargar("variedades", "kent.jpg");
        assertThat(respaldo.contenido()).isNotEmpty();
        assertThat(respaldo.contentType()).isEqualTo("image/jpeg");

        MockMultipartFile archivo = new MockMultipartFile("archivo", "foto.jpg", "image/jpeg", JPEG);
        ImagenSubidaDto dto = servicio.guardar(archivo, "productos");
        assertThat(almacen).hasSize(1);

        servicio.eliminar(dto.getUrl());
        assertThat(almacen).isEmpty();

        // Rutas externas o con retroceso se ignoran sin lanzar error.
        servicio.eliminar("/img/../../pom.xml");
        servicio.eliminar("https://cdn.ejemplo.com/foto.jpg");
        servicio.eliminar(null);
    }
}
