package com.mango.agricultura.config;

import com.mango.agricultura.security.JwtAuthenticationFilter;
import com.mango.agricultura.security.RestAccessDeniedHandler;
import com.mango.agricultura.security.RestAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Seguridad de la API: stateless con JWT y autorización por roles.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties({JwtProperties.class, CorsProperties.class,
        PedidoProperties.class, ChatbotProperties.class, AppProperties.class,
        PagoProperties.class, AuthProperties.class, RabbitPropertiesCustom.class})
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;
    private final CorsProperties corsProperties;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        // --- Públicos ---
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/register").permitAll()

                        // S5: las calificaciones propias exigen sesión y deben ir ANTES del
                        // comodín público GET /api/calificaciones/**.
                        .requestMatchers("/api/calificaciones/mias").authenticated()

                        // Catálogo de consulta abierto para visitantes
                        .requestMatchers(HttpMethod.GET,
                                "/api/productos/**",
                                "/api/variedades/**",
                                "/api/plagas/**",
                                "/api/etapas/**",
                                "/api/calificaciones/**").permitAll()

                        // S1/C4: disponibilidad pública de métodos de pago (QR vs caja)
                        .requestMatchers(HttpMethod.GET, "/api/pagos/metodos").permitAll()

                        // Escrituras del catálogo agronómico
                        .requestMatchers(HttpMethod.POST, "/api/variedades/**", "/api/plagas/**", "/api/etapas/**")
                        .hasAnyRole("ADMIN", "AGRONOMO")
                        .requestMatchers(HttpMethod.PUT, "/api/variedades/**", "/api/plagas/**", "/api/etapas/**")
                        .hasAnyRole("ADMIN", "AGRONOMO")
                        .requestMatchers(HttpMethod.DELETE, "/api/variedades/**", "/api/plagas/**", "/api/etapas/**")
                        .hasRole("ADMIN")

                        // Subida de imágenes del catálogo (etapas, productos, variedades, plagas)
                        .requestMatchers(HttpMethod.POST, "/api/imagenes/**")
                        .hasAnyRole("ADMIN", "AGRONOMO")

                        // Insumos
                        .requestMatchers(HttpMethod.POST, "/api/productos/**").hasAnyRole("ADMIN", "AGRONOMO")
                        .requestMatchers(HttpMethod.PUT, "/api/productos/**").hasAnyRole("ADMIN", "AGRONOMO")
                        .requestMatchers(HttpMethod.DELETE, "/api/productos/**").hasRole("ADMIN")

                        // Webhook bancario: autenticado por HMAC, no por JWT
                        .requestMatchers(HttpMethod.POST, "/api/pagos/webhook").permitAll()

                        // Panel de administración
                        .requestMatchers("/api/admin/**").hasAnyRole("ADMIN", "CAJERO")

                        // Pedidos y pagos
                        .requestMatchers("/api/pedidos/**").hasAnyRole("CLIENTE", "ADMIN", "CAJERO")

                        // Calificaciones: alta y borrado requieren sesión
                        .requestMatchers(HttpMethod.POST, "/api/calificaciones/**").hasRole("CLIENTE")
                        .requestMatchers(HttpMethod.DELETE, "/api/calificaciones/**").authenticated()
                        .requestMatchers("/api/calificaciones/mias").authenticated()

                        // Chat agronómico
                        .requestMatchers("/api/chat/**").hasAnyRole("CLIENTE", "AGRONOMO", "ADMIN")

                        // Health y métricas (solo lectura, sin datos sensibles)
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")

                        .requestMatchers("/error").permitAll()
                        // Imágenes del catálogo servidas por el propio backend
                        .requestMatchers(HttpMethod.GET, "/img/**").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    /**
     * BCrypt con factor 10. El bloqueo progresivo se implementa en
     * LoginAttemptService, no vía UserDetails.isAccountNonLocked.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(corsProperties.getAllowedOrigins());
        config.setAllowedMethods(corsProperties.getAllowedMethods());
        config.setAllowedHeaders(corsProperties.getAllowedHeaders());
        config.setExposedHeaders(List.of("X-Correlation-Id", "Retry-After"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
