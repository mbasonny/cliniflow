import type { CleTraduction } from './i18n';

// Plage d'ouverture de la clinique. Un rendez-vous dure 30 minutes et doit se
// terminer au plus tard à 17 h, donc la dernière heure de début est 16 h 30.
export const DUREE_RENDEZ_VOUS_MINUTES = 30;
const OUVERTURE_MINUTES = 8 * 60;
const FERMETURE_MINUTES = 17 * 60;

export interface Creneau {
  date: string; // Format AAAA-MM-JJ, tel que produit par <input type="date">.
  heure: string; // Format HH:MM, tel que produit par <input type="time">.
}

export type ErreursCreneau = Partial<Record<keyof Creneau, CleTraduction>>;

// Fonction pure : l'instant présent est reçu en paramètre pour rendre les tests
// déterministes. Elle renvoie des clés de traduction plutôt que des textes.
export function validerCreneau(creneau: Creneau, maintenant: Date = new Date()): ErreursCreneau {
  const erreurs: ErreursCreneau = {};
  const correspondanceDate = /^(\d{4})-(\d{2})-(\d{2})$/.exec(creneau.date);
  const correspondanceHeure = /^(\d{2}):(\d{2})$/.exec(creneau.heure);

  if (!correspondanceDate) {
    erreurs.date = 'erreurDateRequise';
  }
  if (!correspondanceHeure) {
    erreurs.heure = 'erreurHeureRequise';
  }
  if (!correspondanceDate || !correspondanceHeure) {
    return erreurs;
  }

  const heures = Number(correspondanceHeure[1]);
  const minutes = Number(correspondanceHeure[2]);
  const minutesDepuisMinuit = heures * 60 + minutes;
  if (
    minutesDepuisMinuit < OUVERTURE_MINUTES ||
    minutesDepuisMinuit + DUREE_RENDEZ_VOUS_MINUTES > FERMETURE_MINUTES
  ) {
    erreurs.heure = 'erreurHeureHorsPlage';
  }

  // Le constructeur Date avec des composantes numériques interprète la valeur
  // dans le fuseau local du patient, comme le fait le champ de saisie.
  const debut = new Date(
    Number(correspondanceDate[1]),
    Number(correspondanceDate[2]) - 1,
    Number(correspondanceDate[3]),
    heures,
    minutes,
  );
  if (Number.isNaN(debut.getTime()) || debut.getTime() <= maintenant.getTime()) {
    erreurs.date = 'erreurDatePassee';
  } else if (debut.getDay() === 0 || debut.getDay() === 6) {
    // Même règle que l'API (RegleHeuresOuverture) : la clinique n'ouvre que du lundi au vendredi.
    erreurs.date = 'erreurFinDeSemaine';
  }

  return erreurs;
}

// L'API attend une date locale sans fuseau, par exemple 2026-11-03T09:30:00.
export function versDateHeureLocale(creneau: Creneau): string {
  return `${creneau.date}T${creneau.heure}:00`;
}
