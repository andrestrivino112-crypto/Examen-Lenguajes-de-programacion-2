import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { mensajeDeError } from '../../../core/models/api-error';
import { Auto } from '../../../shared/auto/auto';
import { Medidor } from '../../../shared/medidor/medidor';
import {
  Agrupacion,
  FILTROS_INICIALES,
  FiltrosTicket,
  Grupo,
  Orden,
  PROVINCIAS,
  agrupar,
  colorTipo,
  contarActivos,
  filtrar,
  haceDias,
  letraProvincia,
  ordenar,
  provinciaDe,
} from '../data/ticket-filtros';
import { EstadoTicket, Ticket, TipoVehiculo } from '../data/ticket.models';
import { TicketService } from '../data/ticket.service';
import { TipoVehiculoService } from '../data/tipo-vehiculo.service';

const CLAVE_FILTROS = 'parqueadero.filtros';
const POR_PAGINA = 12;

/** Tablero de tickets: agrupado por etiquetas, con búsqueda y filtros por cada campo. */
@Component({
  selector: 'app-ticket-list',
  imports: [RouterLink, DatePipe, DecimalPipe, CurrencyPipe, Auto, Medidor],
  templateUrl: './ticket-list.html',
})
export class TicketList implements OnInit {
  private readonly ticketService = inject(TicketService);
  private readonly tipoService = inject(TipoVehiculoService);
  protected readonly auth = inject(AuthService);

  protected readonly tickets = signal<Ticket[]>([]);
  protected readonly tipos = signal<TipoVehiculo[]>([]);
  protected readonly cargando = signal(true);
  protected readonly error = signal<{ status: number; mensaje: string } | null>(null);
  protected readonly exito = signal<string | null>(null);
  protected readonly porEliminar = signal<Ticket | null>(null);
  protected readonly eliminando = signal(false);

  /** Los filtros se conservan al ir a editar y volver (sessionStorage). */
  protected readonly filtros = signal<FiltrosTicket>(this.leerFiltros());
  private readonly cerrados = signal<ReadonlySet<string>>(new Set());
  private readonly limites = signal<Record<string, number>>({});

  // ---------- opciones de la interfaz ----------
  protected readonly agrupaciones: { valor: Agrupacion; texto: string }[] = [
    { valor: 'estado', texto: 'Estado' },
    { valor: 'tipo', texto: 'Tipo' },
    { valor: 'dia', texto: 'Día' },
    { valor: 'provincia', texto: 'Prov.' },
    { valor: 'ninguno', texto: 'Nada' },
  ];
  protected readonly ordenes: { valor: Orden; texto: string }[] = [
    { valor: 'reciente', texto: 'Ingreso más reciente' },
    { valor: 'antiguo', texto: 'Ingreso más antiguo' },
    { valor: 'placa', texto: 'Placa (A → Z)' },
    { valor: 'codigo', texto: 'Código' },
    { valor: 'valor-desc', texto: 'Mayor valor a pagar' },
    { valor: 'horas-desc', texto: 'Más horas' },
  ];
  protected readonly estados: ('TODOS' | EstadoTicket)[] = ['TODOS', 'ABIERTO', 'CERRADO'];

  // ---------- datos derivados ----------
  protected readonly filtrados = computed(() => ordenar(filtrar(this.tickets(), this.filtros()), this.filtros().orden));
  protected readonly grupos = computed(() => agrupar(this.filtrados(), this.filtros().agrupar, this.tipos()));
  protected readonly cantidadActivos = computed(() => contarActivos(this.filtros()));

  protected readonly resumen = computed(() => {
    const lista = this.filtrados();
    const abiertos = lista.filter((t) => t.estado === 'ABIERTO').length;
    return {
      total: lista.length,
      abiertos,
      cerrados: lista.length - abiertos,
      valor: lista.reduce((s, t) => s + t.valorPagar, 0),
      porcentaje: lista.length ? (abiertos * 100) / lista.length : 0,
    };
  });

  protected readonly conteoEstado = computed(() => {
    const c: Record<string, number> = { TODOS: this.tickets().length, ABIERTO: 0, CERRADO: 0 };
    for (const t of this.tickets()) c[t.estado]++;
    return c;
  });

  protected readonly conteoTipo = computed(() => {
    const c: Record<number, number> = {};
    for (const t of this.tickets()) c[t.tipoVehiculoId] = (c[t.tipoVehiculoId] ?? 0) + 1;
    return c;
  });

  /** Solo las provincias que aparecen en las placas registradas. */
  protected readonly provincias = computed(() => {
    const c: Record<string, number> = {};
    for (const t of this.tickets()) {
      const letra = letraProvincia(t.placa);
      c[letra] = (c[letra] ?? 0) + 1;
    }
    return Object.entries(c)
      .map(([letra, n]) => ({ letra, nombre: letra === '-' ? 'Sin placa (bicicletas)' : (PROVINCIAS[letra] ?? 'Otra'), n }))
      .sort((a, b) => a.nombre.localeCompare(b.nombre));
  });

