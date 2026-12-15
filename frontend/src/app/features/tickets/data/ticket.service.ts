import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../../../core/api.config';
import { Ticket, TicketRequest } from './ticket.models';

/** Cliente HTTP del recurso /api/v1/tickets. */
@Injectable({ providedIn: 'root' })
export class TicketService {
  private readonly http = inject(HttpClient);
  private readonly url = `${API_URL}/tickets`;

  listar(): Observable<Ticket[]> {
    return this.http.get<Ticket[]>(this.url);
  }

  buscarPorId(id: number): Observable<Ticket> {
    return this.http.get<Ticket>(`${this.url}/${id}`);
  }

  crear(datos: TicketRequest): Observable<Ticket> {
    return this.http.post<Ticket>(this.url, datos);
  }

  actualizar(id: number, datos: TicketRequest): Observable<Ticket> {
    return this.http.put<Ticket>(`${this.url}/${id}`, datos);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
