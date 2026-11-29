# ADR 0001 : Un dépôt unique, une API principale et un service de notifications séparé

- Statut : accepté
- Date : 2026-10-28
- Décideurs : développeur principal, architecte, responsable produit

## Contexte

CliniFlow couvre l'accueil des patients, les rendez-vous, le triage et la consultation téléphonique.
L'équipe compte six développeurs. Le système doit rester simple à déployer et à faire évoluer,
tout en isolant ce qui a un rythme ou une technologie différente.

## Décision

1. Un seul dépôt Git (monorepo) contient tous les composants : `backend`, `frontend-admin`,
   `portail-patient`, `notification-service`, `lambda-rapports`, `infra`, `k8s`.
2. L'API principale est un **monolithe modulaire** Spring Boot, organisé par domaine
   (`patient`, `rendezvous`, `triage`, `appel`, `fhir`). Pas de microservices pour ces domaines :
   ils partagent la même base de données et les mêmes transactions.
3. Les notifications vivent dans un service Node.js séparé, alimenté par Kafka.
   Un envoi de courriel lent ou en panne ne doit jamais bloquer une confirmation de rendez-vous.
4. Les rapports quotidiens tournent en dehors de l'API, dans AWS Lambda orchestré par Step Functions.

## Conséquences

- Positives : un seul endroit pour la revue de code, une seule chaîne CI/CD, des modifications
  transverses (contrat d'API et clients) livrées dans la même demande de fusion.
- Positives : le découpage par domaine prépare une extraction future en service si un domaine
  doit monter en charge seul.
- Négatives : la chaîne CI doit être sélective pour rester rapide (jobs parallèles par composant).
- Négatives : plusieurs langages (Java, TypeScript, Python) à maîtriser dans l'équipe.

## Options écartées

- **Microservices dès le départ** : coût opérationnel trop élevé pour six développeurs,
  transactions distribuées sans bénéfice réel à ce stade.
- **Notifications dans l'API Java** : couplage du temps de réponse de l'API à des fournisseurs externes.
