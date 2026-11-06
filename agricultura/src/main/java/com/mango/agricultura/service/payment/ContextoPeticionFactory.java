package com.mango.agricultura.service.payment;

import com.mango.agricultura.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Construye el contexto de auditoría (actor, IP, user-agent) desde la petición
 * HTTP actual. Si no hay petición (jobs, webhook) devuelve contexto SISTEMA.
 */
@Component
public class ContextoPeticionFactory {

    public ContextoPeticion actual() {
        var principal = SecurityUtils.getUsuarioActual();
        HttpServletRequest request = requestActual();

        return new ContextoPeticion(
                principal != null ? principal.getId() : null,
                principal != null ? principal.getRol() : "SISTEMA",
                request != null ? ip(request) : null,
                request != null ? request.getHeader("User-Agent") : null);
    }

    private HttpServletRequest requestActual() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servletAttrs) {
            return servletAttrs.getRequest();
        }
        return null;
    }

    /** Respeta X-Forwarded-For solo para el primer salto (proxy de confianza). */
    private String ip(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
