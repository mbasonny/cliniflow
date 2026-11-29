import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { LogoComponent } from '../core/logo.component';

/** Page affichée lorsque le garde de rôle refuse la navigation. */
@Component({
  selector: 'app-acces-refuse',
  imports: [RouterLink, LogoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main class="page-centree">
      <section class="carte etroite">
        <app-logo />
        <h1>Accès refusé</h1>
        <p>Votre rôle ne permet pas d'accéder à cette section.</p>
        <a class="bouton" [routerLink]="auth.connecte() ? auth.accueil() : '/'">Revenir à mon espace</a>
      </section>
    </main>
  `,
})
export class AccesRefuseComponent {
  protected readonly auth = inject(AuthService);
}
