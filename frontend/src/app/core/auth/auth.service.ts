import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { API_URL } from '../api.config';
import { LoginRequest, LoginResponse, Sesion } from './auth.models';
import { leerSesionDeToken } from './jwt';

/** Solo se guarda el token. sessionStorage: la sesión termina al cerrar la pestaña o el navegador. */
const CLAVE_TOKEN = 'parqueadero.token';

/** Maneja el login JWT. Usuario, rol y vencimiento se leen del token, no se guardan por separado. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly sesion = signal<Sesion | null>(null);
  private temporizador: ReturnType<typeof setTimeout> | undefined;

  readonly usuario = computed(() => this.sesion()?.username ?? null);
  readonly rol = computed(() => this.sesion()?.rol ?? null);
  readonly esAdmin = computed(() => this.sesion()?.rol === 'ADMIN');
  readonly autenticado = computed(() => this.sesion() !== null);

  constructor() {
    localStorage.removeItem('parqueadero.sesion'); // formato anterior, ya no se usa
    this.iniciar(sessionStorage.getItem(CLAVE_TOKEN));
  }

  login(datos: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${API_URL}/auth/login`, datos).pipe(
      tap((r) => {
        if (!this.iniciar(r.token)) {
          throw new Error('El servidor devolvió un token inválido.');
        }
      }),
    );
  }

  logout(motivo?: 'expirada'): void {
    this.limpiar();
    this.router.navigate(['/login'], { queryParams: motivo ? { motivo } : {} });
  }

  /** ¿Hay sesión y el token no venció? (lo usan los guards en cada navegación) */
  sesionVigente(): boolean {
    const s = this.sesion();
    return !!s && s.expiraEn > Date.now();
  }

  token(): string | null {
    if (this.sesion() && !this.sesionVigente()) {
      this.logout('expirada');
      return null;
    }
    return this.sesion()?.token ?? null;
  }

  /** Valida el token, lo guarda y programa el cierre de sesión automático al vencer. */
  private iniciar(token: string | null): boolean {
    const s = leerSesionDeToken(token);
    if (!s || s.expiraEn <= Date.now()) {
      this.limpiar();
      return false;
    }
    sessionStorage.setItem(CLAVE_TOKEN, s.token);
    this.sesion.set(s);
    clearTimeout(this.temporizador);
    this.temporizador = setTimeout(() => this.logout('expirada'), Math.min(s.expiraEn - Date.now(), 2 ** 31 - 1));
    return true;
  }

  private limpiar(): void {
    clearTimeout(this.temporizador);
    sessionStorage.removeItem(CLAVE_TOKEN);
    this.sesion.set(null);
  }
}
