# Service de notifications CliniFlow

Service Node.js 22 (TypeScript strict, ESM) qui consomme les événements `rendezvous.confirmes`
publiés par l'API Spring Boot et avise le patient par courriel et par SMS, dans sa langue (FR ou EN).
Le format de l'événement est défini dans `../docs/contrat-api.md`, section « Événement Kafka ».

## Fonctionnement

1. Le consommateur Kafka (`kafkajs`, groupe `notification-service`) lit `rendezvous.confirmes`.
2. Le message est validé avec `zod`. Un message invalide est journalisé puis publié dans
   `rendezvous.confirmes.dlq` avec la raison du rejet en en-tête. Le consommateur continue.
3. Un `evenementId` déjà traité est ignoré (idempotence, registre en mémoire pour la démonstration).
4. `composerMessage` produit le texte bilingue, date formatée en `fr-CA` ou `en-CA`, fuseau `America/Toronto`.
5. `CanalNotificationFactory.creer('COURRIEL' | 'SMS')` fournit le canal. Les canaux sont simulés :
   ils journalisent seulement (Brevo et Twilio en production).

Les journaux sont en JSON (`pino`). Le courriel et le téléphone sont toujours masqués.

## Configuration

| Variable | Défaut | Rôle |
|---|---|---|
| `PORT` | `3001` | Port HTTP |
| `KAFKA_BROKERS` | `localhost:9092` | Courtiers, séparés par des virgules |
| `KAFKA_CLIENT_ID` | `cliniflow-notification-service` | Identifiant du client Kafka |
| `LOG_LEVEL` | `info` | Niveau de journalisation pino |

## Points d'accès HTTP

- `GET /sante` : 200 si Kafka est connecté, 503 sinon (sonde de disponibilité Kubernetes).
- `GET /metrics` : métriques Prometheus, dont `notifications_envoyees_total{canal, statut}`
  et `traitement_evenement_secondes`.

## Commandes

```bash
npm ci
npm run dev      # rechargement automatique avec tsx
npm run build    # compilation vers dist/
npm start        # exécution de dist/index.js
npm test         # tests Vitest
npm run lint     # vérification des types, tests compris
docker build -t cliniflow/notification-service .
```

Pour publier un événement de test (Kafka local) :

```bash
echo '{"evenementId":"8c1f0b8e-6a1e-4b8a-9d1a-2f3c4d5e6f70","rendezVousId":10,"patientId":1,"patientPrenom":"Julie","courriel":"julie.tremblay@example.com","telephone":"514-555-0101","langue":"FR","debut":"2026-11-03T09:30:00","professionnel":"Dre Martin","survenuLe":"2026-10-28T13:05:00Z"}' \
  | kafka-console-producer.sh --bootstrap-server localhost:9092 --topic rendezvous.confirmes
```

## Limites connues

- Idempotence en mémoire : perdue au redémarrage et non partagée entre répliques (Redis ou une table en production).
- Envois simulés : aucun courriel ni SMS réel n'est transmis.
- Aucune nouvelle tentative différée : un échec d'envoi sur tous les canaux part directement vers le sujet de rejet.
