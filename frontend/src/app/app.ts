import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth/auth.service';
import { TemaService } from './core/tema/tema.service';
import { Auto } from './shared/auto/auto';
import { BuscarCodigo } from './shared/buscar-codigo/buscar-codigo';
import { Logo } from './shared/logo/logo';
import { TemaBoton } from './shared/tema-boton/tema-boton';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, DatePipe, Auto, Logo, TemaBoton, BuscarCodigo],
  templateUrl: './app.html',
})
export class App {
  protected readonly auth = inject(AuthService);

  /** Reloj del sistema en la barra superior. */
  protected readonly ahora = signal(new Date());

  constructor() {
    inject(TemaService); // aplica el tema guardado desde el arranque
    const id = setInterval(() => this.ahora.set(new Date()), 1000);
    inject(DestroyRef).onDestroy(() => clearInterval(id));
  }
}
