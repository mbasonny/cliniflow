// Types alignés sur le contrat d'API (docs/contrat-api.md).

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
}

export interface RendezVousRequest {
  patientId: number;
  debut: string;
  dureeMinutes: number;
  motif: string;
  professionnel: string;
}

// Format ProblemDetail décrit par la RFC 9457. Tous les champs sont facultatifs.
export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
}
