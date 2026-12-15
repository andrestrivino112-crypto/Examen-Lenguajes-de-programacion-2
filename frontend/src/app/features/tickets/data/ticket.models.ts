export type EstadoTicket = 'ABIERTO' | 'CERRADO';

export interface Ticket {
  id: number;
  /** Lo genera la base de datos (TK-000001). Sirve para buscar el ticket. */
  codigo: string;
  /** null en los vehículos que no llevan placa (bicicleta). */
  placa: string | null;
  fechaIngreso: string;
  horas: number;
  estado: EstadoTicket;
  tipoVehiculoId: number;
  tipoVehiculoNombre: string;
  tarifaHora: number;
  valorPagar: number;
}

/** Cuerpo de POST y PUT (TicketRequest en el backend). No lleva código: lo asigna el sistema. */
export interface TicketRequest {
  placa: string | null;
  fechaIngreso: string;
  horas: number;
  estado: EstadoTicket;
  tipoVehiculoId: number;
}

export interface TipoVehiculo {
  id: number;
  nombre: string;
  tarifaHora: number;
  /** false para vehículos sin placa (bicicleta). */
  requierePlaca: boolean;
}
