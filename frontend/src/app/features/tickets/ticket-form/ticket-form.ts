import { CurrencyPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  AbstractControl,
  FormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiError, mensajeDeError } from '../../../core/models/api-error';
import { EstadoTicket, TicketRequest, TipoVehiculo } from '../data/ticket.models';
import { TicketService } from '../data/ticket.service';
import { TipoVehiculoService } from '../data/tipo-vehiculo.service';
import { Auto } from '../../../shared/auto/auto';

/** La fecha de ingreso no puede estar en el futuro (misma regla que @PastOrPresent del back). */
function noFutura(control: AbstractControl): ValidationErrors | null {
  return control.value && new Date(control.value).getTime() > Date.now() ? { futura: true } : null;
}

/** Fecha local actual en formato de <input type="datetime-local">: yyyy-MM-ddTHH:mm */
function ahoraLocal(): string {
  const d = new Date();
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
  return d.toISOString().slice(0, 16);
}

@Component({
  selector: 'app-ticket-form',
  imports: [ReactiveFormsModule, RouterLink, CurrencyPipe, Auto],
  templateUrl: './ticket-form.html',
})
export class TicketForm implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly ticketService = inject(TicketService);
  private readonly tipoService = inject(TipoVehiculoService);

  /** Viene de la ruta /tickets/:id/editar (withComponentInputBinding). */
  readonly id = input<string>();

  protected readonly tipos = signal<TipoVehiculo[]>([]);
  protected readonly guardando = signal(false);
  protected readonly errorGeneral = signal<{ status: number; mensaje: string } | null>(null);
  /** Texto de la animación "estacionando" que se muestra al guardar con éxito. */
  protected readonly guardado = signal<string | null>(null);
  protected readonly estados: EstadoTicket[] = ['ABIERTO', 'CERRADO'];

  protected readonly form = this.fb.group({
    codigo: ['', [Validators.required, Validators.pattern(/^TK-\d{4}$/)]],
    placa: ['', [Validators.required, Validators.pattern(/^[A-Z]{3}-\d{4}$/)]],
    fechaIngreso: [ahoraLocal(), [Validators.required, noFutura]],
    horas: [0 as number | null, [Validators.required, Validators.min(0), Validators.max(24), Validators.pattern(/^\d{1,2}(\.\d{1,2})?$/)]],
    estado: ['ABIERTO' as EstadoTicket, Validators.required],
    tipoVehiculoId: [null as number | null, Validators.required],
  });

  /** Vista previa del valor a pagar: horas × tarifa del tipo elegido. */
  private readonly valores = toSignal(this.form.valueChanges, { initialValue: this.form.value });
  protected readonly valorEstimado = computed(() => {
    const v = this.valores();
    const tipo = this.tipos().find((t) => t.id === Number(v.tipoVehiculoId));
    const horas = Number(v.horas);
    return tipo && !Number.isNaN(horas) ? horas * tipo.tarifaHora : null;
  });

  get esEdicion(): boolean {
    return !!this.id();
  }

  ngOnInit(): void {
    this.tipoService.listar().subscribe({
      next: (lista) => this.tipos.set(lista),
      error: (err) => this.errorGeneral.set({ status: err.status, mensaje: mensajeDeError(err) }),
    });

    if (this.esEdicion) {
      this.ticketService.buscarPorId(Number(this.id())).subscribe({
        next: (t) =>
          this.form.setValue({
            codigo: t.codigo,
            placa: t.placa,
            fechaIngreso: t.fechaIngreso.slice(0, 16),
            horas: t.horas,
            estado: t.estado,
            tipoVehiculoId: t.tipoVehiculoId,
          }),
        error: (err) => this.errorGeneral.set({ status: err.status, mensaje: mensajeDeError(err) }),
      });
    }
  }

  /** La placa se escribe siempre en mayúsculas. */
  aMayusculas(campo: 'placa' | 'codigo'): void {
    const c = this.form.controls[campo];
    const v = (c.value ?? '').toUpperCase();
    if (v !== c.value) c.setValue(v);
  }

  /** ¿Mostrar el error de un campo? Solo después de que el usuario lo tocó. */
  invalido(campo: keyof typeof this.form.controls): boolean {
    const c = this.form.controls[campo];
    return c.invalid && (c.touched || c.dirty);
  }

  guardar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.guardando.set(true);
    this.errorGeneral.set(null);

    const v = this.form.getRawValue();
    const datos: TicketRequest = {
      codigo: v.codigo!,
      placa: v.placa!,
      fechaIngreso: v.fechaIngreso!,
      horas: Number(v.horas),
      estado: v.estado!,
      tipoVehiculoId: Number(v.tipoVehiculoId),
    };

    const peticion = this.esEdicion
      ? this.ticketService.actualizar(Number(this.id()), datos)
      : this.ticketService.crear(datos);

    peticion.subscribe({
      next: (t) => {
        this.guardado.set(`${this.esEdicion ? 'Ticket actualizado' : 'Ticket registrado'} · ${t.placa}`);
        setTimeout(() => this.router.navigate(['/tickets']), 1300);
      },
      error: (err: HttpErrorResponse) => this.mostrarErroresDelBack(err),
    });
  }

  /** 400: pinta el mensaje del back en cada campo · 409/404/otros: alerta general. */
  private mostrarErroresDelBack(err: HttpErrorResponse): void {
    this.guardando.set(false);
    const body = err.error as ApiError | undefined;
    if (err.status === 400 && body?.errores) {
      for (const [campo, mensaje] of Object.entries(body.errores)) {
        const control = this.form.get(campo);
        control?.setErrors({ ...(control.errors ?? {}), server: mensaje });
        control?.markAsTouched();
      }
    }
    this.errorGeneral.set({ status: err.status, mensaje: mensajeDeError(err) });
  }
}
