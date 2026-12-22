package com.mango.agricultura;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;

/**
 * Base de las pruebas de integración: PostgreSQL 18 + RabbitMQ 4 reales.
 *
 * IMPORTANTE: se usa el patrón singleton (contenedores arrancados una vez en un
 * bloque estático) en lugar de @Testcontainers/@Container. Con la anotación,
 * JUnit detiene los contenedores al terminar CADA clase, de modo que la
 * siguiente clase encuentra el puerto cerrado y falla con "Connection refused".
 *
 * Los contenedores viven durante toda la ejecución de la suite y los apaga
 * Ryuk al terminar la JVM.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractIntegrationTest {

    @SuppressWarnings("resource")
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:18")
                    .withDatabaseName("agricultura_it")
                    .withUsername("postgres")
                    .withPassword("postgres");

    @SuppressWarnings("resource")
    private static final RabbitMQContainer RABBIT =
            new RabbitMQContainer("rabbitmq:4-management");

    static {
        POSTGRES.start();
        RABBIT.start();
    }

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);

        registry.add("spring.rabbitmq.host", RABBIT::getHost);
        registry.add("spring.rabbitmq.port", RABBIT::getAmqpPort);
        registry.add("spring.rabbitmq.username", RABBIT::getAdminUsername);
        registry.add("spring.rabbitmq.password", RABBIT::getAdminPassword);

        registry.add("app.seed.enabled", () -> "false");
        registry.add("app.rabbit.enabled", () -> "true");
        registry.add("app.rabbit.outbox-relay-ms", () -> "500");
        registry.add("app.auth.ip-max-fallos", () -> "100000");
        registry.add("app.pago.qr.expiracion-minutos", () -> "15");
        registry.add("app.pago.expiracion-job-ms", () -> "3600000");
        registry.add("app.pedido.expiracion-job-ms", () -> "3600000");

        // S1/C4: secretos obligatorios (>= 32 caracteres) solo para tests.
        registry.add("app.jwt.secret", () -> "test-solo-integracion-jwt-secret-agrocorp-2026");
        registry.add("app.pago.qr.secret", () -> "test-solo-integracion-qr-secret-agrocorp-2026");
        registry.add("app.pago.webhook.secret", () -> "test-solo-integracion-webhook-secret-agrocorp-2026");
        // Datos de comercio válidos solo para tests (no son valores reales).
        registry.add("app.pago.qr.merchant-name", () -> "Comercio Pruebas SAC");
        registry.add("app.pago.qr.merchant-account", () -> "200-1234567890");
        registry.add("app.pago.qr.merchant-cci", () -> "00212345678901234567");
    }
}
