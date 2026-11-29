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
import { AppelsParNiveau } from '../../core/models';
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
  standalone: true,
  imports: [ReactiveFormsModule, DecimalPipe, PastilleNiveauComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="entete"><h1>Rapports</h1></section>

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
