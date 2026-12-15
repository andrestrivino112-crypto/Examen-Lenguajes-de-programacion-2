/** Mismo formato que ApiError del backend. */
export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  errores?: Record<string, string>;
}

/** Extrae el mensaje legible de un HttpErrorResponse. */
export function mensajeDeError(err: { status?: number; error?: unknown }): string {
  const body = err?.error as Partial<ApiError> | undefined;
  if (body && typeof body === 'object' && body.message) {
    return body.message;
  }
  if (err?.status === 0) {
    return 'No se pudo conectar con el servidor. ¿Está levantado el backend?';
  }
  return 'Ocurrió un error inesperado.';
}
