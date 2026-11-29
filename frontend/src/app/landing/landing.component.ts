import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { I18nService } from '../core/i18n.service';
import { LogoComponent } from '../core/logo.component';

interface CompteDemo {
  nom: string;
  role: string;
  description: 'demo.admin' | 'demo.medecin' | 'demo.infirmier' | 'demo.accueil' | 'demo.patient';
  initiales: string;
}

/** Page d'accueil publique : proposition de valeur, fonctionnalités, parcours et accès aux comptes de démonstration. */
@Component({
  selector: 'app-landing',
  imports: [RouterLink, LogoComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './landing.component.html',
  styleUrl: './landing.component.scss',
})
export class LandingComponent {
  protected readonly i18n = inject(I18nService);
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly motDePasse = 'Demo123!';

  protected readonly comptes: readonly CompteDemo[] = [
    { nom: 'infirmier.demo', role: 'INFIRMIER', description: 'demo.infirmier', initiales: 'LB' },
    { nom: 'medecin.demo', role: 'MEDECIN', description: 'demo.medecin', initiales: 'CM' },
    { nom: 'accueil.demo', role: 'ACCUEIL', description: 'demo.accueil', initiales: 'NP' },
    { nom: 'admin.demo', role: 'ADMIN', description: 'demo.admin', initiales: 'AA' },
    { nom: 'patient.demo', role: 'PATIENT', description: 'demo.patient', initiales: 'JT' },
  ];

  protected readonly fonctions = [
    { icone: 'telephone', titre: 'f1.titre', texte: 'f1.texte' },
    { icone: 'agenda', titre: 'f2.titre', texte: 'f2.texte' },
    { icone: 'message', titre: 'f3.titre', texte: 'f3.texte' },
    { icone: 'langues', titre: 'f4.titre', texte: 'f4.texte' },
    { icone: 'nuage', titre: 'f5.titre', texte: 'f5.texte' },
    { icone: 'migration', titre: 'f6.titre', texte: 'f6.texte' },
  ] as const;

  protected readonly etapes = [
    { titre: 'p1', detail: 'p1.d' },
    { titre: 'p2', detail: 'p2.d' },
    { titre: 'p3', detail: 'p3.d' },
    { titre: 'p4', detail: 'p4.d' },
    { titre: 'p5', detail: 'p5.d' },
  ] as const;

  protected readonly pile = [
    'Java 21', 'Spring Boot 3.4', 'Angular 19', 'PostgreSQL 17', 'Flyway', 'Redis', 'Kafka', 'Keycloak',
    'AWS Lambda', 'Step Functions', 'Kubernetes', 'Argo CD', 'Prometheus', 'Grafana', 'ELK', 'Cucumber', 'Testcontainers',
  ];

  protected utiliser(compte: CompteDemo): void {
    void this.router.navigate(['/connexion'], { queryParams: { utilisateur: compte.nom } });
  }

  protected entrer(cible: 'console' | 'portail'): void {
    if (this.auth.connecte()) {
      void this.router.navigateByUrl(this.auth.accueil());
      return;
    }
    void this.router.navigate(['/connexion'], {
      queryParams: { utilisateur: cible === 'portail' ? 'patient.demo' : 'infirmier.demo' },
    });
  }
}
