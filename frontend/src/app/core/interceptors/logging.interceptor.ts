import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth.service';
import { tap } from 'rxjs';

/**
 * Interceptor de diagnóstico: registra en consola cada llamada a la API
 * solo en desarrollo. Útil para verificar el contrato con Spring Boot.
 */
export const loggingInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);

  if (typeof ngDevMode !== 'undefined' && !ngDevMode) {
    return next(req);
  }

  const inicio = performance.now();
  const autenticado = auth.autenticado();

  return next(req).pipe(
    tap({
      next: () => {
        const ms = Math.round(performance.now() - inicio);
        console.debug(`[API] ${req.method} ${req.urlWithParams} → ${ms}ms (auth: ${autenticado})`);
      },
      error: (err) => {
        console.warn(`[API] ${req.method} ${req.urlWithParams} → error ${err.status}`);
      },
    }),
  );
};
