package com.mango.agricultura.config;

import com.mango.agricultura.model.Rol;
import com.mango.agricultura.repository.RolRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Garantiza que los roles del sistema existan al arrancar la aplicación.
 * Sin esta carga, el registro de usuarios fallaría al buscar el rol CLIENTE.
 */
@Component
@RequiredArgsConstructor
@Order(1)
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private static final List<String> ROLES_BASE =
            List.of("VISITANTE", "CLIENTE", "AGRONOMO", "ADMIN", "CAJERO");

    private final RolRepository rolRepository;

    @Override
    @Transactional
    public void run(String... args) {
        for (String nombre : ROLES_BASE) {
            if (!rolRepository.existsByNombreIgnoreCase(nombre)) {
                rolRepository.save(Rol.builder().nombre(nombre).build());
                log.info("Rol creado: {}", nombre);
            }
        }
    }
}
