package com.mango.agricultura.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * R3/R4: archivo binario (imagen o PDF) almacenado en la base de datos.
 *
 * Render (plan gratuito) usa disco efímero: los archivos subidos al sistema
 * de archivos se pierden en cada despliegue/reinicio. Guardarlos en Neon
 * garantiza que las imágenes y fichas técnicas sigan disponibles.
 */
@Entity
@Table(name = "imagenes_archivo", indexes = {
        @Index(name = "idx_imagen_archivo_nombre", columnList = "carpeta,nombre_archivo", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImagenArchivo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** etapas | productos | variedades | plagas | documentos */
    @Column(nullable = false, length = 30)
    private String carpeta;

    @Column(name = "nombre_archivo", nullable = false, length = 80)
    private String nombreArchivo;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(nullable = false, columnDefinition = "bytea")
    private byte[] contenido;

    @Column(name = "tamano_bytes", nullable = false)
    private long tamanoBytes;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;
}
