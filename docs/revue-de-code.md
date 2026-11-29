# Guide de revue de code

Une revue sert à partager la connaissance et à attraper les défauts tôt. Elle ne sert pas à imposer un style
personnel : le formatage relève des outils, pas des commentaires.

## Ordre de lecture

1. **Le besoin** : la description et l'élément de travail. Le code résout-il le bon problème ?
2. **Les tests** : ils décrivent l'intention. Manque-t-il un cas limite (valeur nulle, fuseau horaire, doublon) ?
3. **Le domaine** : la règle métier est-elle au bon endroit (entité ou service), et une seule fois ?
4. **Les risques** : sécurité, données de santé, transactions, concurrence, performance (requêtes N+1).
5. **La lisibilité** : noms, taille des méthodes, commentaires qui expliquent le pourquoi.

## Questions à se poser

- Une donnée personnelle peut-elle se retrouver dans un journal ou une réponse ?
- Un utilisateur peut-il agir sur la ressource d'un autre en changeant un identifiant dans l'URL ?
- Que se passe-t-il si la base, Kafka ou Keycloak ne répond pas ?
- La migration de base de données est-elle rétrocompatible avec la version précédente de l'API ?
- Le changement casse-t-il un client (interface Angular, service de notifications, contrats Kafka) ?

## Formuler un commentaire

- Préfixer selon l'importance : **bloquant**, **suggestion**, **question**, **détail**.
- Expliquer le pourquoi et proposer une piste : « bloquant : cette requête est faite dans la boucle,
  ce qui donne une requête par rendez-vous; un `@EntityGraph` réglerait le problème. »
- Souligner aussi ce qui est bien fait, surtout pour un développeur junior.
