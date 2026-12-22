package com.mango.agricultura.controller;

import com.mango.agricultura.config.AppProperties;
import com.mango.agricultura.exception.GlobalExceptionHandler;
import com.mango.agricultura.service.ImagenStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import com.mango.agricultura.repository.ImagenArchivoRepository;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Contrato HTTP de la subida de imágenes del panel.
 */
class ImagenControllerTest {

    @TempDir
    Path tempDir;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getImagenes().setDir(tempDir.toString());
        ImagenStorageService storage = new ImagenStorageService(props,
                org.mockito.Mockito.mock(ImagenArchivoRepository.class));
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ImagenController(storage))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /api/imagenes/etapas devuelve 201 y la URL pública")
    void subeImagenDeEtapa() throws Exception {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "cuajado.jpg", "image/jpeg",
                new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1});

        mockMvc.perform(multipart("/api/imagenes/etapas").file(archivo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url", startsWith("/img/etapas/")))
                .andExpect(jsonPath("$.tipo").value("image/jpeg"));
    }

    @Test
    @DisplayName("Un formato no permitido responde 400 con mensaje claro")
    void rechazaFormatoNoPermitido() throws Exception {
        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "contrato.pdf", "application/pdf", new byte[]{1, 2, 3});

        mockMvc.perform(multipart("/api/imagenes/etapas").file(archivo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Formato no soportado. Usa JPG, PNG, WEBP o GIF (imágenes) o PDF para fichas técnicas."));
    }
}
