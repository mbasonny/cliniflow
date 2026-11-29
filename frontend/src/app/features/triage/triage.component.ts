import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { EvaluationTriageRequest, EvaluationTriageResponse } from '../../core/models';
import { couleurNiveau, couleurTexteNiveau, creerFormulaireSignesVitaux, libelleOrientation } from '../../core/triage';
import { TriageService } from '../../core/triage.service';
import { SignesVitauxComponent } from '../partage/signes-vitaux.component';

/** Évaluation de triage ponctuelle à partir des signes vitaux. */
@Component({
  selector: 'app-triage',
  standalone: true,
  imports: [ReactiveFormsModule, SignesVitauxComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <section class="entete"><h1>Triage</h1></section>

    <form class="carte" [formGroup]="formulaire" (ngSubmit)="evaluer()" novalidate>
      <app-signes-vitaux [groupe]="formulaire" />
      <div class="actions">
        <button type="submit" [disabled]="enCours()">{{ enCours() ? 'Évaluation...' : 'Évaluer' }}</button>
        <button type="button" class="secondaire" (click)="reinitialiser()">Réinitialiser</button>
      </div>
    </form>

    @if (resultat(); as r) {
      <section class="carte resultat" [style.border-left-color]="couleur()">
        <div class="niveau" [style.background]="couleur()" [style.color]="couleurTexte()">
          <span>Niveau</span><strong>{{ r.niveau }}</strong>
        </div>
        <div>
          <h2>{{ r.libelle }}</h2>
          <p><strong>Orientation :</strong> {{ orientation() }}</p>
          <p><strong>Délai maximal :</strong> {{ r.delaiMaximalMinutes }} minutes</p>
          <p><strong>Stratégie :</strong> {{ r.strategie }}</p>
          @if (r.raisons.length > 0) {
            <h3>Raisons</h3>
            <ul>
              @for (raison of r.raisons; track $index) { <li>{{ raison }}</li> }
            </ul>
          }
        </div>
      </section>
    }
  `,
})
export class TriageComponent {
  private readonly triageService = inject(TriageService);
  private readonly fb = inject(NonNullableFormBuilder);

  readonly formulaire = creerFormulaireSignesVitaux(this.fb);
  readonly resultat = signal<EvaluationTriageResponse | null>(null);
  readonly enCours = signal(false);

  readonly couleur = computed(() => couleurNiveau(this.resultat()?.niveau ?? 0));
  readonly couleurTexte = computed(() => couleurTexteNiveau(this.resultat()?.niveau ?? 0));
  readonly orientation = computed(() => {
    const r = this.resultat();
    return r ? libelleOrientation(r.orientation) : '';
  });

  evaluer(): void {
    if (this.formulaire.invalid) {
      this.formulaire.markAllAsTouched();
      return;
    }
    // Après validation, les champs requis ne peuvent plus être nuls : l'assertion de type est sûre.
    const demande = this.formulaire.getRawValue() as EvaluationTriageRequest;
    this.enCours.set(true);
    this.triageService
      .evaluer(demande)
      .pipe(finalize(() => this.enCours.set(false)))
      .subscribe((resultat) => this.resultat.set(resultat));
  }

  reinitialiser(): void {
    this.formulaire.reset();
    this.resultat.set(null);
  }
}
