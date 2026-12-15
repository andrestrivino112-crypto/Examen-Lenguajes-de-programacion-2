export type Rol = 'ADMIN' | 'OPERADOR';

export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  tipo: string;
  username: string;
  rol: Rol;
  expiraEnSegundos: number;
}

/** Datos de la sesión: salen del propio JWT (firmado por el backend), no de otro valor guardado aparte. */
export interface Sesion {
  token: string;
  username: string;
  rol: Rol;
  expiraEn: number; // epoch ms
}
