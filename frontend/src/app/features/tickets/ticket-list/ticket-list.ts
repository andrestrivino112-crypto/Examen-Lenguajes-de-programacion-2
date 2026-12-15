import { CurrencyPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../../core/auth/auth.service';
import { mensajeDeError } from '../../../core/models/api-error';
import { Ticket } from '../data/ticket.models';
import { TicketService } from '../data/ticket.service';

@Component({
  selector: 'app-ticket-list',
  imports: [RouterLink, DatePipe, DecimalPipe, CurrencyPipe],
  templateUrl: './ticket-list.html',
})
export class TicketList implements OnInit {
  private readonly ticketService = inject(TicketService);
  protected readonly auth = inject(AuthService);

  protected readonly tickets = signal<Ticket[]>([]);
  protected readonly cargando = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly exito = signal<string | null>(null);
  protected readonly filtro = signal('');

  /** Búsqueda local por código, placa o tipo de vehículo. */
  protected readonly filtrados = computed(() => {
    const f = this.filtro().trim().toUpperCase();
    return f
      ? this.tickets().filter((t) =>
          `${t.codigo} ${t.placa} ${t.tipoVehiculoNombre}`.toUpperCase().includes(f),
        )
      : this.tickets();
  });

  protected readonly abiertos = computed(() => this.tickets().filter((t) => t.estado === 'ABIERTO').length);

  ngOnInit(): void {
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
        this.error.set(mensajeDeError(err));
        this.cargando.set(false);
      },
    });
  }

  eliminar(t: Ticket): void {
    if (!confirm(`¿Eliminar el ticket ${t.codigo} (placa ${t.placa})?`)) return;
    this.error.set(null);
    this.exito.set(null);
    this.ticketService.eliminar(t.id).subscribe({
      next: () => {
        this.exito.set(`Ticket ${t.codigo} eliminado.`);
        this.cargar();
      },
      // 403 (rol OPERADOR) o 404: se muestra el mensaje que envía el backend
      error: (err) => this.error.set(`Error ${err.status}: ${mensajeDeError(err)}`),
    });
  }
}
