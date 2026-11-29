# ADR 0002 : Publication des événements de rendez-vous après validation de la transaction

- Statut : accepté, avec évolution prévue
- Date : 2026-10-28

## Contexte

Quand un rendez-vous est confirmé, le patient doit recevoir un avis (courriel ou SMS) dans sa langue.
L'API ne doit pas annoncer une confirmation qui n'a pas été enregistrée.

## Décision

- Le service publie un événement de domaine Spring (`RendezVousConfirmeEvent`).
- Un abonné annoté `@TransactionalEventListener(phase = AFTER_COMMIT)` l'envoie sur le sujet Kafka
  `rendezvous.confirmes`, avec l'identifiant du rendez-vous comme clé (ordre garanti par rendez-vous).
- Le producteur est idempotent (`enable.idempotence=true`, `acks=all`).
- Le consommateur Node.js ignore un `evenementId` déjà traité et envoie les messages invalides
  vers `rendezvous.confirmes.dlq`.

## Conséquences et limite connue

Si Kafka est indisponible juste après la validation de la transaction, l'événement est perdu
(le rendez-vous reste confirmé, mais l'avis n'est pas envoyé).

## Évolution prévue : boîte d'envoi transactionnelle (outbox)

1. Écrire l'événement dans une table `evenement_sortant` **dans la même transaction** que le changement de statut.
2. Un relais (tâche planifiée ou Debezium) lit la table et publie sur Kafka, puis marque l'événement comme envoyé.
3. Le consommateur reste idempotent, car le relais peut publier deux fois.

Cette évolution sera faite avant la mise en production réelle.
