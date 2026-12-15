import { DatePipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { RouterLink, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth/auth.service';
import { Auto } from './shared/auto/auto';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, DatePipe, Auto],
  templateUrl: './app.html',
})
export class App {
  protected readonly auth = inject(AuthService);

  /** Reloj del sistema en la barra superior. */
  protected readonly ahora = signal(new Date());

  constructor() {
    const id = setInterval(() => this.ahora.set(new Date()), 1000);
    inject(DestroyRef).onDestroy(() => clearInterval(id));
  }
}
