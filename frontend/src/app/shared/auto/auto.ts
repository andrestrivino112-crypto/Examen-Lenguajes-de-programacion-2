import { Component, input } from '@angular/core';

/**
 * Auto en SVG de líneas rectas (sin curvas, como el resto de la interfaz).
 * Las ruedas giran cuando [rodando]="true". El color se hereda de "color".
 */
@Component({
  selector: 'app-auto',
  host: { class: 'auto', '[class.auto--rodando]': 'rodando()', '[style.color]': 'color()', '[style.width.px]': 'ancho()' },
  template: `
    <svg viewBox="0 0 120 50" aria-hidden="true">
      <polygon class="auto__carroceria" points="6,36 10,24 36,21 50,9 86,9 100,21 113,24 115,36" />
      <polygon class="auto__vidrio" points="53,12 67,12 67,20 42,20" />
      <polygon class="auto__vidrio" points="71,12 84,12 95,20 71,20" />
      <rect class="auto__faro" x="108" y="25" width="6" height="4" />
      <rect class="auto__stop" x="6" y="26" width="4" height="4" />
      <line class="auto__franja" x1="14" y1="29" x2="104" y2="29" />
      <g class="auto__rueda"><circle cx="31" cy="37" r="8.5" /><path d="M31 29.5 V44.5 M23.5 37 H38.5" /></g>
      <g class="auto__rueda"><circle cx="91" cy="37" r="8.5" /><path d="M91 29.5 V44.5 M83.5 37 H98.5" /></g>
    </svg>
  `,
})
export class Auto {
  readonly color = input('var(--orange)');
  readonly ancho = input(96);
  readonly rodando = input(true);
}
