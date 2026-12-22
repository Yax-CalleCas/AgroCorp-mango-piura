package com.mango.agricultura.service.auth;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Resolución de la IP del cliente detrás de un proxy (H14).
 *
 * <p>El primer valor de {@code X-Forwarded-For} es controlado por el cliente y
 * permitía evadir el rate limit rotando cabeceras. Se usa el ÚLTIMO valor no
 * vacío (el salto más cercano al servidor) y, si no hay cabecera, la IP real de
 * la conexión.
 */
public final class ClientIpResolver {

    public static final String CABECERA = "X-Forwarded-For";

    private ClientIpResolver() {
    }

    /** Extrae la IP desde el header y el socket. Testeable sin HTTP. */
    public static String resolver(String forwardedFor, String remoteAddr) {
        if (forwardedFor != null) {
            String[] saltos = forwardedFor.split(",");
            for (int i = saltos.length - 1; i >= 0; i--) {
                String salto = saltos[i].trim();
                if (!salto.isEmpty()) {
                    return salto;
                }
            }
        }
        return remoteAddr;
    }

    /** IP de la petición HTTP en curso, o null si no hay contexto web. */
    public static String actual() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servlet) {
            return resolver(servlet.getRequest().getHeader(CABECERA),
                    servlet.getRequest().getRemoteAddr());
        }
        return null;
    }
}
