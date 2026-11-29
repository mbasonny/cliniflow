# CliniFlow

Mini plateforme de santé construite pour démontrer un développement full stack de bout en bout :
consultation téléphonique avec aide au triage (contexte de type Info-Santé 8-1-1), gestion des patients
et des rendez-vous, avis aux patients, rapports et reprise de données depuis un ancien système Access.

> Projet de démonstration. Les seuils de triage s'inspirent de l'Échelle canadienne de triage et de gravité,
> mais ne constituent pas un outil clinique. Toutes les données sont fictives.

## Architecture

```mermaid
flowchart LR
    A[Console Angular<br/>personnel] -->|JWT| API
    P[Portail React<br/>patients] -->|JWT| API
    K[Keycloak<br/>OIDC] -.jetons.-> A
    K -.jetons.-> P
    API[API Spring Boot<br/>Java 21] --> DB[(PostgreSQL<br/>Flyway)]
    API --> R[(Redis<br/>cache)]
    API -->|rendezvous.confirmes| KF[[Kafka]]
    KF --> N[Notifications<br/>Node.js]
    S3[(S3 exports)] --> SF{{Step Functions}}
    SF --> L1[Lambda<br/>validation]
    SF --> L2[Lambda<br/>rapport]
    API -. métriques .-> PR[Prometheus] --> G[Grafana]
    API -. journaux JSON .-> F[Filebeat] --> E[Elasticsearch] --> KB[Kibana]
```

| Dossier | Contenu | Technologies |
|---|---|---|
| `backend` | API REST, règles métier, sécurité | Java 21, Spring Boot 3, JPA, Flyway, Kafka, Redis, OpenAPI |
| `frontend-admin` | Console du personnel | Angular 17, signaux, RxJS, formulaires réactifs |
| `portail-patient` | Portail patient bilingue | React 18, TypeScript 5, Tailwind CSS |
| `notification-service` | Avis par courriel et SMS | Node.js, TypeScript, kafkajs, Prometheus |
| `lambda-rapports` | Rapport quotidien | Python, AWS Lambda, Step Functions, S3, SAM |
| `infra` | Keycloak, Prometheus, Grafana, ELK | Docker Compose |
| `k8s` | Déploiement | Kubernetes, Kustomize, Argo CD |
| `perf` | Test de charge | JMeter |
| `docs` | Contrat d'API, ADR, guide de revue | Markdown |

## Démarrer

```bash
docker compose up -d --build
# Métriques : docker compose --profile observabilite up -d   puis http://localhost:3000
# Journaux  : docker compose --profile elk up -d             puis http://localhost:5601
```

| Service | Adresse |
|---|---|
| Console d'administration | http://localhost:4200 |
| Portail patient | http://localhost:5173 |
| Documentation de l'API (Swagger) | http://localhost:8080/swagger-ui.html |
| Keycloak | http://localhost:8180 (admin / admin) |

Utilisateurs de démonstration, mot de passe `Demo123!` : `admin.demo`, `medecin.demo`, `infirmier.demo`,
`accueil.demo`, `patient.demo`.

## Tests

```bash
cd backend && mvn verify                 # unitaires, Cucumber, Testcontainers, seuil JaCoCo
cd frontend-admin && npm ci && npm run test:ci
cd portail-patient && npm ci && npm test
cd notification-service && npm ci && npm test
cd lambda-rapports && pip install -r requirements-dev.txt && python -m pytest -q
jmeter -n -t perf/jmeter/cliniflow-charge.jmx -Jutilisateurs=20 -Jduree=120 -l resultats.jtl -e -o rapport
```

## Intégration continue

Le même processus est décrit pour trois outils : `.github/workflows/ci.yml` (GitHub Actions),
`azure-pipelines.yml` (Azure DevOps) et `Jenkinsfile` (Jenkins). Le déploiement suit le modèle GitOps :
la chaîne met à jour `k8s/overlays/dev` et Argo CD synchronise le cluster.

## Décisions d'architecture

Voir `docs/adr/`.
