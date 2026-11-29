/**
 * Configuration du service, lue une seule fois à partir des variables d'environnement.
 * Les valeurs par défaut correspondent à l'environnement local décrit dans docs/contrat-api.md.
 */
export interface Configuration {
  readonly nomService: string;
  readonly port: number;
  readonly kafkaBrokers: string[];
  readonly kafkaClientId: string;
  readonly groupeConsommateur: string;
  readonly sujet: string;
  readonly sujetRejet: string;
  readonly niveauJournal: string;
}

export function lireConfiguration(env: NodeJS.ProcessEnv = process.env): Configuration {
  const port = Number.parseInt(env['PORT'] ?? '3001', 10);
  const brokers = (env['KAFKA_BROKERS'] ?? 'localhost:9092')
    .split(',')
    .map((broker) => broker.trim())
    .filter((broker) => broker.length > 0);

  return {
    nomService: 'notification-service',
    port: Number.isNaN(port) ? 3001 : port,
    kafkaBrokers: brokers.length > 0 ? brokers : ['localhost:9092'],
    kafkaClientId: env['KAFKA_CLIENT_ID'] ?? 'cliniflow-notification-service',
    groupeConsommateur: 'notification-service',
    sujet: 'rendezvous.confirmes',
    sujetRejet: 'rendezvous.confirmes.dlq',
    niveauJournal: env['LOG_LEVEL'] ?? 'info',
  };
}
