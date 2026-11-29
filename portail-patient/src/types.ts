// Types alignés sur l'API de la démo (docs/contrat-api.md à la racine du dépôt).

export type StatutRendezVous = 'PLANIFIE' | 'CONFIRME' | 'ANNULE' | 'COMPLETE';

export interface RendezVousResponse {
  id: number;
  patientId: number;
  patientNomComplet: string;
  debut: string;
  fin: string;
  motif: string;
  professionnel: string;
  statut: StatutRendezVous;
  niveauTriage?: number | null;
}

export interface RendezVousRequest {
  patientId: number;
  debut: string;
  dureeMinutes: number;
  motif: string;
  professionnel: string;
}

/** Plage libre de 30 minutes (GET /api/rendez-vous/disponibilites). */
export interface Disponibilite {
  professionnel: string;
  debut: string;
  fin: string;
}

/** Paramètres publics de la clinique (GET /api/clinique). */
export interface Clinique {
  nom: string;
  heureOuverture: string;
  heureFermeture: string;
  professionnels: string[];
}

/** Réponse de POST /api/auth/jeton (mode démo). */
export interface JetonResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
}

// Format ProblemDetail décrit par la RFC 9457. Tous les champs sont facultatifs.
export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
}
