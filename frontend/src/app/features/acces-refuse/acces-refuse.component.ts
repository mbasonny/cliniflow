import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterLink } from '@angular/router';

/** Page affichée lorsque le garde de rôle refuse la navigation. */
@Component({
  selector: 'app-acces-refuse',
  standalone: true,
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="carte">
      <h1>Accès refusé</h1>
      <p>Votre rôle ne permet pas d'accéder à cette section.</p>
      <a routerLink="/patients">Retour à la liste des patients</a>
    </section>
  `,
})
export class AccesRefuseComponent {}
