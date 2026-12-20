package com.mango.agricultura.service;

import com.mango.agricultura.config.AppProperties;
import com.mango.agricultura.dto.ImagenSubidaDto;
import com.mango.agricultura.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Subida de imágenes del panel: validación de tipo/tamaño, carpeta segura,
 * nombre único y borrado de archivos huerfanos.
 */
class ImagenStorageServiceTest {

    @TempDir
    Path tempDir;

    private ImagenStorageService servicio;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getImagenes().setDir(tempDir.toString());
        props.getImagenes().setMaxMb(1);
        servicio = new ImagenStorageService(props);
    }

    @Test
    @DisplayName("Guarda una imagen válida en la carpeta pública y devuelve su URL")
    void guardaImagenValida() throws IOException {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "etapa.png", "image/png", "contenido".getBytes(StandardCharsets.UTF_8));

        ImagenSubidaDto dto = servicio.guardar(archivo, "etapas");

        assertThat(dto.getUrl()).startsWith("/img/etapas/").endsWith(".png");
        assertThat(dto.getBytes()).isEqualTo(archivo.getSize());
        assertThat(dto.getTipo()).isEqualTo("image/png");

        Path guardado = tempDir.resolve(dto.getUrl().substring("/img/".length()));
        assertThat(guardado).exists();
        assertThat(Files.readString(guardado)).isEqualTo("contenido");
    }

    @Test
    @DisplayName("Rechaza formatos que no son imagen")
    void rechazaFormatoInvalido() {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "notas.pdf", "application/pdf", new byte[]{1, 2, 3});

        assertThatThrownBy(() -> servicio.guardar(archivo, "etapas"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Formato no soportado");
    }

    @Test
    @DisplayName("Rechaza archivos que superan el máximo configurado")
    void rechazaArchivoGrande() {
        byte[] grande = new byte[2 * 1024 * 1024];
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "foto.jpg", "image/jpeg", grande);

        assertThatThrownBy(() -> servicio.guardar(archivo, "etapas"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("supera el máximo");
    }

    @Test
    @DisplayName("Rechaza carpetas fuera de la lista permitida")
    void rechazaCarpetaNoPermitida() {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "foto.jpg", "image/jpeg", new byte[]{1});

        assertThatThrownBy(() -> servicio.guardar(archivo, "../secretos"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Carpeta de imágenes no válida");
    }

    @Test
    @DisplayName("Borra solo imágenes gestionadas y no archivos del proyecto")
    void borraSoloImagenesPropias() throws IOException {
        Path carpeta = Files.createDirectories(tempDir.resolve("etapas"));
        Path archivo = Files.writeString(carpeta.resolve("x.jpg"), "img");

        servicio.eliminar("/img/etapas/x.jpg");
        assertThat(archivo).doesNotExist();

        // Rutas externas o con retroceso se ignoran sin lanzar error.
        servicio.eliminar("/img/../../pom.xml");
        servicio.eliminar("https://cdn.ejemplo.com/foto.jpg");
        servicio.eliminar(null);
    }
}
