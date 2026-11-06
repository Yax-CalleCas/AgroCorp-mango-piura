import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { NotificationService } from '../services/notification.service';
import { ApiError } from '../models/api.models';

/**
 * Manejo centralizado de errores HTTP:
 *  - 401: cierra la sesión y devuelve al login.
 *  - 403: avisa de permisos insuficientes.
 *  - 0: backend caído o CORS.
 *  - Resto: muestra el `message` que envía GlobalExceptionHandler.
 */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const notify = inject(NotificationService);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      // Login y registro muestran el error en el propio formulario.
      const esRutaAuth = req.url.includes('/auth/login') || req.url.includes('/auth/register');

      if (error.status === 401 && !esRutaAuth) {
        notify.error('Tu sesión expiró. Inicia sesión nuevamente.');
        auth.cerrarSesion();
      } else if (error.status === 403) {
        notify.error('No tienes permisos para realizar esta acción.');
      } else if (error.status === 0) {
        notify.error('No se pudo conectar con el servidor. Verifica que el backend esté activo.');
      } else if (!esRutaAuth) {
        notify.error(extraerMensaje(error));
      }

      return throwError(() => error);
    }),
  );
};

/** Extrae el mensaje legible del cuerpo de error del backend. */
function extraerMensaje(error: HttpErrorResponse): string {
  const body = error.error as ApiError | null;

  if (body?.fieldErrors && Object.keys(body.fieldErrors).length > 0) {
    return Object.values(body.fieldErrors)[0];
  }
  return body?.message ?? 'Ocurrió un error inesperado.';
}
