import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, throwError } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { CargaSoapResultado, TicketSoapEntrada } from './carga-soap.models';
import { crearSolicitudSoap, leerRespuestaSoap } from './carga-soap.utils';

@Injectable({ providedIn: 'root' })
export class CargaSoapService {
  private readonly http = inject(HttpClient);
  private readonly auth = inject(AuthService);

  enviar(tickets: TicketSoapEntrada[]): Observable<CargaSoapResultado> {
    const token = this.auth.token();
    if (!token) return throwError(() => new Error('La sesión venció. Ingresa de nuevo para enviar la carga.'));

    const headers = new HttpHeaders({
      'Content-Type': 'text/xml; charset=utf-8',
      Authorization: `Bearer ${token}`,
    });

    return this.http.post('/soap', crearSolicitudSoap(tickets), { headers, responseType: 'text' }).pipe(
      map(leerRespuestaSoap),
      catchError((error: unknown) => {
        if (error instanceof HttpErrorResponse) {
          const cuerpo = typeof error.error === 'string' ? error.error : '';
          let mensaje: string;
          try {
            mensaje = cuerpo ? leerRespuestaSoap(cuerpo).detalle[0]?.error ?? `SOAP respondió HTTP ${error.status}.` : '';
          } catch (soapError) {
            mensaje = soapError instanceof Error ? soapError.message : `SOAP respondió HTTP ${error.status}.`;
          }
          if (!mensaje) {
            mensaje = error.status === 0
              ? 'No se pudo conectar al servicio SOAP. Verifica que el backend esté ejecutándose.'
              : `SOAP respondió HTTP ${error.status}.`;
          }
          return throwError(() => new Error(mensaje));
        }
        return throwError(() => error);
      }),
    );
  }
}
