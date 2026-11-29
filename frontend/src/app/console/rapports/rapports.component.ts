import { DecimalPipe } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import {
  AbstractControl,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { finalize } from 'rxjs';
import { dateLocaleIso } from '../../core/date';
import { AppelsParNiveau, ResultatRapportQuotidien } from '../../core/models';
import { RapportService } from '../../core/rapport.service';
import { couleurNiveau } from '../../core/triage';
import { PastilleNiveauComponent } from '../partage/pastille-niveau.component';

/** Validateur de groupe : la date de fin ne peut pas précéder la date de début. */
const periodeValide: ValidatorFn = (groupe: AbstractControl): ValidationErrors | null => {
  const debut = groupe.get('debut')?.value as string;
  const fin = groupe.get('fin')?.value as string;
  return debut && fin && fin < debut ? { periodeInversee: true } : null;
};

/** Rapport des appels par niveau de triage sur une période. */
@Component({
  selector: 'app-rapports',
  imports: [ReactiveFormsModule, DecimalPipe, PastilleNiveauComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styles: `
    .etapes { list-style: none; display: flex; flex-wrap: wrap; gap: .6rem; padding: 0; margin: 0 0 1.2rem; }
    .etape { position: relative; display: flex; flex-direction: column; gap: .1rem; padding: .7rem .9rem; border-radius: 12px; background: #e3f5f1; min-width: 150px; }
    .etape.Choice { background: #eef2ff; }
    .etape.Succeed { background: #dcfce7; }
    .etape.echec { background: #fee2e2; }
    .etape small { font-size: .72rem; text-transform: uppercase; letter-spacing: .05em; color: var(--encre-douce); }
    .etape span { font-size: .82rem; }
    .csv { background: #0b2b33; color: #d1fae5; padding: .9rem; border-radius: 12px; font-size: .78rem; max-height: 260px; overflow: auto; }
  `,
  template: `
    <section class="entete"><h1>Rapports</h1></section>

    <section class="carte">
      <div class="entete">
        <div>
          <h2>Rapport quotidien serverless</h2>
          <p class="discret">Export du jour → Step Functions → Lambda ValiderExport → Lambda GenererRapport (simulation locale du même code Java).</p>
        </div>
        <div class="en-ligne">
          <input type="date" [value]="jourRapport()" (change)="jourRapport.set($any($event.target).value)" aria-label="Journée du rapport" />
          <button type="button" [disabled]="executionEnCours()" (click)="executer()">
            {{ executionEnCours() ? 'Exécution…' : 'Exécuter la machine à états' }}
          </button>
        </div>
      </div>
      @if (execution(); as x) {
        <ol class="etapes">
          @for (e of x.etapes; track $index) {
            <li [class]="'etape ' + e.type" [class.echec]="e.type === 'Fail'">
              <strong>{{ e.nom }}</strong><small>{{ e.type }}</small><span>{{ e.detail }}</span>
            </li>
          }
        </ol>
        @if (x.rapport; as r) {
          <div class="compteurs">
            <div><strong>{{ r.nombreRendezVous }}</strong><span>rendez-vous</span></div>
            @for (s of entrees(r.parStatut); track s[0]) { <div><strong>{{ s[1] }}</strong><span>{{ s[0] }}</span></div> }
            <div class="ko"><strong>{{ r.tauxAnnulation * 100 | number: '1.0-1' }} %</strong><span>taux d'annulation</span></div>
          </div>
          <div class="grille">
            <div>
              <h3>Par professionnel</h3>
              <table><tbody>
                @for (p of entrees(r.parProfessionnel); track p[0]) { <tr><td>{{ p[0] }}</td><td>{{ p[1] }}</td></tr> }
              </tbody></table>
            </div>
            <div>
              <h3>rapports/{{ r.date }}.csv</h3>
              <pre class="csv">{{ x.csv }}</pre>
            </div>
          </div>
        } @else {
          <p class="discret">{{ x.statut === 'AUCUN_RENDEZ_VOUS' ? 'Export valide mais vide : aucun rapport produit (état Succeed).' : x.erreur }}</p>
        }
      }
    </section>

    <form class="carte en-ligne" [formGroup]="periode" (ngSubmit)="charger()" novalidate>
      <label>Du <input type="date" formControlName="debut" /></label>
      <label>Au <input type="date" formControlName="fin" /></label>
      <button type="submit" [disabled]="periode.invalid || chargement()">Afficher</button>
      @if (periode.hasError('periodeInversee')) {
        <small class="erreur">La date de fin doit suivre la date de début.</small>
      }
    </form>

    <section class="carte">
      <h2>Appels par niveau</h2>
      <p class="discret">Total : {{ total() }} appel(s)</p>
      <table>
        <thead>
          <tr><th>Niveau</th><th>Nombre</th><th class="large">Répartition</th><th>Intervalle moyen entre appels</th></tr>
        </thead>
        <tbody>
          @for (ligne of lignes(); track ligne.niveau) {
            <tr>
              <td><app-pastille-niveau [niveau]="ligne.niveau" /></td>
              <td>{{ ligne.nombre }}</td>
              <td>
                <div class="barre-fond">
                  <div class="barre-valeur" [style.width.%]="ligne.pourcentage" [style.background]="couleur(ligne.niveau)"></div>
                </div>
                <small>{{ ligne.pourcentage | number: '1.0-1' }} %</small>
              </td>
              <td>
                @if (ligne.dureeMoyenneEntreAppelsMinutes !== null) {
                  {{ ligne.dureeMoyenneEntreAppelsMinutes | number: '1.0-1' }} min
                } @else {
                  <span class="discret">Non disponible</span>
                }
              </td>
            </tr>
          } @empty {
            <tr><td colspan="4" class="vide">Aucun appel sur cette période.</td></tr>
          }
        </tbody>
      </table>
    </section>
  `,
})
export class RapportsComponent {
  private readonly rapportService = inject(RapportService);
  private readonly fb = inject(NonNullableFormBuilder);

  readonly periode = this.fb.group(
    {
      debut: [premierDuMois(), Validators.required],
      fin: [dateLocaleIso(), Validators.required],
    },
    { validators: periodeValide },
  );

  readonly lignes = signal<AppelsParNiveau[]>([]);
  readonly chargement = signal(false);
  readonly total = computed(() => this.lignes().reduce((somme, l) => somme + l.nombre, 0));
  readonly couleur = couleurNiveau;

  readonly jourRapport = signal(dateLocaleIso());
  readonly execution = signal<ResultatRapportQuotidien | null>(null);
  readonly executionEnCours = signal(false);

  entrees(objet: Record<string, number>): [string, number][] {
    return Object.entries(objet);
  }

  executer(): void {
    this.executionEnCours.set(true);
    this.rapportService
      .quotidien(this.jourRapport())
      .pipe(finalize(() => this.executionEnCours.set(false)))
      .subscribe((resultat) => this.execution.set(resultat));
  }

  constructor() {
    this.charger();
  }

  charger(): void {
    if (this.periode.invalid) {
      return;
    }
    const { debut, fin } = this.periode.getRawValue();
    this.chargement.set(true);
    this.rapportService
      .appelsParNiveau(debut, fin)
      .pipe(finalize(() => this.chargement.set(false)))
      .subscribe((lignes) => this.lignes.set([...lignes].sort((a, b) => a.niveau - b.niveau)));
  }
}

function premierDuMois(): string {
  const maintenant = new Date();
  return dateLocaleIso(new Date(maintenant.getFullYear(), maintenant.getMonth(), 1));
}
