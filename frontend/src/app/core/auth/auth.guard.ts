import { inject } from '@angular/core';
import { CanMatchFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

/**
 * Rutas del módulo: sin sesión vigente no se cargan (canMatch) y se envía al login.
 * Si había sesión pero el token venció, se cierra y se avisa.
 */
export const authGuard: CanMatchFn = () => {
  const auth = inject(AuthService);
  if (auth.sesionVigente()) return true;
  const router = inject(Router);
  return auth.autenticado()
    ? router.createUrlTree(['/login'], { queryParams: { motivo: 'expirada' } })
    : router.createUrlTree(['/login']);
};

/** Evita mostrar el login a quien ya inició sesión. */
export const invitadoGuard: CanMatchFn = () =>
  inject(AuthService).sesionVigente() ? inject(Router).createUrlTree(['/tickets']) : true;

/** /tickets/:id/editar solo con un id numérico positivo; cualquier otra cosa vuelve al tablero. */
export const idValidoGuard: CanMatchFn = (_ruta, segmentos) =>
  /^[1-9]\d{0,15}$/.test(segmentos[0]?.path ?? '') ? true : inject(Router).createUrlTree(['/tickets']);
