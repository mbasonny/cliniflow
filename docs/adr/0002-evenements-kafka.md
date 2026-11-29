# ADR 0002 : Publication des événements de rendez-vous après validation de la transaction

- Statut : accepté, avec évolution prévue
- Date : 2026-10-28

## Contexte

Quand un rendez-vous est confirmé, le patient doit recevoir un avis (courriel ou SMS) dans sa langue.
L'API ne doit pas annoncer une confirmation qui n'a pas été enregistrée.

## Décision

- Le service publie un événement de domaine Spring (`RendezVousConfirme`, du module `cliniflow-contrats`).
- Un abonné annoté `@TransactionalEventListener(phase = AFTER_COMMIT)` l'envoie sur le sujet Kafka
  `rendezvous.confirmes`, avec l'identifiant du rendez-vous comme clé (ordre garanti par rendez-vous).
- Le producteur est idempotent (`enable.idempotence=true`, `acks=all`).
- Le service de notifications (Spring Kafka) ignore un `evenementId` déjà traité, réessaie un envoi en échec,
  puis envoie les messages invalides vers `rendezvous.confirmes.dlq` (`DeadLetterPublishingRecoverer`).
- Chaque envoi produit un compte rendu sur `notifications.envoyees`, que l'API consomme pour tenir le journal
  des avis (`avis_patient`, unique par `evenement_id` + `canal`, donc idempotent).
- Sans Kafka (`KAFKA_ENABLED=false`, mode développement), un adaptateur local remplit le même journal.

## Conséquences et limite connue

Si Kafka est indisponible juste après la validation de la transaction, l'événement est perdu
(le rendez-vous reste confirmé, mais l'avis n'est pas envoyé).

## Évolution prévue : boîte d'envoi transactionnelle (outbox)

1. Écrire l'événement dans une table `evenement_sortant` **dans la même transaction** que le changement de statut.
2. Un relais (tâche planifiée ou Debezium) lit la table et publie sur Kafka, puis marque l'événement comme envoyé.
3. Le consommateur reste idempotent, car le relais peut publier deux fois.

Cette évolution sera faite avant la mise en production réelle.
