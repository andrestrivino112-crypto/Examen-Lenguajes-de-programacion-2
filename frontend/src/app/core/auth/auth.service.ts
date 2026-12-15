import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { API_URL } from '../api.config';
import { LoginRequest, LoginResponse, Sesion } from './auth.models';

const CLAVE_SESION = 'parqueadero.sesion';

/** Maneja el login JWT y guarda la sesión en localStorage. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);

  private readonly sesion = signal<Sesion | null>(this.leerSesion());

  readonly usuario = computed(() => this.sesion()?.username ?? null);
  readonly rol = computed(() => this.sesion()?.rol ?? null);
  readonly esAdmin = computed(() => this.sesion()?.rol === 'ADMIN');
  readonly autenticado = computed(() => this.sesion() !== null);

  login(datos: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${API_URL}/auth/login`, datos).pipe(
      tap((r) => {
        const sesion: Sesion = {
          token: r.token,
          username: r.username,
          rol: r.rol,
          expiraEn: Date.now() + r.expiraEnSegundos * 1000,
        };
        localStorage.setItem(CLAVE_SESION, JSON.stringify(sesion));
        this.sesion.set(sesion);
      }),
    );
  }

  logout(motivo?: 'expirada'): void {
    localStorage.removeItem(CLAVE_SESION);
    this.sesion.set(null);
    this.router.navigate(['/login'], { queryParams: motivo ? { motivo } : {} });
  }

  token(): string | null {
    const s = this.sesion();
    if (s && s.expiraEn <= Date.now()) {
      this.logout('expirada');
      return null;
    }
    return s?.token ?? null;
  }

  private leerSesion(): Sesion | null {
    try {
      const raw = localStorage.getItem(CLAVE_SESION);
      const s = raw ? (JSON.parse(raw) as Sesion) : null;
      return s && s.expiraEn > Date.now() ? s : null;
    } catch {
      return null;
    }
  }
}
