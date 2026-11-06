import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { environment } from '../config/environment';
import { AuthService } from '../services/auth.service';

/**
 * Añade el header Authorization: Bearer <token> a todas las peticiones
 * dirigidas a nuestra API. Evita enviar el token a dominios externos.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.token();

  const esApiPropia = req.url.startsWith(environment.apiUrl);

  if (!token || !esApiPropia) {
    return next(req);
  }

  return next(
    req.clone({
      setHeaders: { Authorization: `Bearer ${token}` },
    }),
  );
};