  /** Etiquetas de los filtros activos (se quitan con un clic). */
  protected readonly etiquetasActivas = computed(() => {
    const f = this.filtros();
    const e: { texto: string; color: string; quitar: () => void }[] = [];
    if (f.texto.trim()) e.push({ texto: `"${f.texto.trim()}"`, color: 'var(--orange)', quitar: () => this.cambiar('texto', '') });
    if (f.estado !== 'TODOS') e.push({ texto: f.estado, color: f.estado === 'ABIERTO' ? 'var(--green)' : 'var(--blue)', quitar: () => this.cambiar('estado', 'TODOS') });
    for (const id of f.tipos) {
      const tipo = this.tipos().find((t) => t.id === id);
      e.push({ texto: tipo?.nombre ?? `Tipo ${id}`, color: colorTipo(id, this.tipos()), quitar: () => this.alternarTipo(id) });
    }
    if (f.provincia) e.push({ texto: f.provincia === '-' ? 'Sin placa' : (PROVINCIAS[f.provincia] ?? f.provincia), color: 'var(--purple)', quitar: () => this.cambiar('provincia', '') });
    if (f.desde || f.hasta) e.push({ texto: `${f.desde || '…'} → ${f.hasta || '…'}`, color: 'var(--amber)', quitar: () => this.cambiarVarios({ desde: '', hasta: '' }) });
    if (f.horasMin !== null || f.horasMax !== null) e.push({ texto: `${f.horasMin ?? 0}–${f.horasMax ?? 24} h`, color: 'var(--blue)', quitar: () => this.cambiarVarios({ horasMin: null, horasMax: null }) });
    if (f.valorMin !== null || f.valorMax !== null) e.push({ texto: `$${f.valorMin ?? 0}–${f.valorMax ?? '∞'}`, color: 'var(--amber)', quitar: () => this.cambiarVarios({ valorMin: null, valorMax: null }) });
    return e;
  });

  constructor() {
    effect(() => sessionStorage.setItem(CLAVE_FILTROS, JSON.stringify(this.filtros())));
  }

  ngOnInit(): void {
    this.tipoService.listar().subscribe({ next: (t) => this.tipos.set(t) });
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.ticketService.listar().subscribe({
      next: (lista) => {
        this.tickets.set(lista);
        this.cargando.set(false);
      },
      error: (err) => {
        this.error.set({ status: err.status, mensaje: mensajeDeError(err) });
        this.cargando.set(false);
      },
    });
  }

  // ---------- filtros ----------
  cambiar<K extends keyof FiltrosTicket>(campo: K, valor: FiltrosTicket[K]): void {
    this.cambiarVarios({ [campo]: valor } as Partial<FiltrosTicket>);
  }

  cambiarVarios(parcial: Partial<FiltrosTicket>): void {
    this.filtros.update((f) => ({ ...f, ...parcial }));
    this.limites.set({}); // al filtrar, cada grupo vuelve a mostrar la primera página
  }

  /** Lee un <input type="number">: vacío = sin límite. */
  numero(evento: Event): number | null {
    const v = (evento.target as HTMLInputElement).value;
    return v === '' || Number.isNaN(Number(v)) ? null : Number(v);
  }

  texto(evento: Event): string {
    return (evento.target as HTMLInputElement | HTMLSelectElement).value;
  }

  alternarTipo(id: number): void {
    const tipos = this.filtros().tipos;
    this.cambiar('tipos', tipos.includes(id) ? tipos.filter((t) => t !== id) : [...tipos, id]);
  }

  rangoRapido(dias: number): void {
    this.cambiarVarios({ desde: haceDias(dias), hasta: haceDias(0) });
  }

  limpiar(): void {
    this.cambiarVarios({ ...FILTROS_INICIALES, orden: this.filtros().orden, agrupar: this.filtros().agrupar });
  }

  // ---------- grupos ----------
  estaCerrado(clave: string): boolean {
    return this.cerrados().has(clave);
  }

  alternarGrupo(clave: string): void {
    this.cerrados.update((s) => {
      const n = new Set(s);
      if (n.has(clave)) n.delete(clave);
      else n.add(clave);
      return n;
    });
  }

  visibles(grupo: Grupo): Ticket[] {
    return grupo.tickets.slice(0, this.limites()[grupo.clave] ?? POR_PAGINA);
  }

  verMas(clave: string): void {
    this.limites.update((l) => ({ ...l, [clave]: (l[clave] ?? POR_PAGINA) + POR_PAGINA }));
  }

  // ---------- presentación ----------
  colorTipo(id: number): string {
    return colorTipo(id, this.tipos());
  }

  provincia(placa: string | null): string {
    return provinciaDe(placa);
  }

  // ---------- eliminar ----------
  pedirEliminar(t: Ticket): void {
    this.error.set(null);
    this.exito.set(null);
    this.porEliminar.set(t);
  }

  confirmarEliminar(): void {
    const t = this.porEliminar();
    if (!t) return;
    this.eliminando.set(true);
    this.ticketService.eliminar(t.id).subscribe({
      next: () => {
        this.exito.set(`Ticket ${t.codigo} (${t.placa ? 'placa ' + t.placa : t.tipoVehiculoNombre.toLowerCase() + ' sin placa'}) eliminado.`);
        this.tickets.update((lista) => lista.filter((x) => x.id !== t.id));
        this.cerrarModal();
      },
      // 403 (rol OPERADOR) o 404: se muestra el mensaje que envía el backend
      error: (err) => {
        this.error.set({ status: err.status, mensaje: mensajeDeError(err) });
        this.cerrarModal();
      },
    });
  }

  cerrarModal(): void {
    this.porEliminar.set(null);
    this.eliminando.set(false);
  }

  private leerFiltros(): FiltrosTicket {
    try {
      const raw = sessionStorage.getItem(CLAVE_FILTROS);
      return raw ? { ...FILTROS_INICIALES, ...JSON.parse(raw) } : { ...FILTROS_INICIALES };
    } catch {
      return { ...FILTROS_INICIALES };
    }
  }
}
