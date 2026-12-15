import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { mensajeDeError } from '../../core/models/api-error';
import { Auto } from '../../shared/auto/auto';
import { Logo } from '../../shared/logo/logo';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, Auto, Logo],
  templateUrl: './login.html',
})
export class Login {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly enviando = signal(false);
  /** true = la pluma se levanta y el auto entra (animación antes de navegar). */
  protected readonly plumaAbierta = signal(false);
  protected readonly error = signal<{ status: number; mensaje: string } | null>(null);
  protected readonly sesionExpirada =
    inject(ActivatedRoute).snapshot.queryParamMap.get('motivo') === 'expirada';

  protected readonly form = this.fb.nonNullable.group({
    username: ['', [Validators.required, Validators.maxLength(50), Validators.pattern(/^\S+$/)]],
    password: ['', [Validators.required, Validators.maxLength(72)]],
  });

  ingresar(): void {
    if (this.form.invalid || this.enviando()) return;
    this.enviando.set(true);
    this.error.set(null);
    const { username, password } = this.form.getRawValue();
    this.auth.login({ username: username.trim(), password }).subscribe({
      next: () => {
        this.plumaAbierta.set(true);
        // destino fijo: nunca se toma de la URL (sin redirección abierta)
        setTimeout(() => this.router.navigate(['/tickets']), 1300);
      },
      error: (err) => {
        this.error.set({ status: err.status, mensaje: mensajeDeError(err) });
        this.enviando.set(false);
      },
    });
  }
}
