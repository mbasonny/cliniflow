/**
 * Modèles TypeScript fidèles au contrat d'API CliniFlow.
 * Les dates arrivent sous forme de chaînes ISO 8601 (LocalDate et LocalDateTime côté Java).
 */

/** Langues de communication acceptées par la plateforme. */
export type Langue = 'FR' | 'EN';

/** Rôles de royaume définis dans Keycloak. */
export type Role = 'ADMIN' | 'MEDECIN' | 'INFIRMIER' | 'ACCUEIL' | 'PATIENT';

/** Corps envoyé pour créer un patient. */
export interface PatientRequest {
  nom: string;
  prenom: string;
  /** Format AAAA-MM-JJ. */
  dateNaissance: string;
  /** Quatre lettres majuscules suivies de huit chiffres, par exemple TREJ85541218. */
  numeroAssuranceMaladie: string;
  courriel: string;
  telephone: string;
  languePreferee: Langue;
}

/** Patient tel que renvoyé par l'API. Le numéro d'assurance maladie est masqué. */
export interface Patient {
  id: number;
  nom: string;
  prenom: string;
  dateNaissance: string;
  numeroAssuranceMaladieMasque: string;
  courriel: string;
  telephone: string;
  languePreferee: Langue;
}

/** Cycle de vie d'un rendez-vous. */
export type StatutRendezVous = 'PLANIFIE' | 'CONFIRME' | 'ANNULE' | 'COMPLETE';

/** Corps envoyé pour planifier un rendez-vous. */
export interface RendezVousRequest {
  patientId: number;
  /** Date et heure locales, format AAAA-MM-JJTHH:mm:ss. */
  debut: string;
  dureeMinutes: number;
  motif: string;
  professionnel: string;
  /** Consultation téléphonique d'origine : son niveau de triage est repris. */
  appelId?: number | null;
}

/** Rendez-vous tel que renvoyé par l'API. */
export interface RendezVous {
  id: number;
  patientId: number;
  patientNomComplet: string;
  debut: string;
  fin: string;
  motif: string;
  professionnel: string;
  statut: StatutRendezVous;
  niveauTriage: NiveauTriage | null;
}

/** Plage libre de 30 minutes. */
export interface Disponibilite {
  professionnel: string;
  debut: string;
  fin: string;
}

/** Paramètres publics de la clinique. */
export interface Clinique {
  nom: string;
  heureOuverture: string;
  heureFermeture: string;
  professionnels: string[];
}

export type Canal = 'COURRIEL' | 'SMS';

/** Avis transmis à un patient (journal alimenté par le service de notifications). */
export interface Avis {
  id: number;
  rendezVousId: number | null;
  patientId: number | null;
  canal: Canal;
  destinataireMasque: string | null;
  sujet: string;
  corps: string;
  statut: 'ENVOYE' | 'ECHEC';
  fournisseur: string;
  identifiantFournisseur: string | null;
  erreur: string | null;
  traiteLe: string;
}

/** Indicateurs du jour pour l'accueil de la console. */
export interface TableauDeBord {
  date: string;
  patients: number;
  rendezVousDuJour: number;
  rendezVousConfirmes: number;
  appelsDuJour: number;
  appelsUrgents: number;
  appelsParNiveau: Record<string, number>;
  avisDernieres24h: number;
  prochainsRendezVous: RendezVous[];
  derniersAppels: Appel[];
}

/** Étape parcourue par la machine à états du rapport quotidien. */
export interface EtapeExecution {
  nom: string;
  type: string;
  detail: string;
}

export interface RapportQuotidien {
  date: string;
  genereLe: string;
  nombreRendezVous: number;
  parStatut: Record<string, number>;
  parProfessionnel: Record<string, number>;
  tauxAnnulation: number;
  repartitionTriage: Record<string, number>;
}

export interface ResultatRapportQuotidien {
  statut: 'SUCCES' | 'AUCUN_RENDEZ_VOUS' | 'ECHEC';
  cleExport: string;
  etapes: EtapeExecution[];
  rapport: RapportQuotidien | null;
  csv: string | null;
  erreur: string | null;
}

/** États de conscience reconnus par le moteur de triage. */
export type EtatConscience = 'ALERTE' | 'CONFUS' | 'INCONSCIENT';

/** Niveaux de l'Échelle canadienne de triage et de gravité. */
export type NiveauTriage = 1 | 2 | 3 | 4 | 5;

/** Signes vitaux soumis au moteur de triage. */
export interface EvaluationTriageRequest {
  age: number;
  frequenceCardiaque: number;
  saturationOxygene: number;
  temperature: number;
  douleur: number;
  etatConscience: EtatConscience;
}

/**
 * Orientation recommandée à l'appelant selon le niveau :
 * APPEL_911 (niveau 1), URGENCE (niveaux 2 et 3), CONSULTATION_24_48H (niveau 4), AUTOSOINS (niveau 5).
 */
export type Orientation = 'APPEL_911' | 'URGENCE' | 'CONSULTATION_24_48H' | 'AUTOSOINS';

/** Résultat de l'évaluation de triage. */
export interface EvaluationTriageResponse {
  niveau: NiveauTriage;
  libelle: string;
  delaiMaximalMinutes: number;
  strategie: string;
  raisons: string[];
  orientation: Orientation;
}

/** Appel reçu par une infirmière (contexte Info-Santé 8-1-1). */
export interface AppelRequest {
  /** Facultatif : l'appelant n'est pas toujours un patient déjà connu. */
  patientId: number | null;
  nomAppelant: string;
  telephoneAppelant: string;
  motif: string;
  notes: string;
  evaluation: EvaluationTriageRequest;
}

/** Appel consigné, tel que renvoyé par l'API. */
export interface Appel {
  id: number;
  /** Instant UTC au format ISO 8601. */
  recuLe: string;
  patientId: number | null;
  nomAppelant: string;
  motif: string;
  niveau: NiveauTriage;
  libelle: string;
  orientation: Orientation;
  infirmiere: string;
  notes: string;
}

/** Ligne du rapport des appels par niveau. */
export interface AppelsParNiveau {
  niveau: NiveauTriage;
  nombre: number;
  pourcentage: number;
  dureeMoyenneEntreAppelsMinutes: number | null;
}

/** Erreur de migration rattachée à une ligne du fichier CSV. */
export interface ErreurMigration {
  ligne: number;
  message: string;
}

/** Rapport renvoyé après l'import d'un fichier CSV exporté d'Access. */
export interface RapportMigration {
  lignesLues: number;
  importees: number;
  rejetees: number;
  erreurs: ErreurMigration[];
}

/** Erreur normalisée selon la RFC 9457. */
export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
}
