import { EstadoTicket, Ticket, TipoVehiculo } from './ticket.models';

/**
 * Lógica pura de búsqueda, filtros, orden y agrupación por etiquetas.
 * No depende de Angular: se puede probar y reutilizar (responsabilidad única).
 */

export type Agrupacion = 'estado' | 'tipo' | 'dia' | 'provincia' | 'ninguno';
export type Orden = 'reciente' | 'antiguo' | 'placa' | 'codigo' | 'valor-desc' | 'horas-desc';

export interface FiltrosTicket {
  texto: string;
  estado: 'TODOS' | EstadoTicket;
  tipos: number[];
  provincia: string;
  desde: string; // yyyy-MM-dd
  hasta: string; // yyyy-MM-dd
  horasMin: number | null;
  horasMax: number | null;
  valorMin: number | null;
  valorMax: number | null;
  orden: Orden;
  agrupar: Agrupacion;
}

export const FILTROS_INICIALES: FiltrosTicket = {
  texto: '',
  estado: 'TODOS',
  tipos: [],
  provincia: '',
  desde: '',
  hasta: '',
  horasMin: null,
  horasMax: null,
  valorMin: null,
  valorMax: null,
  orden: 'reciente',
  agrupar: 'estado',
};

export interface Grupo {
  clave: string;
  etiqueta: string;
  color: string;
  tickets: Ticket[];
}

/** Primera letra de la placa ecuatoriana → provincia. */
export const PROVINCIAS: Record<string, string> = {
  A: 'Azuay', B: 'Bolívar', C: 'Carchi', E: 'Esmeraldas', G: 'Guayas', H: 'Chimborazo',
  I: 'Imbabura', J: 'Santo Domingo', K: 'Sucumbíos', L: 'Loja', M: 'Manabí', N: 'Napo',
  O: 'El Oro', P: 'Pichincha', Q: 'Orellana', R: 'Los Ríos', S: 'Pastaza', T: 'Tungurahua',
  U: 'Cañar', V: 'Morona Santiago', W: 'Galápagos', X: 'Cotopaxi', Y: 'Santa Elena', Z: 'Zamora Chinchipe',
};

export function provinciaDe(placa: string): string {
  return PROVINCIAS[placa.charAt(0)] ?? 'Otra';
}

const PALETA = ['var(--green)', 'var(--purple)', 'var(--blue)', 'var(--orange)', 'var(--amber)'];

/** Color estable para cada tipo de vehículo (según su posición en el catálogo). */
export function colorTipo(id: number, tipos: TipoVehiculo[]): string {
  const i = tipos.findIndex((t) => t.id === id);
  return PALETA[(i < 0 ? id : i) % PALETA.length];
}

export function colorEstado(estado: EstadoTicket): string {
  return estado === 'ABIERTO' ? 'var(--green)' : 'var(--blue)';
}

export function contarActivos(f: FiltrosTicket): number {
  return [
    f.texto.trim() !== '',
    f.estado !== 'TODOS',
    f.tipos.length > 0,
    f.provincia !== '',
    f.desde !== '' || f.hasta !== '',
    f.horasMin !== null || f.horasMax !== null,
    f.valorMin !== null || f.valorMax !== null,
  ].filter(Boolean).length;
}

export function filtrar(tickets: Ticket[], f: FiltrosTicket): Ticket[] {
  const texto = f.texto.trim().toUpperCase().replace(/\s+/g, '');
  return tickets.filter((t) => {
    const dia = t.fechaIngreso.slice(0, 10);
    return (
      (!texto || t.placa.replace('-', '').includes(texto.replace('-', '')) || t.codigo.includes(texto)) &&
      (f.estado === 'TODOS' || t.estado === f.estado) &&
      (f.tipos.length === 0 || f.tipos.includes(t.tipoVehiculoId)) &&
      (!f.provincia || t.placa.charAt(0) === f.provincia) &&
      (!f.desde || dia >= f.desde) &&
      (!f.hasta || dia <= f.hasta) &&
      (f.horasMin === null || t.horas >= f.horasMin) &&
      (f.horasMax === null || t.horas <= f.horasMax) &&
      (f.valorMin === null || t.valorPagar >= f.valorMin) &&
      (f.valorMax === null || t.valorPagar <= f.valorMax)
    );
  });
}

export function ordenar(tickets: Ticket[], orden: Orden): Ticket[] {
  const copia = [...tickets];
  const cmp: Record<Orden, (a: Ticket, b: Ticket) => number> = {
    reciente: (a, b) => b.fechaIngreso.localeCompare(a.fechaIngreso),
    antiguo: (a, b) => a.fechaIngreso.localeCompare(b.fechaIngreso),
    placa: (a, b) => a.placa.localeCompare(b.placa),
    codigo: (a, b) => a.codigo.localeCompare(b.codigo),
    'valor-desc': (a, b) => b.valorPagar - a.valorPagar,
    'horas-desc': (a, b) => b.horas - a.horas,
  };
  return copia.sort(cmp[orden]);
}

const formatoDia = new Intl.DateTimeFormat('es-EC', { weekday: 'short', day: '2-digit', month: 'short', year: 'numeric' });

/** Agrupa los tickets ya filtrados y ordenados en etiquetas. */
export function agrupar(tickets: Ticket[], modo: Agrupacion, tipos: TipoVehiculo[]): Grupo[] {
  if (modo === 'ninguno') {
    return [{ clave: 'todos', etiqueta: 'Todos los tickets', color: 'var(--orange)', tickets }];
  }

  const mapa = new Map<string, Grupo>();
  for (const t of tickets) {
    let clave: string;
    let etiqueta: string;
    let color: string;
    switch (modo) {
      case 'estado':
        clave = t.estado;
        etiqueta = t.estado === 'ABIERTO' ? 'Abiertos · en patio' : 'Cerrados · ya salieron';
        color = colorEstado(t.estado);
        break;
      case 'tipo':
        clave = String(t.tipoVehiculoId);
        etiqueta = t.tipoVehiculoNombre;
        color = colorTipo(t.tipoVehiculoId, tipos);
        break;
      case 'dia':
        clave = t.fechaIngreso.slice(0, 10);
        etiqueta = formatoDia.format(new Date(clave + 'T00:00:00'));
        color = 'var(--amber)';
        break;
      case 'provincia':
        clave = t.placa.charAt(0);
        etiqueta = `${provinciaDe(t.placa)} (${clave})`;
        color = 'var(--purple)';
        break;
    }
    if (!mapa.has(clave)) mapa.set(clave, { clave, etiqueta, color, tickets: [] });
    mapa.get(clave)!.tickets.push(t);
  }

  const grupos = [...mapa.values()];
  if (modo === 'estado') grupos.sort((a, b) => a.clave.localeCompare(b.clave)); // ABIERTO primero
  else if (modo === 'dia') grupos.sort((a, b) => b.clave.localeCompare(a.clave)); // día más reciente primero
  else grupos.sort((a, b) => a.etiqueta.localeCompare(b.etiqueta));
  return grupos;
}

/** Fecha local yyyy-MM-dd de hace n días (n = 0 es hoy). */
export function haceDias(n: number): string {
  const d = new Date();
  d.setDate(d.getDate() - n);
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
  return d.toISOString().slice(0, 10);
}
