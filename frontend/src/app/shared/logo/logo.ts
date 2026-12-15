import { Component, input } from '@angular/core';

/**
 * Emblema del sistema: escudo hexagonal con una "P" de trazos rectos, una pluma de parqueadero
 * con franjas de advertencia y un indicador encendido. Solo polígonos: nada redondeado.
 */
@Component({
  selector: 'app-logo',
  host: { class: 'logo', '[style.width.px]': 'tamano()', '[class.logo--animado]': 'animado()' },
  template: `
    <svg viewBox="0 0 64 72" role="img" aria-label="Logo Parqueadero">
      <defs>
        <clipPath id="logo-hex"><polygon points="32,9 55,22 55,50 32,63 9,50 9,22" /></clipPath>
        <pattern id="logo-franjas" width="6" height="6" patternUnits="userSpaceOnUse" patternTransform="rotate(45)">
          <rect width="3" height="6" class="logo__franja" />
        </pattern>
      </defs>
      <polygon class="logo__marco" points="32,2 61,18.5 61,53.5 32,70 3,53.5 3,18.5" />
      <polygon class="logo__fondo" points="32,9 55,22 55,50 32,63 9,50 9,22" />
      <g clip-path="url(#logo-hex)">
        <polygon class="logo__corte" points="9,40 55,26 55,32 9,46" />
        <rect class="logo__cinta" x="9" y="52" width="46" height="12" fill="url(#logo-franjas)" />
      </g>
      <path class="logo__p" fill-rule="evenodd"
            d="M21 17 H38 L45 24 V33 L38 40 H29 V51 H21 Z M29 24 V33 H35 L37.5 30.5 V26.5 L35 24 Z" />
      <polygon class="logo__pluma" points="40,47 58,41 58,44 40,50" />
      <rect class="logo__led" x="46" y="12" width="5" height="5" />
    </svg>
  `,
})
export class Logo {
  readonly tamano = input(48);
  readonly animado = input(true);
}
