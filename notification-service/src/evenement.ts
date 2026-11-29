import { z } from 'zod';

/**
 * Schéma de l'événement publié par l'API Spring Boot sur le sujet rendezvous.confirmes.
 * Il reproduit la section « Événement Kafka » de docs/contrat-api.md.
 * Le courriel et le téléphone sont facultatifs : un patient peut n'avoir fourni qu'un seul moyen de contact.
 * La valeur null est acceptée, car Jackson sérialise souvent les champs absents sous cette forme.
 * Avec zod 4, uuid(), email() et iso.datetime() appliquent des règles strictes (RFC 9562 pour l'UUID,
 * RFC 3339 pour les dates avec décalage) : pas besoin d'expressions régulières maison.
 */
export const schemaEvenementRendezVousConfirme = z
  .object({
    evenementId: z.uuid(),
    rendezVousId: z.number().int().positive(),
    patientId: z.number().int().positive(),
    patientPrenom: z.string().trim().min(1),
    courriel: z.email().nullish(),
    telephone: z
      .string()
      .regex(/^\+?[0-9 ().-]{7,20}$/, 'Numéro de téléphone invalide')
      .nullish(),
    langue: z.enum(['FR', 'EN']),
    // L'heure de début est une heure locale de la clinique (fuseau America/Toronto), sans décalage.
    debut: z.iso.datetime({ local: true, offset: true }),
    professionnel: z.string().trim().min(1),
    survenuLe: z.iso.datetime({ offset: true }),
  })
  // Sans aucun moyen de contact, l'événement ne peut pas être traité : il part vers le sujet de rejet.
  .refine((evenement) => Boolean(evenement.courriel) || Boolean(evenement.telephone), {
    message: 'Au moins un moyen de contact (courriel ou telephone) est requis',
    path: ['courriel'],
  });

export type EvenementRendezVousConfirme = z.infer<typeof schemaEvenementRendezVousConfirme>;

export type ResultatValidation =
  | { readonly valide: true; readonly evenement: EvenementRendezVousConfirme }
  | { readonly valide: false; readonly raison: string };

/**
 * Transforme la valeur brute d'un message Kafka en événement typé.
 * La fonction ne lève jamais d'exception : un message illisible produit un résultat invalide
 * avec une raison lisible, que l'appelant envoie vers le sujet de rejet.
 */
export function validerEvenement(valeurBrute: Buffer | string | null | undefined): ResultatValidation {
  if (valeurBrute === null || valeurBrute === undefined || valeurBrute.length === 0) {
    return { valide: false, raison: 'Message vide' };
  }

  let donnees: unknown;
  try {
    donnees = JSON.parse(valeurBrute.toString());
  } catch {
    return { valide: false, raison: 'JSON illisible' };
  }

  const resultat = schemaEvenementRendezVousConfirme.safeParse(donnees);
  if (!resultat.success) {
    // On ne renvoie que le chemin et le message de chaque erreur, jamais la valeur reçue,
    // pour éviter de recopier un renseignement personnel dans les journaux.
    const raison = resultat.error.issues
      .map((probleme) => `${probleme.path.join('.') || '(racine)'} : ${probleme.message}`)
      .join('; ');
    return { valide: false, raison };
  }

  return { valide: true, evenement: resultat.data };
}
