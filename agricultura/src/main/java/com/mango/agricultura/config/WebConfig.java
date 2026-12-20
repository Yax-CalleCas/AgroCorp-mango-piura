package com.mango.agricultura.config;

import com.mango.agricultura.service.ImagenStorageService;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Expone las imágenes de catálogo como recursos estáticos.
 *
 * <p>Se combinan dos orígenes, en este orden:
 * <ol>
 *   <li>La carpeta de subidas ({@code app.imagenes.dir}, por defecto
 *       {@code uploads/}): imágenes que el administrador sube desde el panel.</li>
 *   <li>{@code classpath:/static/img/}: ilustraciones incluidas en el proyecto.</li>
 * </ol>
 * Así una imagen subida con el mismo nombre que una del proyecto la reemplaza
 * sin tocar archivos versionados.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ImagenStorageService imagenStorage;

    public WebConfig(ImagenStorageService imagenStorage) {
        this.imagenStorage = imagenStorage;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/img/**")
                .addResourceLocations(
                        imagenStorage.raiz().toUri().toString(),
                        "classpath:/static/img/")
                .setCachePeriod(3600);
    }
}
