package com.mango.agricultura.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Utilidades para obtener el usuario autenticado desde cualquier capa.
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    /** Devuelve el principal autenticado o null si la petición es anónima. */
    public static UsuarioPrincipal getUsuarioActual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UsuarioPrincipal principal) {
            return principal;
        }
        return null;
    }

    public static Integer getUsuarioId() {
        UsuarioPrincipal principal = getUsuarioActual();
        return principal != null ? principal.getId() : null;
    }

    public static String getRol() {
        UsuarioPrincipal principal = getUsuarioActual();
        return principal != null ? principal.getRol() : null;
    }

    public static boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(getRol());
    }
}
