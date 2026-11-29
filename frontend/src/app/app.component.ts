import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
import { NotificationService } from './core/notification.service';

/** Coquille de l'application : barre de navigation, bandeau de notification et zone de contenu. */
@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="barre">
      <a class="marque" routerLink="/">CliniFlow <span>Administration</span></a>
      <nav>
        @if (auth.aUnDesRoles(['INFIRMIER', 'MEDECIN'])) {
          <a routerLink="/appels" routerLinkActive="actif">Appels</a>
        }
        <a routerLink="/patients" routerLinkActive="actif">Patients</a>
        <a routerLink="/rendez-vous" routerLinkActive="actif">Rendez-vous</a>
        @if (auth.aUnDesRoles(['INFIRMIER', 'MEDECIN'])) {
          <a routerLink="/triage" routerLinkActive="actif">Triage</a>
        }
        @if (auth.aUnDesRoles(['ADMIN', 'MEDECIN'])) {
          <a routerLink="/rapports" routerLinkActive="actif">Rapports</a>
        }
        @if (auth.aRole('ADMIN')) {
          <a routerLink="/migration" routerLinkActive="actif">Migration</a>
        }
      </nav>
      @if (auth.utilisateur(); as utilisateur) {
        <div class="session">
          <span>{{ utilisateur.nomComplet }}</span>
          <button type="button" class="secondaire" (click)="auth.deconnexion()">Déconnexion</button>
        </div>
      }
    </header>

    @if (notifications.courante(); as notification) {
      <div class="bandeau" [class]="notification.type" role="status">
        <span>{{ notification.message }}</span>
        <button type="button" aria-label="Fermer" (click)="notifications.fermer()">×</button>
      </div>
    }

    <main class="contenu">
      <router-outlet />
    </main>
  `,
})
export class AppComponent {
  protected readonly auth = inject(AuthService);
  protected readonly notifications = inject(NotificationService);
}
