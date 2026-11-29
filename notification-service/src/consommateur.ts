import { Kafka, Partitioners, logLevel, type Consumer, type KafkaMessage, type Producer } from 'kafkajs';
import type { Logger } from 'pino';
import type { Configuration } from './config.js';
import type { TraitementEvenement } from './traitement.js';

/**
 * Enveloppe autour de kafkajs : un consommateur pour rendezvous.confirmes
 * et un producteur pour le sujet de rejet (DLQ, « dead letter queue »).
 */
export class ConsommateurRendezVous {
  private readonly consommateur: Consumer;
  private readonly producteur: Producer;
  private connecte = false;

  constructor(
    private readonly configuration: Configuration,
    private readonly traitement: TraitementEvenement,
    private readonly journal: Logger,
  ) {
    const kafka = new Kafka({
      clientId: configuration.kafkaClientId,
      brokers: configuration.kafkaBrokers,
      logLevel: logLevel.WARN,
      // Les journaux internes de kafkajs passent par pino pour rester au format JSON.
      logCreator: () => (entree) => {
        const { message, timestamp: _horodatage, logger: _journal, ...details } = entree.log;
        const contexte = { composant: 'kafkajs', espace: entree.namespace, ...details };
        if (entree.level === logLevel.ERROR || entree.level === logLevel.NOTHING) {
          this.journal.error(contexte, message);
        } else if (entree.level === logLevel.WARN) {
          this.journal.warn(contexte, message);
        } else {
          this.journal.debug(contexte, message);
        }
      },
      retry: { initialRetryTime: 300, retries: 8 },
    });

    this.consommateur = kafka.consumer({ groupId: configuration.groupeConsommateur });
    // Le partitionneur par défaut de kafkajs 2 est déclaré explicitement pour éviter l'avertissement de migration.
    this.producteur = kafka.producer({
      allowAutoTopicCreation: true,
      createPartitioner: Partitioners.DefaultPartitioner,
    });

    this.consommateur.on(this.consommateur.events.CONNECT, () => {
      this.connecte = true;
    });
    this.consommateur.on(this.consommateur.events.DISCONNECT, () => {
      this.connecte = false;
    });
    this.consommateur.on(this.consommateur.events.CRASH, (evenement) => {
      this.connecte = false;
      this.journal.error({ erreur: String(evenement.payload.error) }, 'Le consommateur Kafka a planté');
    });
  }

  /** Indique si le consommateur est connecté au courtier, pour GET /sante. */
  estConnecte(): boolean {
    return this.connecte;
  }

  async demarrer(): Promise<void> {
    await this.producteur.connect();
    await this.consommateur.connect();
    await this.consommateur.subscribe({ topic: this.configuration.sujet, fromBeginning: false });
    await this.consommateur.run({
      eachMessage: async ({ topic, partition, message }) => {
        await this.traiterMessage(topic, partition, message);
      },
    });
    this.journal.info(
      { sujet: this.configuration.sujet, groupe: this.configuration.groupeConsommateur },
      'Consommateur Kafka démarré',
    );
  }

  /**
   * Traite un message sans jamais propager d'exception : une exception dans eachMessage
   * ferait relire le même message en boucle (message empoisonné) et bloquerait la partition.
   */
  private async traiterMessage(sujet: string, partition: number, message: KafkaMessage): Promise<void> {
    const position = { sujet, partition, decalage: message.offset };
    try {
      const resultat = await this.traitement.traiter(message.value);
      if (resultat.statut === 'REJETE') {
        this.journal.warn({ ...position, raison: resultat.raison }, 'Message rejeté, envoi vers le sujet de rejet');
        await this.envoyerVersRejet(message, resultat.raison, position);
      }
    } catch (erreur) {
      const raison = erreur instanceof Error ? erreur.message : String(erreur);
      this.journal.error({ ...position, raison }, 'Erreur inattendue pendant le traitement');
      await this.envoyerVersRejet(message, raison, position);
    }
  }

  private async envoyerVersRejet(
    message: KafkaMessage,
    raison: string,
    position: { sujet: string; partition: number; decalage: string },
  ): Promise<void> {
    try {
      await this.producteur.send({
        topic: this.configuration.sujetRejet,
        messages: [
          {
            key: message.key,
            value: message.value,
            // Les en-têtes décrivent l'origine et la cause, ce qui facilite le retraitement manuel.
            headers: {
              'x-raison-rejet': raison.slice(0, 1000),
              'x-sujet-origine': position.sujet,
              'x-partition-origine': String(position.partition),
              'x-decalage-origine': position.decalage,
              'x-rejete-le': new Date().toISOString(),
            },
          },
        ],
      });
    } catch (erreur) {
      // Si même le sujet de rejet est inaccessible, on journalise et on continue :
      // le consommateur ne doit pas s'arrêter pour un seul message.
      this.journal.error(
        { ...position, erreur: erreur instanceof Error ? erreur.message : String(erreur) },
        "Impossible d'écrire dans le sujet de rejet",
      );
    }
  }

  async arreter(): Promise<void> {
    // La déconnexion du consommateur termine le message en cours, valide les décalages
    // et quitte le groupe, ce qui déclenche tout de suite un rééquilibrage vers les autres répliques.
    await this.consommateur.disconnect();
    await this.producteur.disconnect();
    this.connecte = false;
  }
}
