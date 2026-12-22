import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth.service';
import { Rol } from '../models/api.models';

/**
 * Bloquea el acceso a rutas privadas y recuerda el destino original.
 */
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (auth.autenticado()) {
    return true;
  }
  return router.createUrlTree(['/auth/login'], {
    queryParams: { redirect: state.url },
  });
};

/**
 * Restringe una ruta a determinados roles.
 * Uso: { canActivate: [roleGuard], data: { roles: ['ADMIN'] } }
 */
export const roleGuard: CanActivateFn = (route) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  const rolesPermitidos = (route.data['roles'] as Rol[] | undefined) ?? [];

  if (!auth.autenticado()) {
    return router.createUrlTree(['/auth/login']);
  }
  if (rolesPermitidos.length === 0 || rolesPermitidos.includes(auth.rol() as Rol)) {
    return true;
  }
  return router.createUrlTree(['/']);
};

/**
 * F4: entrada al panel. ADMIN ve el dashboard; AGRONOMO y CAJERO son
 * redirigidos a su primera sección permitida en lugar de recibir un 403.
 */
export const adminInicioGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  if (!auth.autenticado()) {
    return router.createUrlTree(['/auth/login']);
  }
  if (auth.esAdmin()) {
    return true;
  }
  const ruta = auth.rutaPanel();
  return ruta && ruta !== '/admin' ? router.createUrlTree([ruta]) : router.createUrlTree(['/']);
};

/** Evita que un usuario logueado vuelva a ver login/registro. */
export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.autenticado() ? router.createUrlTree(['/']) : true;
};
