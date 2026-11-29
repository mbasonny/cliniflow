import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';
import { ETATS_CONSCIENCE, FormulaireSignesVitaux } from '../../core/triage';

/**
 * Champs des signes vitaux, réutilisés par la page de triage et par la consignation d'un appel.
 * Le groupe de contrôles est fourni par le parent, qui reste propriétaire de l'état du formulaire.
 */
@Component({
  selector: 'app-signes-vitaux',
  standalone: true,
  imports: [ReactiveFormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <fieldset class="grille" [formGroup]="groupe()">
      <legend>Signes vitaux</legend>
      <label>
        Âge (ans)
        <input type="number" formControlName="age" min="0" max="120" />
        @if (invalide('age')) { <small class="erreur">Entre 0 et 120 ans.</small> }
      </label>
      <label>
        Fréquence cardiaque (bpm)
        <input type="number" formControlName="frequenceCardiaque" min="20" max="250" />
        @if (invalide('frequenceCardiaque')) { <small class="erreur">Entre 20 et 250 bpm.</small> }
      </label>
      <label>
        Saturation en oxygène (%)
        <input type="number" formControlName="saturationOxygene" min="50" max="100" />
        @if (invalide('saturationOxygene')) { <small class="erreur">Entre 50 et 100 %.</small> }
      </label>
      <label>
        Température (°C)
        <input type="number" step="0.1" formControlName="temperature" min="30" max="45" />
        @if (invalide('temperature')) { <small class="erreur">Entre 30 et 45 °C.</small> }
      </label>
      <label>
        Douleur (0 à 10)
        <input type="number" formControlName="douleur" min="0" max="10" />
        @if (invalide('douleur')) { <small class="erreur">Entre 0 et 10.</small> }
      </label>
      <label>
        État de conscience
        <select formControlName="etatConscience">
          @for (etat of etats; track etat.valeur) {
            <option [value]="etat.valeur">{{ etat.libelle }}</option>
          }
        </select>
      </label>
    </fieldset>
  `,
})
export class SignesVitauxComponent {
  readonly groupe = input.required<FormulaireSignesVitaux>();
  protected readonly etats = ETATS_CONSCIENCE;

  protected invalide(champ: keyof FormulaireSignesVitaux['controls']): boolean {
    const controle = this.groupe().controls[champ];
    return controle.invalid && (controle.touched || controle.dirty);
  }
}
