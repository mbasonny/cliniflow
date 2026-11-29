import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { LogoComponent } from '../core/logo.component';

interface Entree {
  lien: string;
  libelle: string;
  icone: string;
  roles?: readonly string[];
}

const ENTREES: readonly Entree[] = [
  { lien: '/console', libelle: 'Tableau de bord', icone: 'M4 13h6V4H4zm10 7h6v-9h-6zM4 20h6v-4H4zm10-11h6V4h-6z' },
  { lien: '/console/appels', libelle: 'Appels 8-1-1', icone: 'M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2', roles: ['INFIRMIER', 'MEDECIN'] },
  { lien: '/console/triage', libelle: 'Triage', icone: 'M3 12h4l3-7 4 14 3-7h4', roles: ['INFIRMIER', 'MEDECIN'] },
  { lien: '/console/patients', libelle: 'Patients', icone: 'M16 20v-1a4 4 0 0 0-4-4H7a4 4 0 0 0-4 4v1M9.5 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7M21 20v-1a4 4 0 0 0-3-3.9M16 4.1a3.5 3.5 0 0 1 0 6.8' },
  { lien: '/console/rendez-vous', libelle: 'Rendez-vous', icone: 'M3 5h18v16H3zM16 3v4M8 3v4M3 11h18' },
  { lien: '/console/avis', libelle: 'Avis aux patients', icone: 'M4 5h16v11H8l-4 4zM8 10h8', roles: ['ACCUEIL', 'MEDECIN', 'ADMIN'] },
  { lien: '/console/rapports', libelle: 'Rapports', icone: 'M4 20V10m6 10V4m6 16v-7m4 7H2', roles: ['ADMIN', 'MEDECIN'] },
  { lien: '/console/migration', libelle: 'Migration Access', icone: 'M12 3c4 0 7 1.3 7 3s-3 3-7 3-7-1.3-7-3 3-3 7-3M5 6v12c0 1.7 3 3 7 3s7-1.3 7-3V6', roles: ['ADMIN'] },
];

/** Coquille de la console du personnel : navigation latérale filtrée par rôle. */
@Component({
  selector: 'app-console-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, LogoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="coquille">
      <aside class="laterale">
        <a routerLink="/" class="marque"><app-logo [clair]="true" [taille]="32" /></a>
        <span class="zone">Console du personnel</span>
        <nav>
          @for (e of entrees(); track e.lien) {
            <a [routerLink]="e.lien" routerLinkActive="actif" [routerLinkActiveOptions]="{ exact: e.lien === '/console' }">
              <svg viewBox="0 0 24 24" aria-hidden="true"><path [attr.d]="e.icone" /></svg>
              {{ e.libelle }}
            </a>
          }
        </nav>
        <a class="api" href="/swagger-ui.html" target="_blank" rel="noopener">API · Swagger UI ↗</a>
      </aside>
      <div class="principal">
        <header class="barre">
          <span class="discret">Clinique de démonstration · données fictives</span>
          @if (auth.utilisateur(); as u) {
            <div class="session">
              <span class="avatar">{{ initiales() }}</span>
              <span class="identite"><strong>{{ u.nomComplet }}</strong><small>{{ u.roles.join(', ') }}</small></span>
              <button type="button" class="secondaire" (click)="auth.deconnexion()">Déconnexion</button>
            </div>
          }
        </header>
        <main class="contenu"><router-outlet /></main>
      </div>
    </div>
  `,
  styles: `
    .coquille { display: grid; grid-template-columns: 250px 1fr; min-height: 100vh; }
    .laterale { background: linear-gradient(180deg, #0b2b33, #0b3c49); color: #fff; padding: 1.2rem .9rem; display: flex; flex-direction: column; gap: .4rem; position: sticky; top: 0; height: 100vh; }
    .marque { text-decoration: none; padding: .2rem .5rem .6rem; }
    .zone { font-size: .72rem; text-transform: uppercase; letter-spacing: .08em; color: rgba(255,255,255,.5); padding: 0 .6rem .6rem; }
    nav { display: flex; flex-direction: column; gap: .15rem; flex: 1; }
    nav a { display: flex; align-items: center; gap: .7rem; color: rgba(255,255,255,.78); text-decoration: none; padding: .6rem .7rem; border-radius: 10px; font-weight: 500; }
    nav a:hover { background: rgba(255,255,255,.07); color: #fff; }
    nav a.actif { background: rgba(94,234,212,.14); color: #fff; box-shadow: inset 3px 0 0 #5eead4; }
    nav svg { width: 19px; height: 19px; fill: none; stroke: currentColor; stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round; flex-shrink: 0; }
    .api { color: #5eead4; font-size: .85rem; text-decoration: none; padding: .6rem .7rem; }
    .principal { min-width: 0; }
    .barre { display: flex; align-items: center; justify-content: space-between; gap: 1rem; padding: .8rem 2rem; background: #fff; border-bottom: 1px solid var(--bordure); position: sticky; top: 0; z-index: 5; }
    .session { display: flex; align-items: center; gap: .7rem; }
    .avatar { width: 36px; height: 36px; border-radius: 10px; background: var(--sarcelle); color: #fff; display: grid; place-items: center; font-weight: 800; font-size: .85rem; }
    .identite { display: flex; flex-direction: column; line-height: 1.2; }
    .identite small { color: var(--encre-douce); font-size: .75rem; }
    .contenu { padding: 1.8rem 2rem 3rem; max-width: 1400px; }
    @media (max-width: 900px) {
      .coquille { grid-template-columns: 1fr; }
      .laterale { position: static; height: auto; }
      nav { flex-direction: row; flex-wrap: wrap; }
      .contenu { padding: 1.2rem; }
    }
  `,
})
export class ConsoleShellComponent {
  protected readonly auth = inject(AuthService);
  protected readonly entrees = computed(() => {
    this.auth.utilisateur();
    return ENTREES.filter((e) => !e.roles || this.auth.aUnDesRoles(e.roles));
  });
  protected readonly initiales = computed(() =>
    (this.auth.utilisateur()?.nomComplet ?? '?')
      .split(/\s+/)
      .filter((m) => m.length > 2 || /^[A-Z]/.test(m))
      .slice(-2)
      .map((m) => m[0])
      .join('')
      .toUpperCase(),
  );
}
