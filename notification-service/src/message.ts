import type { EvenementRendezVousConfirme } from './evenement.js';

export const FUSEAU_CLINIQUE = 'America/Toronto';

export interface MessageCompose {
  readonly sujet: string;
  readonly corps: string;
}

/**
 * Calcule le décalage, en millisecondes, entre le fuseau donné et UTC à un instant précis.
 * Le décalage change avec l'heure avancée, d'où la nécessité de le calculer pour chaque date.
 */
function decalageFuseau(instant: number, fuseau: string): number {
  const parties = new Intl.DateTimeFormat('en-US', {
    timeZone: fuseau,
    hourCycle: 'h23',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  }).formatToParts(new Date(instant));

  const valeur = (type: Intl.DateTimeFormatPartTypes): number =>
    Number(parties.find((partie) => partie.type === type)?.value ?? '0');

  const commeUtc = Date.UTC(
    valeur('year'),
    valeur('month') - 1,
    valeur('day'),
    valeur('hour'),
    valeur('minute'),
    valeur('second'),
  );
  return commeUtc - Math.floor(instant / 1000) * 1000;
}

/**
 * Convertit la date de début du contrat en instant absolu.
 * Si la chaîne contient déjà un décalage (Z ou +hh:mm), on la lit telle quelle.
 * Sinon, il s'agit d'une heure locale de la clinique : on la situe dans le fuseau America/Toronto,
 * sans dépendre du fuseau de la machine qui exécute le service (souvent UTC dans un conteneur).
 */
export function instantDuDebut(debut: string, fuseau: string = FUSEAU_CLINIQUE): Date {
  if (/(Z|[+-]\d{2}:?\d{2})$/i.test(debut)) {
    return new Date(debut);
  }

  const correspondance = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})(?::(\d{2}))?/.exec(debut);
  if (correspondance === null) {
    throw new Error(`Date de début illisible : ${debut}`);
  }
  const [, annee, mois, jour, heure, minute, seconde] = correspondance;
  const heureMurale = Date.UTC(
    Number(annee),
    Number(mois) - 1,
    Number(jour),
    Number(heure),
    Number(minute),
    Number(seconde ?? '0'),
  );

  // Première estimation, puis correction si l'estimation tombe de l'autre côté d'un changement d'heure.
  const premierDecalage = decalageFuseau(heureMurale, fuseau);
  let instant = heureMurale - premierDecalage;
  const secondDecalage = decalageFuseau(instant, fuseau);
  if (secondDecalage !== premierDecalage) {
    instant = heureMurale - secondDecalage;
  }
  return new Date(instant);
}

/**
 * Formate la date du rendez-vous dans la langue du patient, toujours dans le fuseau de la clinique.
 */
export function formaterDate(instant: Date, langue: 'FR' | 'EN'): string {
  return new Intl.DateTimeFormat(langue === 'FR' ? 'fr-CA' : 'en-CA', {
    dateStyle: 'full',
    timeStyle: 'short',
    timeZone: FUSEAU_CLINIQUE,
  }).format(instant);
}

/**
 * Compose le message de confirmation dans la langue préférée du patient.
 * C'est une fonction pure : même entrée, même sortie, aucun effet de bord. Elle se teste donc
 * sans Kafka ni fournisseur d'envoi. Le corps reste court pour tenir dans un SMS.
 */
export function composerMessage(evenement: EvenementRendezVousConfirme): MessageCompose {
  const date = formaterDate(instantDuDebut(evenement.debut), evenement.langue);

  if (evenement.langue === 'EN') {
    return {
      sujet: 'CliniFlow: appointment confirmed',
      corps:
        `Hello ${evenement.patientPrenom}, your appointment with ${evenement.professionnel} ` +
        `is confirmed for ${date}. Reply or call the clinic to reschedule.`,
    };
  }

  return {
    sujet: 'CliniFlow : rendez-vous confirmé',
    corps:
      `Bonjour ${evenement.patientPrenom}, votre rendez-vous avec ${evenement.professionnel} ` +
      `est confirmé le ${date}. Pour le déplacer, communiquez avec la clinique.`,
  };
}
