import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../../../core/api.config';
import { TipoVehiculo } from './ticket.models';

/** Carga la tabla relacionada para el select del formulario. */
@Injectable({ providedIn: 'root' })
export class TipoVehiculoService {
  private readonly http = inject(HttpClient);

  listar(): Observable<TipoVehiculo[]> {
    return this.http.get<TipoVehiculo[]>(`${API_URL}/tipos-vehiculo`);
  }
}
