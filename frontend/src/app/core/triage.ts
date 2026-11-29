import { FormControl, FormGroup, NonNullableFormBuilder, Validators } from '@angular/forms';
import { EtatConscience, Orientation } from './models';

/**
 * Couleur conventionnelle associée à chaque niveau de l'ÉTG.
 * Fonction pure, facile à tester sans Angular.
 */
export function couleurNiveau(niveau: number): string {
  switch (niveau) {
    case 1:
      return '#1d4ed8'; // Réanimation : bleu.
    case 2:
      return '#dc2626'; // Très urgent : rouge.
    case 3:
      return '#ca8a04'; // Urgent : jaune.
    case 4:
      return '#16a34a'; // Moins urgent : vert.
    case 5:
      return '#e2e8f0'; // Non urgent : blanc cassé, visible sur fond blanc.
    default:
      return '#6b7280'; // Niveau inconnu : gris.
  }
}

/** Couleur du texte lisible sur la pastille du niveau. */
export function couleurTexteNiveau(niveau: number): string {
  return niveau === 3 || niveau === 5 ? '#111827' : '#ffffff';
}

/** Libellé français d'une orientation. */
export function libelleOrientation(orientation: Orientation): string {
  const libelles: Record<Orientation, string> = {
    APPEL_911: 'Composer le 9-1-1 immédiatement',
    URGENCE: "Se présenter à l'urgence",
    CONSULTATION_24_48H: 'Consulter un professionnel dans les 24 à 48 heures',
    AUTOSOINS: 'Autosoins à domicile, rappeler au besoin',
  };
  return libelles[orientation];
}

export const ETATS_CONSCIENCE: readonly { valeur: EtatConscience; libelle: string }[] = [
  { valeur: 'ALERTE', libelle: 'Alerte' },
  { valeur: 'CONFUS', libelle: 'Confus' },
  { valeur: 'INCONSCIENT', libelle: 'Inconscient' },
];

/** Type du groupe de contrôles des signes vitaux. Les nombres restent nullables tant que rien n'est saisi. */
export type FormulaireSignesVitaux = FormGroup<{
  age: FormControl<number | null>;
  frequenceCardiaque: FormControl<number | null>;
  saturationOxygene: FormControl<number | null>;
  temperature: FormControl<number | null>;
  douleur: FormControl<number | null>;
  etatConscience: FormControl<EtatConscience>;
}>;

/**
 * Construit le groupe des signes vitaux avec des bornes physiologiquement réalistes.
 * Il est partagé par la page de triage et par la consignation d'un appel.
 */
export function creerFormulaireSignesVitaux(fb: NonNullableFormBuilder): FormulaireSignesVitaux {
  return fb.group({
    age: new FormControl<number | null>(null, [Validators.required, Validators.min(0), Validators.max(120)]),
    frequenceCardiaque: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(20),
      Validators.max(250),
    ]),
    saturationOxygene: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(50),
      Validators.max(100),
    ]),
    temperature: new FormControl<number | null>(null, [
      Validators.required,
      Validators.min(30),
      Validators.max(45),
    ]),
    douleur: new FormControl<number | null>(null, [Validators.required, Validators.min(0), Validators.max(10)]),
    etatConscience: fb.control<EtatConscience>('ALERTE', Validators.required),
  });
}
