# ADR 0003 : Authentification déléguée à Keycloak, autorisation dans l'API

- Statut : accepté
- Date : 2026-10-28

## Décision

- Keycloak (OpenID Connect) authentifie les utilisateurs. Les clients web sont publics et utilisent
  le flux par code d'autorisation avec PKCE : aucun secret n'est stocké dans le navigateur.
- L'API est un serveur de ressources OAuth2 : elle vérifie la signature du JWT avec les clés publiques
  de Keycloak et lit les rôles dans `realm_access.roles`.
- Les règles d'accès par rôle sont centralisées dans `SecuriteConfig`.
- Mode démonstration (par défaut en local) : l'API émet elle-même des JWT RS256 de même forme que Keycloak
  (`preferred_username`, `realm_access.roles`, `patient_id`) pour les cinq comptes de démonstration,
  avec une paire de clés générée au démarrage. Le reste du code (règles d'accès, client Angular) est identique
  dans les deux modes. Le profil Spring `keycloak` désactive ce mode ; il ne doit jamais servir en production.
- Les accès d'un patient sont restreints à son propre dossier grâce à la revendication `patient_id`
  (protection contre l'accès direct à la ressource d'autrui, OWASP API1).

## Données de santé

- Le numéro d'assurance maladie est masqué dans les réponses de l'API.
- Les journaux ne contiennent jamais le courriel ni le téléphone complets.
- L'identité de l'infirmière qui consigne un appel vient du jeton, jamais du corps de la requête.
