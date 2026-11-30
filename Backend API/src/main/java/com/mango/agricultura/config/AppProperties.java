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

    @Getter
    @Setter
    public static class Seed {
        private boolean enabled = true;
    }
}
