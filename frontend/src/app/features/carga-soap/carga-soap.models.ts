export interface TicketSoapEntrada {
  placa: string;
  fechaIngreso: string;
  horas: string;
  estado: string;
  tipoVehiculoId: string;
}

export interface TicketSoapResultado {
  indice: number;
  codigo: string | null;
  placa: string | null;
  registrado: boolean;
  id: number | null;
  error: string | null;
}

export interface CargaSoapResultado {
  usuario: string;
  recibidos: number;
  registrados: number;
  rechazados: number;
  milisegundos: number;
  detalle: TicketSoapResultado[];
}
