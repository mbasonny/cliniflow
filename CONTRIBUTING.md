# Contribuer à CliniFlow

## Flux de travail Git

1. Créer une branche courte depuis `main` : `fonction/123-consignation-appel` ou `correctif/130-masquage-nam`.
2. Faire des commits petits et lisibles, au format Conventional Commits :
   `feat(appel): calculer l'orientation`, `fix(patient): masquer le NAM`, `test(triage): cas pédiatriques`.
3. Ouvrir une demande de fusion vers `main`. La chaîne CI doit être verte.
4. Au moins une approbation est exigée, plus celle des responsables listés dans `CODEOWNERS`.
5. Fusion par « squash » : un commit par fonctionnalité dans l'historique de `main`.

## Définition de terminé

- Le code est revu et approuvé.
- Les tests automatisés couvrent la règle métier, y compris les cas limites.
- La couverture JaCoCo reste au-dessus du seuil et la barrière de qualité SonarQube passe.
- La documentation (contrat d'API, ADR, README) est à jour.
- La fonctionnalité est démontrée au responsable produit sur l'environnement de développement.

## Revue de code

Voir `docs/revue-de-code.md`.
