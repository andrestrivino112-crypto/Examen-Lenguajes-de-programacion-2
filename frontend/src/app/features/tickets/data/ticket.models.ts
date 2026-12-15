export type EstadoTicket = 'ABIERTO' | 'CERRADO';

export interface Ticket {
  id: number;
  codigo: string;
  placa: string;
  fechaIngreso: string;
  horas: number;
  estado: EstadoTicket;
  tipoVehiculoId: number;
  tipoVehiculoNombre: string;
  tarifaHora: number;
  valorPagar: number;
}

/** Cuerpo de POST y PUT (TicketRequest en el backend). */
export interface TicketRequest {
  codigo: string;
  placa: string;
  fechaIngreso: string;
  horas: number;
  estado: EstadoTicket;
  tipoVehiculoId: number;
}

export interface TipoVehiculo {
  id: number;
  nombre: string;
  tarifaHora: number;
}
