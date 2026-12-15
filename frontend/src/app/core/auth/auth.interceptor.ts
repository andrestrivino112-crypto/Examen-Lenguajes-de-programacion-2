import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { API_URL } from '../api.config';
import { AuthService } from './auth.service';

/**
 * Agrega "Authorization: Bearer <token>" a cada llamada al backend.
 * Si el backend responde 401 (token vencido o inválido) cierra la sesión.
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  // El token solo viaja al backend propio (nunca a otra URL, aunque empiece parecido)
  const esApi = req.url.startsWith(API_URL + '/');
  const esLogin = req.url.endsWith('/auth/login');
  const token = esApi && !esLogin ? auth.token() : null;

  const peticion = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;

  return next(peticion).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status === 401 && esApi && !esLogin) {
        auth.logout('expirada');
      }
      return throwError(() => err);
    }),
  );
};
