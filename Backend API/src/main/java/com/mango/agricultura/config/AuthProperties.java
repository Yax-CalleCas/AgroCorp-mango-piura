package com.mango.agricultura.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Parámetros del bloqueo progresivo de cuentas (prefijo app.auth).
 * Interpretación vinculante en BR-A01..BR-A16.
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "app.auth")
public class AuthProperties {

    /** Fallos que disparan el primer bloqueo (por defecto 3). */
    private int maxIntentos = 3;

    /** Duración del bloqueo de nivel 1 (60 s). */
    private long bloqueoNivel1Segundos = 60;

    /** Duración de los bloqueos de nivel 2 en adelante (600 s). */
    private long bloqueoNivel2Segundos = 600;

    /** Nivel máximo acumulable (2). */
    private int maxNivel = 2;

    /**
     * Hash BCrypt de un valor aleatorio, usado para gastar el mismo tiempo
     * cuando el correo no existe (BR-A08, anti-enumeración).
     */
    private String dummyHash =
            "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

    /** BR-A10: fallos por IP antes de aplicar throttling. */
    private int ipMaxFallos = 20;

    /** Ventana de conteo por IP en minutos. */
    private long ipVentanaMinutos = 60;

    /** Duración del throttling por IP en minutos. */
    private long ipBloqueoMinutos = 15;

    /** BR-A16: registros permitidos por IP y hora. */
    private int registroMaxPorIp = 5;
}
