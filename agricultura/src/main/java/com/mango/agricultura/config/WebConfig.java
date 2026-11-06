package com.mango.agricultura.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Expone las imágenes de catálogo como recursos estáticos.
 *
 * Las imágenes viven en src/main/resources/static/img y se sirven en
 * http://localhost:8081/img/... para que el frontend las consuma desde
 * el mismo origen que la API (sin depender de CDNs externos).
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/img/**")
                .addResourceLocations("classpath:/static/img/")
                .setCachePeriod(3600);
    }
}
