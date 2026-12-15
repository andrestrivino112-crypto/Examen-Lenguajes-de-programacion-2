import { Rol, Sesion } from './auth.models';

const ROLES: readonly Rol[] = ['ADMIN', 'OPERADOR'];

/**
 * Lee el contenido (payload) de un JWT sin verificar la firma: la firma la verifica el backend en
 * cada petición. Aquí solo se valida la forma, para no confiar en datos sueltos del navegador:
 * si el token no tiene sub, rol válido y exp numérico, no hay sesión.
 */
export function leerSesionDeToken(token: unknown): Sesion | null {
  if (typeof token !== 'string' || token.length > 4096) return null;
  const partes = token.split('.');
  if (partes.length !== 3 || partes.some((p) => !/^[A-Za-z0-9_-]+$/.test(p))) return null;
  try {
    const base64 = partes[1].replace(/-/g, '+').replace(/_/g, '/');
    const json = JSON.parse(atob(base64.padEnd(Math.ceil(base64.length / 4) * 4, '=')));
    const { sub, rol, exp } = json ?? {};
    if (typeof sub !== 'string' || !sub || typeof exp !== 'number' || !ROLES.includes(rol)) return null;
    return { token, username: sub, rol, expiraEn: exp * 1000 };
  } catch {
    return null;
  }
}
