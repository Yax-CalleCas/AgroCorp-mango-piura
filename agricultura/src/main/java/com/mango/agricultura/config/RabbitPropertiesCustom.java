package com.mango.agricultura.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Configuración de mensajería RabbitMQ (prefijo app.rabbit).
 * Los valores por defecto coinciden con docker-compose.yml.
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.rabbit")
public class RabbitPropertiesCustom {

    private String exchange = "agrocorp.eventos";
    private String dlx = "agrocorp.dlx";
    private String dlqSuffix = "q.dlq.";
    private boolean enabled = true;

    /** Colas durables y la routing key comodín que consumen. */
    private List<Cola> colas = List.of(
            new Cola("q.pagos.notificaciones", "pago.*"),
            new Cola("q.pagos.conciliacion", "pago.*"),
            new Cola("q.inventario.alertas", "inventario.*"),
            new Cola("q.auditoria", "#"),
            new Cola("q.auth.eventos", "auth.*"),
            new Cola("q.notificaciones.email", "notificacion.*"));

    @Getter
    @Setter
    public static class Cola {
        private String nombre;
        private String routingKey;

        public Cola() {
        }

        public Cola(String nombre, String routingKey) {
            this.nombre = nombre;
            this.routingKey = routingKey;
        }
    }
}
