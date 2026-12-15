import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CargaSoapResultado } from './carga-soap.models';
import { CargaSoapService } from './carga-soap.service';
import { leerTicketsCsv } from './carga-soap.utils';

function fechaEjemplo(): string {
  const fecha = new Date(Date.now() - 60_000);
  fecha.setMinutes(fecha.getMinutes() - fecha.getTimezoneOffset());
  return fecha.toISOString().slice(0, 19);
}

@Component({
  selector: 'app-carga-masiva-soap',
  imports: [RouterLink],
  templateUrl: './carga-masiva.html',
})
export class CargaMasivaSoap {
  private readonly servicio = inject(CargaSoapService);

  protected readonly csv = signal('');
  protected readonly archivo = signal('');
  protected readonly enviando = signal(false);
  protected readonly error = signal<string | null>(null);
  protected readonly resultado = signal<CargaSoapResultado | null>(null);
  protected readonly lectura = computed(() => leerTicketsCsv(this.csv()));
  protected readonly vistaPrevia = computed(() => this.lectura().tickets.slice(0, 5));

  protected actualizarCsv(evento: Event): void {
    this.csv.set((evento.target as HTMLTextAreaElement).value);
    this.archivo.set('');
    this.error.set(null);
    this.resultado.set(null);
  }

  protected cargarArchivo(evento: Event): void {
    const entrada = evento.target as HTMLInputElement;
    const archivo = entrada.files?.[0];
    if (!archivo) return;

    this.archivo.set(archivo.name);
    this.error.set(null);
    this.resultado.set(null);
    void archivo.text().then(
      (contenido) => this.csv.set(contenido),
      () => this.error.set('No se pudo leer el archivo seleccionado.'),
    );
  }

  protected usarEjemplo(): void {
    const fecha = fechaEjemplo();
    this.csv.set(
      `placa,fechaIngreso,horas,estado,tipoVehiculoId\n` +
        `ZZZ-9876,${fecha},1.5,CERRADO,1\n` +
        `,${fecha},0,ABIERTO,5`,
    );
    this.archivo.set('');
    this.error.set(null);
    this.resultado.set(null);
  }

  protected enviar(): void {
    const lectura = this.lectura();
    if (this.enviando() || lectura.errores.length || !lectura.tickets.length) return;

    this.error.set(null);
    this.resultado.set(null);
    this.enviando.set(true);
    this.servicio.enviar(lectura.tickets).subscribe({
      next: (resultado) => this.resultado.set(resultado),
      error: (error: unknown) => {
        this.error.set(error instanceof Error ? error.message : 'No se pudo enviar la carga SOAP.');
        this.enviando.set(false);
      },
      complete: () => this.enviando.set(false),
    });
  }
}
