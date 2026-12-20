package com.mango.agricultura.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resultado de subir una imagen desde el panel: ruta pública lista para
 * guardarse en el campo {@code imagenUrl} de una etapa, variedad o producto.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImagenSubidaDto {

    /** Ruta pública relativa al backend, ej. {@code /img/etapas/8f3c....jpg}. */
    private String url;

    /** Nombre original del archivo enviado por el usuario. */
    private String nombre;

    /** Tamaño en bytes. */
    private long bytes;

    /** Tipo MIME validado, ej. {@code image/jpeg}. */
    private String tipo;
}
