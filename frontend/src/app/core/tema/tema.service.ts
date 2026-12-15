import { Injectable, effect, signal } from '@angular/core';

export type Tema = 'oscuro' | 'claro';
const CLAVE_TEMA = 'parqueadero.tema';

/** Modo oscuro / claro. Se recuerda en el navegador; la primera vez sigue al sistema operativo. */
@Injectable({ providedIn: 'root' })
export class TemaService {
  readonly tema = signal<Tema>(this.inicial());

  constructor() {
    effect(() => {
      const t = this.tema();
      document.documentElement.dataset['tema'] = t;
      document.querySelector('meta[name="theme-color"]')?.setAttribute('content', t === 'claro' ? '#f3eee6' : '#07050b');
      localStorage.setItem(CLAVE_TEMA, t);
    });
  }

  alternar(): void {
    this.tema.update((t) => (t === 'oscuro' ? 'claro' : 'oscuro'));
  }

  private inicial(): Tema {
    const guardado = localStorage.getItem(CLAVE_TEMA);
    if (guardado === 'claro' || guardado === 'oscuro') return guardado;
    return matchMedia('(prefers-color-scheme: light)').matches ? 'claro' : 'oscuro';
  }
}
