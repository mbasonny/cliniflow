import { config } from '../config';
import type { ProblemDetail, RendezVousRequest, RendezVousResponse } from '../types';

// Erreur levée lorsque l'API répond avec un statut d'échec. Le message reprend le
// champ detail du ProblemDetail, qui est rédigé pour être lu par une personne.
export class ErreurApi extends Error {
  readonly status: number;
  readonly probleme?: ProblemDetail;

  constructor(message: string, status: number, probleme?: ProblemDetail) {
    super(message);
    this.name = 'ErreurApi';
    this.status = status;
    this.probleme = probleme;
  }
}

export type FournisseurJeton = () => Promise<string>;

async function lireProbleme(reponse: Response): Promise<ProblemDetail | undefined> {
  try {
    return (await reponse.json()) as ProblemDetail;
  } catch {
    // Le corps est vide ou n'est pas du JSON (par exemple une page d'erreur du proxy).
    return undefined;
  }
}

export async function requete<T>(
  chemin: string,
  obtenirJeton: FournisseurJeton,
  options: { method?: string; corps?: unknown } = {},
): Promise<T> {
  const jeton = await obtenirJeton();
  const entetes: Record<string, string> = {
    Accept: 'application/json, application/problem+json',
    Authorization: `Bearer ${jeton}`,
  };
  if (options.corps !== undefined) {
    entetes['Content-Type'] = 'application/json';
  }

  const reponse = await fetch(`${config.apiUrl}${chemin}`, {
    method: options.method ?? 'GET',
    headers: entetes,
    body: options.corps === undefined ? undefined : JSON.stringify(options.corps),
  });

  if (!reponse.ok) {
    const probleme = await lireProbleme(reponse);
    const message = probleme?.detail ?? probleme?.title ?? `HTTP ${reponse.status}`;
    throw new ErreurApi(message, reponse.status, probleme);
  }

  // Les réponses 204 ou sans corps ne contiennent rien à analyser.
  const texte = await reponse.text();
  return (texte ? JSON.parse(texte) : undefined) as T;
}

export const apiRendezVous = {
  listerParPatient: (patientId: number, jeton: FournisseurJeton) =>
    requete<RendezVousResponse[]>(`/api/rendez-vous?patientId=${encodeURIComponent(patientId)}`, jeton),
  creer: (demande: RendezVousRequest, jeton: FournisseurJeton) =>
    requete<RendezVousResponse>('/api/rendez-vous', jeton, { method: 'POST', corps: demande }),
  annuler: (id: number, jeton: FournisseurJeton) =>
    requete<RendezVousResponse>(`/api/rendez-vous/${id}/annulation`, jeton, { method: 'POST' }),
};
