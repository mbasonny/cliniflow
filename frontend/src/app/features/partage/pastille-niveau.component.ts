import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { couleurNiveau, couleurTexteNiveau } from '../../core/triage';

/** Pastille colorée qui affiche un niveau de triage de 1 à 5. */
@Component({
  selector: 'app-pastille-niveau',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<span class="pastille" [style.background]="fond()" [style.color]="texte()">{{ niveau() }}</span>`,
})
export class PastilleNiveauComponent {
  readonly niveau = input.required<number>();
  protected readonly fond = computed(() => couleurNiveau(this.niveau()));
  protected readonly texte = computed(() => couleurTexteNiveau(this.niveau()));
}
