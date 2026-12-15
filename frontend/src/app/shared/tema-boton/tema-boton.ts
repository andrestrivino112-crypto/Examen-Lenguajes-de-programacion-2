import { Component, computed, inject } from '@angular/core';
import { TemaService } from '../../core/tema/tema.service';

/** Botón para cambiar entre modo oscuro y modo claro. */
@Component({
  selector: 'app-tema-boton',
  template: `
    <button type="button" class="btn btn--chico tema-boton" (click)="tema.alternar()"
            [attr.aria-label]="etiqueta()" [title]="etiqueta()">
      <svg viewBox="0 0 20 20" aria-hidden="true">
        @if (tema.tema() === 'oscuro') {
          <!-- sol de trazos rectos -->
          <rect x="7" y="7" width="6" height="6" />
          <path d="M10 1v3M10 16v3M1 10h3M16 10h3M3.6 3.6l2.1 2.1M14.3 14.3l2.1 2.1M3.6 16.4l2.1-2.1M14.3 5.7l2.1-2.1" />
        } @else {
          <!-- luna poligonal -->
          <polygon points="12,2 7,4 5,9 6,14 10,17 15,17 18,14 12,13 9,10 9,6" />
        }
      </svg>
      <span>{{ tema.tema() === 'oscuro' ? 'Claro' : 'Oscuro' }}</span>
    </button>
  `,
})
export class TemaBoton {
  protected readonly tema = inject(TemaService);
  protected readonly etiqueta = computed(() =>
    this.tema.tema() === 'oscuro' ? 'Cambiar a modo claro' : 'Cambiar a modo oscuro',
  );
}
