package com.mango.agricultura;

import org.junit.jupiter.api.Test;

/**
 * Smoke test del contexto completo.
 *
 * Hereda de AbstractIntegrationTest para arrancar con PostgreSQL y RabbitMQ
 * reales (Testcontainers). Con ddl-auto=validate, un @SpringBootTest sin
 * contenedores intentaría validar el esquema contra la base de desarrollo y
 * fallaría según el estado local de cada máquina.
 */
class AgriculturaApplicationTests extends AbstractIntegrationTest {

    @Test
    void contextLoads() {
        // El contexto arranca con Flyway + validate + RabbitMQ.
    }
}
