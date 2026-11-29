package com.cliniflow.contrats;

/** Noms des sujets Kafka : un seul endroit, pour que producteur et consommateur ne divergent jamais. */
public final class Sujets {

    /** Publié par l'API quand un rendez-vous passe au statut CONFIRME. Clé : identifiant du rendez-vous. */
    public static final String RENDEZVOUS_CONFIRMES = "rendezvous.confirmes";

    /** Messages illisibles ou en échec répété, mis de côté pour analyse (dead letter queue). */
    public static final String RENDEZVOUS_CONFIRMES_DLQ = "rendezvous.confirmes.dlq";

    /** Publié par le service de notifications après chaque envoi (réussi ou non). */
    public static final String NOTIFICATIONS_ENVOYEES = "notifications.envoyees";

    private Sujets() {
    }
}
