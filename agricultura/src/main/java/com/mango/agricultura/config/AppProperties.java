package com.mango.agricultura.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Interruptores generales de la aplicación (prefijo app).
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    /** Carga datos agronómicos de ejemplo al arrancar si el catálogo está vacío. */
    private Seed seed = new Seed();

    /** Almacenamiento de imágenes subidas desde el panel de administración. */
    private Imagenes imagenes = new Imagenes();

    @Getter
    @Setter
    public static class Seed {
        private boolean enabled = true;

        /**
         * Contraseña para las cuentas demo de desarrollo. Sin valor por defecto:
         * si está vacía no se crea ninguna cuenta demo aunque el seed esté activo.
         */
        private String demoPassword = "";
    }

    @Getter
    @Setter
    public static class Imagenes {

        /**
         * Carpeta raíz (absoluta o relativa al directorio de arranque) donde se
         * guardan las imágenes subidas. Se sirve públicamente en /img/**.
         */
        private String dir = "uploads";

        /** Tamaño máximo por archivo en megabytes. */
        private long maxMb = 5;
    }
}
