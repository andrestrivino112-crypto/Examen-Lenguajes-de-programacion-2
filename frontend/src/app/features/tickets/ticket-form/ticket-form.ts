import { CurrencyPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, OnInit, computed, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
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

const VALIDADORES_PLACA = [Validators.required, Validators.pattern(/^[A-Z]{3}-\d{4}$/)];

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
  private readonly destroyRef = inject(DestroyRef);

  /** Viene de la ruta /tickets/:id/editar (withComponentInputBinding). El guard ya validó que es numérico. */
  readonly id = input<string>();

  protected readonly tipos = signal<TipoVehiculo[]>([]);
  protected readonly guardando = signal(false);
  protected readonly errorGeneral = signal<{ status: number; mensaje: string } | null>(null);
  /** Código del ticket que se edita (lo generó el sistema; no se puede cambiar). */
  protected readonly codigo = signal<string | null>(null);
  /** Texto de la animación "estacionando" que se muestra al guardar con éxito. */
  protected readonly guardado = signal<{ titulo: string; detalle: string } | null>(null);
  protected readonly estados: EstadoTicket[] = ['ABIERTO', 'CERRADO'];
  /** El selector de fecha no ofrece fechas futuras. */
  protected readonly maxFecha = ahoraLocal();

  protected readonly form = this.fb.group({
    tipoVehiculoId: [null as number | null, Validators.required],
    placa: ['', VALIDADORES_PLACA],
    fechaIngreso: [ahoraLocal(), [Validators.required, noFutura]],
    horas: [0 as number | null, [Validators.required, Validators.min(0), Validators.max(24), Validators.pattern(/^\d{1,2}(\.\d{1,2})?$/)]],
    estado: ['ABIERTO' as EstadoTicket, Validators.required],
  });

  private readonly valores = toSignal(this.form.valueChanges, { initialValue: this.form.value });

  /** Tipo de vehículo elegido en el select. */
  protected readonly tipoElegido = computed(() => {
    const id = Number(this.valores().tipoVehiculoId);
    return this.tipos().find((t) => t.id === id) ?? null;
  });

  /** Vista previa del valor a pagar: horas × tarifa del tipo elegido. */
  protected readonly valorEstimado = computed(() => {
    const tipo = this.tipoElegido();
    const horas = Number(this.valores().horas);
    return tipo && !Number.isNaN(horas) ? horas * tipo.tarifaHora : null;
  });

  get esEdicion(): boolean {
    return !!this.id();
  }

  ngOnInit(): void {
    // La placa se pide solo si el tipo de vehículo la lleva (una bicicleta no tiene placa)
    this.form.controls.tipoVehiculoId.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.ajustarPlaca());

    this.tipoService.listar().subscribe({
      next: (lista) => {
        this.tipos.set(lista);
        this.ajustarPlaca();
      },
      error: (err) => this.errorGeneral.set({ status: err.status, mensaje: mensajeDeError(err) }),
    });

    if (this.esEdicion) {
      this.ticketService.buscarPorId(Number(this.id())).subscribe({
        next: (t) => {
          this.codigo.set(t.codigo);
          this.form.setValue({
            tipoVehiculoId: t.tipoVehiculoId,
            placa: t.placa ?? '',
            fechaIngreso: t.fechaIngreso.slice(0, 16),
            horas: t.horas,
            estado: t.estado,
          });
          this.ajustarPlaca();
        },
        error: (err) => this.errorGeneral.set({ status: err.status, mensaje: mensajeDeError(err) }),
      });
    }
  }

  /** Habilita y exige la placa, o la vacía y deshabilita, según el tipo elegido. */
  private ajustarPlaca(): void {
    const placa = this.form.controls.placa;
    // se lee el control (no la señal derivada): este método corre antes de que el formulario emita su valor
    const idTipo = Number(this.form.controls.tipoVehiculoId.value);
    const tipo = this.tipos().find((t) => t.id === idTipo);
    if (tipo && !tipo.requierePlaca) {
      placa.setValue('', { emitEvent: false });
      placa.clearValidators();
      placa.disable({ emitEvent: false });
    } else {
      placa.setValidators(VALIDADORES_PLACA);
      placa.enable({ emitEvent: false });
    }
    placa.updateValueAndValidity();
  }

  /** La placa se escribe siempre en mayúsculas y sin espacios. */
  aMayusculas(): void {
    const c = this.form.controls.placa;
    const v = (c.value ?? '').toUpperCase().replace(/\s+/g, '');
    if (v !== c.value) c.setValue(v);
  }

  /** ¿Mostrar el error de un campo? Solo después de que el usuario lo tocó. */
  invalido(campo: keyof typeof this.form.controls): boolean {
    const c = this.form.controls[campo];
    return c.invalid && (c.touched || c.dirty);
  }

  guardar(): void {
    if (this.form.invalid || this.guardando()) {
      this.form.markAllAsTouched();
      return;
    }
    this.guardando.set(true);
    this.errorGeneral.set(null);

    const v = this.form.getRawValue();
    const llevaPlaca = this.form.controls.placa.enabled;
    const datos: TicketRequest = {
      placa: llevaPlaca ? v.placa! : null,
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
        this.guardado.set({
          titulo: `${t.codigo} ${this.esEdicion ? 'actualizado' : 'registrado'}`,
          detalle: `${t.tipoVehiculoNombre} · ${t.placa ?? 'sin placa'}${this.esEdicion ? '' : ' · use este código para buscarlo'}`,
        });
        setTimeout(() => this.router.navigate(['/tickets']), this.esEdicion ? 1300 : 2200);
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
