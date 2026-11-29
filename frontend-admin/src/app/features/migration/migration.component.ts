import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { MigrationService } from '../../core/migration.service';
import { RapportMigration } from '../../core/models';

/** Taille maximale acceptée côté client, pour éviter un envoi inutile. */
const TAILLE_MAXIMALE_OCTETS = 10 * 1024 * 1024;

/** Import de patients depuis un fichier CSV exporté de l'ancienne base Access. */
@Component({
  selector: 'app-migration',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="entete"><h1>Migration des patients</h1></section>

    <section class="carte">
      <p>
        Fichier CSV exporté d'Access, séparateur point-virgule, encodage UTF-8. Colonnes attendues :
        <code>NOM;PRENOM;DATE_NAISSANCE;NO_RAMQ;COURRIEL;TELEPHONE;LANGUE</code>.
      </p>
      <div class="en-ligne">
        <input type="file" accept=".csv,text/csv" (change)="choisir($event)" />
        <button type="button" [disabled]="!fichier() || envoi()" (click)="televerser()">
          {{ envoi() ? 'Import en cours...' : 'Importer' }}
        </button>
      </div>
      @if (erreurFichier()) { <small class="erreur">{{ erreurFichier() }}</small> }
    </section>

    @if (rapport(); as r) {
      <section class="carte">
        <h2>Rapport d'import</h2>
        <div class="compteurs">
          <div><strong>{{ r.lignesLues }}</strong><span>lignes lues</span></div>
          <div class="ok"><strong>{{ r.importees }}</strong><span>importées</span></div>
          <div class="ko"><strong>{{ r.rejetees }}</strong><span>rejetées</span></div>
        </div>
        @if (r.erreurs.length > 0) {
          <table>
            <thead><tr><th>Ligne</th><th>Message</th></tr></thead>
            <tbody>
              @for (erreur of r.erreurs; track erreur.ligne + erreur.message) {
                <tr><td>{{ erreur.ligne }}</td><td>{{ erreur.message }}</td></tr>
              }
            </tbody>
          </table>
        }
      </section>
    }
  `,
})
export class MigrationComponent {
  private readonly migrationService = inject(MigrationService);

  readonly fichier = signal<File | null>(null);
  readonly erreurFichier = signal<string | null>(null);
  readonly envoi = signal(false);
  readonly rapport = signal<RapportMigration | null>(null);

  choisir(evenement: Event): void {
    const champ = evenement.target as HTMLInputElement;
    const fichier = champ.files?.item(0) ?? null;
    this.erreurFichier.set(null);
    this.rapport.set(null);
    if (fichier && !fichier.name.toLowerCase().endsWith('.csv')) {
      this.erreurFichier.set('Seuls les fichiers .csv sont acceptés.');
      this.fichier.set(null);
      return;
    }
    if (fichier && fichier.size > TAILLE_MAXIMALE_OCTETS) {
      this.erreurFichier.set('Le fichier dépasse 10 Mo.');
      this.fichier.set(null);
      return;
    }
    this.fichier.set(fichier);
  }

  televerser(): void {
    const fichier = this.fichier();
    if (!fichier) {
      return;
    }
    this.envoi.set(true);
    this.migrationService
      .importerPatients(fichier)
      .pipe(finalize(() => this.envoi.set(false)))
      .subscribe((rapport) => this.rapport.set(rapport));
  }
}
