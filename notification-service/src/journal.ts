import { pino, type DestinationStream, type Logger } from 'pino';

/**
 * Masque une adresse courriel pour la journalisation.
 * On conserve la première lettre et le domaine, ce qui suffit à diagnostiquer un problème
 * de livraison sans exposer de renseignement personnel sur la santé (Loi 25 au Québec).
 * Exemple : julie.tremblay@example.com devient j***@example.com.
 */
export function masquerCourriel(courriel: string): string {
  const position = courriel.lastIndexOf('@');
  if (position <= 0) {
    return '***';
  }
  const premiereLettre = courriel.slice(0, 1);
  const domaine = courriel.slice(position + 1);
  return `${premiereLettre}***@${domaine}`;
}

/**
 * Masque un numéro de téléphone en ne gardant que les quatre derniers chiffres.
 * Exemple : 514-555-0101 devient ***-***-0101.
 */
export function masquerTelephone(telephone: string): string {
  const chiffres = telephone.replace(/\D/g, '');
  if (chiffres.length < 4) {
    return '***';
  }
  return `***-***-${chiffres.slice(-4)}`;
}

/**
 * Crée le journal JSON structuré du service.
 * Le champ « service » est ajouté à chaque ligne. La liste « redact » est un filet de sécurité :
 * si un développeur journalise par erreur un objet contenant le courriel ou le téléphone,
 * pino remplace la valeur avant l'écriture.
 * La destination est la sortie standard par défaut; les tests fournissent un flux pour lire les lignes.
 */
export function creerJournal(nomService: string, niveau = 'info', destination?: DestinationStream): Logger {
  const options = {
    level: niveau,
    base: { service: nomService },
    timestamp: pino.stdTimeFunctions.isoTime,
    formatters: {
      level: (libelle: string) => ({ niveau: libelle }),
    },
    redact: {
      paths: ['courriel', 'telephone', '*.courriel', '*.telephone'],
      censor: '[MASQUE]',
    },
  };
  return destination === undefined ? pino(options) : pino(options, destination);
}
