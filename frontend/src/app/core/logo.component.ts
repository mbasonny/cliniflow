import { ChangeDetectionStrategy, Component, input } from '@angular/core';

/** Logo CliniFlow : un tracé de pouls qui devient un flux, et le point d'arrivée (le patient pris en charge). */
@Component({
  selector: 'app-logo',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <span class="logo" [class.clair]="clair()">
      <svg [attr.width]="taille()" [attr.height]="taille()" viewBox="0 0 48 48" aria-hidden="true">
        <defs>
          <linearGradient id="cf-fond" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stop-color="#0E7C7B" />
            <stop offset="1" stop-color="#0B3C49" />
          </linearGradient>
        </defs>
        <rect x="2" y="2" width="44" height="44" rx="13" fill="url(#cf-fond)" />
        <path d="M9 26h7.5l3.5-8.5 5.5 15 4-10.5H34" fill="none" stroke="#fff" stroke-width="3.4"
              stroke-linecap="round" stroke-linejoin="round" />
        <circle cx="38.5" cy="22" r="3.6" fill="#5EEAD4" />
      </svg>
      @if (texte()) {
        <span class="mot">Clini<b>Flow</b></span>
      }
    </span>
  `,
  styles: `
    .logo { display: inline-flex; align-items: center; gap: .55rem; }
    .mot { font-family: var(--police-titre); font-weight: 700; font-size: 1.3rem; letter-spacing: -.02em; color: var(--encre); }
    .mot b { color: var(--sarcelle); font-weight: 800; }
    .clair .mot { color: #fff; }
    .clair .mot b { color: #5EEAD4; }
  `,
})
export class LogoComponent {
  readonly taille = input(36);
  readonly texte = input(true);
  readonly clair = input(false);
}
