import { Counter, Histogram, Registry, collectDefaultMetrics } from 'prom-client';

/**
 * Métriques exposées à Prometheus sur GET /metrics.
 * Un registre dédié (plutôt que le registre global) évite les conflits d'enregistrement
 * quand les tests créent plusieurs instances.
 */
export interface Metriques {
  readonly registre: Registry;
  readonly notificationsEnvoyees: Counter<'canal' | 'statut'>;
  readonly dureeTraitement: Histogram<'resultat'>;
}

export function creerMetriques(nomService: string, avecMetriquesParDefaut = true): Metriques {
  const registre = new Registry();
  registre.setDefaultLabels({ service: nomService });

  if (avecMetriquesParDefaut) {
    // Mémoire, processeur, boucle d'événements et ramasse-miettes de Node.js.
    collectDefaultMetrics({ register: registre });
  }

  const notificationsEnvoyees = new Counter({
    name: 'notifications_envoyees_total',
    help: 'Nombre de notifications envoyées, par canal et par statut.',
    labelNames: ['canal', 'statut'] as const,
    registers: [registre],
  });

  const dureeTraitement = new Histogram({
    name: 'traitement_evenement_secondes',
    help: "Durée de traitement d'un événement rendezvous.confirmes, en secondes.",
    labelNames: ['resultat'] as const,
    buckets: [0.005, 0.01, 0.025, 0.05, 0.1, 0.25, 0.5, 1, 2.5, 5],
    registers: [registre],
  });

  return { registre, notificationsEnvoyees, dureeTraitement };
}
