import { pino } from 'pino';
import type { EvenementRendezVousConfirme } from '../src/evenement.js';

/** Journal silencieux pour les tests. */
export const journalMuet = pino({ level: 'silent' });

/** Événement conforme au contrat (docs/contrat-api.md), modifiable par test. */
export function evenementValide(
  surcharges: Partial<EvenementRendezVousConfirme> = {},
): EvenementRendezVousConfirme {
  return {
    evenementId: '8c1f0b8e-6a1e-4b8a-9d1a-2f3c4d5e6f70',
    rendezVousId: 10,
    patientId: 1,
    patientPrenom: 'Julie',
    courriel: 'julie.tremblay@example.com',
    telephone: '514-555-0101',
    langue: 'FR',
    debut: '2026-11-03T09:30:00',
    professionnel: 'Dre Martin',
    survenuLe: '2026-10-28T13:05:00Z',
    ...surcharges,
  };
}
