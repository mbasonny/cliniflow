## Objet

<!-- Ce que la modification change, en une ou deux phrases. Lien vers l'élément de travail : AB#123 ou #123 -->

## Comment vérifier

<!-- Étapes concrètes pour la personne qui fait la revue : commande, écran, jeu de données -->

## Liste de contrôle

- [ ] Les tests unitaires couvrent la nouvelle logique métier
- [ ] Les tests passent en local (`./mvnw verify`, `npm run test:ci` dans `frontend/`)
- [ ] Le contrat d'API (`docs/contrat-api.md`) est à jour si une ressource change
- [ ] Une migration Flyway est ajoutée (jamais une migration existante modifiée)
- [ ] Aucune donnée personnelle de santé dans les journaux
- [ ] Les textes visibles existent en français et en anglais
- [ ] Une décision d'architecture importante est consignée dans `docs/adr/`
