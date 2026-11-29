# Contribuer à CliniFlow / Contributing to CliniFlow

## FR

Merci de votre intérêt ! CliniFlow est une démonstration : toutes les données sont fictives.
Ne versez **jamais** de données réelles de patients, ni de secret, dans une issue ou une demande de fusion.

### Préparer l'environnement

- JDK 21, Node.js 22, Docker (avec Compose v2). Maven n'est pas requis : utilisez `./mvnw`.
- `docker compose up --build` lance toute la pile ; voir le README pour le mode développement.

### Flux de travail Git

1. Forkez le dépôt, puis créez une branche courte depuis `main` : `fonction/123-consignation-appel` ou `correctif/130-masquage-nam`.
2. Commits petits et lisibles au format [Conventional Commits](https://www.conventionalcommits.org/fr/) :
   `feat(appel): calculer l'orientation`, `fix(patient): masquer le NAM`, `test(triage): cas pédiatriques`.
3. Ouvrez une demande de fusion vers `main` en remplissant le modèle. La CI GitHub Actions doit être verte.
4. Fusion par « squash » : un commit par fonctionnalité dans l'historique de `main`.

### Avant d'ouvrir la demande de fusion

```bash
./mvnw verify                      # Java : unitaires, Cucumber, Kafka embarqué, Testcontainers, JaCoCo
cd frontend && npm ci && npm run test:ci && npx ng build
```

### Définition de terminé

- Tests automatisés couvrant la règle métier et ses cas limites ; couverture JaCoCo au-dessus du seuil (70 %).
- Nouvelle migration Flyway pour tout changement de schéma (jamais de modification d'une migration existante).
- Textes visibles par les patients disponibles en français et en anglais.
- Contrat d'API (`docs/contrat-api.md`), ADR (`docs/adr/`) et README à jour.
- Guide de revue : `docs/revue-de-code.md`.

## EN

Thanks for your interest! CliniFlow is a demo: all data is fictional.
**Never** put real patient data or secrets in an issue or pull request.

- Requirements: JDK 21, Node.js 22, Docker with Compose v2. Use `./mvnw` (no Maven install needed).
- Branch from `main` (`feature/123-short-name`), use Conventional Commits, open a PR using the template; CI must be green.
- Before pushing: `./mvnw verify` and, in `frontend/`, `npm ci && npm run test:ci && npx ng build`.
- Schema changes go in a new Flyway migration; patient-facing text must exist in French and English;
  update `docs/contrat-api.md` and add an ADR for significant design decisions.
