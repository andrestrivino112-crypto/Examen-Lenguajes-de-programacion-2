import { Component, computed, input } from '@angular/core';

/** Velocímetro de 180°: la aguja marca un porcentaje (0 a 100) con transición. */
@Component({
  selector: 'app-medidor',
  host: { class: 'medidor' },
  template: `
    <svg viewBox="0 0 120 70" aria-hidden="true">
      <path class="medidor__arco" d="M10 62 A50 50 0 0 1 110 62" />
      <path class="medidor__valor" d="M10 62 A50 50 0 0 1 110 62" pathLength="100"
            [style.stroke-dasharray]="porcentaje() + ' 100'" />
      @for (m of marcas; track m) {
        <line class="medidor__marca" x1="60" y1="16" x2="60" y2="22" [attr.transform]="'rotate(' + m + ' 60 62)'" />
      }
      <g class="medidor__aguja" [style.transform]="'rotate(' + angulo() + 'deg)'">
        <polygon points="58,62 60,20 62,62" />
      </g>
      <rect class="medidor__eje" x="56" y="58" width="8" height="8" />
    </svg>
    <div class="medidor__lectura">{{ porcentaje() }}<small>%</small></div>
    <div class="medidor__titulo">{{ titulo() }}</div>
  `,
})
export class Medidor {
  readonly valor = input(0);
  readonly titulo = input('');
  protected readonly marcas = [-90, -60, -30, 0, 30, 60, 90];
  protected readonly porcentaje = computed(() => Math.round(Math.min(100, Math.max(0, this.valor()))));
  protected readonly angulo = computed(() => -90 + this.porcentaje() * 1.8);
}
