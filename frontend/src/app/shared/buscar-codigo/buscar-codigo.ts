import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { mensajeDeError } from '../../core/models/api-error';
import { normalizarCodigo } from '../../features/tickets/data/ticket-filtros';
import { TicketService } from '../../features/tickets/data/ticket.service';

/**
 * Búsqueda rápida por el código automático del ticket (TK-000123 o solo 123).
 * Consulta GET /api/v1/tickets/codigo/{codigo} y abre el ticket encontrado.
 */
@Component({
  selector: 'app-buscar-codigo',
  template: `
    <form class="buscar-codigo" (submit)="buscar($event)" role="search">
      <label class="buscar-codigo__label" for="buscar-codigo">Ir al ticket</label>
      <input id="buscar-codigo" class="input" #campo placeholder="TK-000123 o 123" maxlength="12" autocomplete="off"
             [class.es-invalido]="error()" (input)="error.set(null)" />
      <button class="btn btn--chico" type="submit" [disabled]="buscando()">Abrir</button>
      @if (error(); as e) {
        <span class="buscar-codigo__error" role="alert">{{ e }}</span>
      }
    </form>
  `,
})
export class BuscarCodigo {
  private readonly ticketService = inject(TicketService);
  private readonly router = inject(Router);

  protected readonly error = signal<string | null>(null);
  protected readonly buscando = signal(false);

  buscar(evento: Event): void {
    evento.preventDefault();
    const input = (evento.target as HTMLFormElement).querySelector('input')!;
    const codigo = normalizarCodigo(input.value);
    if (!codigo) {
      this.error.set('Escriba un código como TK-000123 o solo el número.');
      return;
    }
    this.buscando.set(true);
    this.ticketService.buscarPorCodigo(codigo).subscribe({
      next: (t) => {
        this.buscando.set(false);
        input.value = '';
        this.router.navigate(['/tickets', t.id, 'editar']);
      },
      error: (err: HttpErrorResponse) => {
        this.buscando.set(false);
        this.error.set(err.status === 404 ? `No existe el ticket ${codigo}.` : mensajeDeError(err));
      },
    });
  }
}
