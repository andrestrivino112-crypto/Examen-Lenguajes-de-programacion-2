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

export interface Sesion {
  token: string;
  username: string;
  rol: Rol;
  expiraEn: number; // epoch ms
}
