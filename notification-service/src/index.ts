import type { Server } from 'node:http';
import { CanalNotificationFactory } from './canaux/canal-notification-factory.js';
import { lireConfiguration } from './config.js';
import { ConsommateurRendezVous } from './consommateur.js';
import { RegistreIdempotenceMemoire } from './idempotence.js';
import { creerJournal } from './journal.js';
import { creerMetriques } from './metriques.js';
import { creerApplication } from './serveur.js';
import { TraitementEvenement } from './traitement.js';

/**
 * Point d'entrée : assemble les dépendances à la main (injection par constructeur, sans conteneur).
 */
const configuration = lireConfiguration();
const journal = creerJournal(configuration.nomService, configuration.niveauJournal);
const metriques = creerMetriques(configuration.nomService);
const traitement = new TraitementEvenement(
  new CanalNotificationFactory(journal),
  new RegistreIdempotenceMemoire(),
  metriques,
  journal,
);
const consommateur = new ConsommateurRendezVous(configuration, traitement, journal);

const application = creerApplication({
  nomService: configuration.nomService,
  registre: metriques.registre,
  kafkaConnecte: () => consommateur.estConnecte(),
});

const serveur: Server = application.listen(configuration.port, () => {
  journal.info({ port: configuration.port }, 'Serveur HTTP démarré');
});

// Le serveur HTTP démarre avant Kafka pour que /sante et /metrics répondent même si le courtier tarde.
consommateur.demarrer().catch((erreur: unknown) => {
  journal.fatal({ erreur: erreur instanceof Error ? erreur.message : String(erreur) }, 'Démarrage Kafka impossible');
  process.exit(1);
});

let arretEnCours = false;

/**
 * Arrêt propre. Kubernetes envoie SIGTERM puis attend terminationGracePeriodSeconds (30 s par défaut)
 * avant SIGKILL. On quitte le groupe Kafka proprement pour que les partitions soient réattribuées
 * tout de suite, au lieu d'attendre l'expiration de la session.
 */
async function arreter(signal: NodeJS.Signals): Promise<void> {
  if (arretEnCours) {
    return;
  }
  arretEnCours = true;
  journal.info({ signal }, 'Arrêt demandé');

  // Délai de sécurité : si la déconnexion bloque, on quitte quand même avant le SIGKILL.
  const minuterie = setTimeout(() => {
    journal.error('Arrêt trop long, sortie forcée');
    process.exit(1);
  }, 25_000);
  minuterie.unref();

  try {
    await consommateur.arreter();
    await new Promise<void>((resoudre) => serveur.close(() => resoudre()));
    journal.info('Arrêt terminé');
    process.exit(0);
  } catch (erreur) {
    journal.error({ erreur: erreur instanceof Error ? erreur.message : String(erreur) }, "Erreur pendant l'arrêt");
    process.exit(1);
  }
}

process.on('SIGTERM', (signal) => void arreter(signal));
process.on('SIGINT', (signal) => void arreter(signal));
