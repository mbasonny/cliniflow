import express, { type Express } from 'express';
import type { Registry } from 'prom-client';

export interface DependancesServeur {
  readonly nomService: string;
  readonly registre: Registry;
  readonly kafkaConnecte: () => boolean;
}

/**
 * Application HTTP d'exploitation : santé pour les sondes Kubernetes et métriques pour Prometheus.
 * Elle n'expose aucune donnée de patient.
 */
export function creerApplication(dependances: DependancesServeur): Express {
  const application = express();
  application.disable('x-powered-by');

  application.get('/sante', (_requete, reponse) => {
    const kafka = dependances.kafkaConnecte();
    // 503 quand Kafka est déconnecté : la sonde de disponibilité retire alors la réplique du service.
    reponse.status(kafka ? 200 : 503).json({
      service: dependances.nomService,
      etat: kafka ? 'UP' : 'DEGRADE',
      kafka: kafka ? 'CONNECTE' : 'DECONNECTE',
      horodatage: new Date().toISOString(),
    });
  });

  // Express 4 ne transmet pas le rejet d'une promesse au gestionnaire d'erreurs : sans le catch,
  // une erreur de collecte deviendrait un rejet non géré, qui arrête le processus sous Node.js 22.
  application.get('/metrics', (_requete, reponse, suivant) => {
    dependances.registre
      .metrics()
      .then((texte) => {
        reponse.set('Content-Type', dependances.registre.contentType);
        reponse.send(texte);
      })
      .catch(suivant);
  });

  return application;
}
