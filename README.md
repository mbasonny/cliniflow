<p align="center">
  <img src="docs/logo.svg" alt="CliniFlow" width="112" height="112">
</p>

<h1 align="center">CliniFlow</h1>

<p align="center">
  <b>Consultation téléphonique avec aide au triage, rendez-vous, avis aux patients et rapports serverless.</b><br>
  <i>Phone consultation with triage support, appointments, patient notifications and serverless reports.</i>
</p>

<p align="center">
  <img alt="Java 21" src="https://img.shields.io/badge/Java-21-0E7C7B">
  <img alt="Spring Boot 3.4" src="https://img.shields.io/badge/Spring%20Boot-3.4-0E7C7B">
  <img alt="Angular 19" src="https://img.shields.io/badge/Angular-19-0B3C49">
  <img alt="React 18" src="https://img.shields.io/badge/React-18-0B3C49">
  <img alt="PostgreSQL 17" src="https://img.shields.io/badge/PostgreSQL-17-0B3C49">
  <img alt="Kafka" src="https://img.shields.io/badge/Kafka-KRaft-0B3C49">
  <img alt="License MIT" src="https://img.shields.io/badge/license-MIT-5EEAD4">
</p>

<p align="center">
  <img src="docs/screenshot.png" alt="Page d'accueil CliniFlow / CliniFlow landing page" width="900">
</p>

> **Démonstration : toutes les données sont fictives.** Les seuils de triage s'inspirent de l'Échelle canadienne
> de triage et de gravité (ÉTG / CTAS) mais CliniFlow n'est pas un outil clinique.
> **Demo: all data is fictional.** Triage thresholds are inspired by CTAS; this is not a clinical tool.

---

## FR

### Fonctionnalités

| | |
|---|---|
| **Consultation téléphonique (8-1-1)** | L'infirmière saisit les signes rapportés ; deux stratégies de triage (adulte, pédiatrique) proposent un niveau ÉTG de 1 à 5, une orientation, un délai visé et les raisons. L'appel est consigné et peut mener à un rendez-vous. |
| **Patients et rendez-vous** | Dossiers (NAM masqué, unicité), agenda par professionnel, plages libres de 30 min, chaîne de validation (heures d'ouverture, jour ouvrable, chevauchement → 422), cycle de vie planifié → confirmé → complété / annulé, verrouillage optimiste. |
| **Avis par courriel et SMS via Kafka** | Chaque confirmation publie `rendezvous.confirmes` (après validation de la transaction). Le service de notifications Spring Boot compose le message dans la langue du patient, l'envoie par des canaux bac à sable, réessaie, isole les messages invalides (DLQ) et publie un compte rendu que l'API consigne de façon idempotente. |
| **Portail patient React (FR/EN)** | Application React 18 + TypeScript (Vite, Tailwind CSS, Vitest) sur http://localhost:4313 : connexion du patient, mes rendez-vous (à venir, historique), demande de rendez-vous sur une plage libre, annulation, messages d'erreur de l'API (`ProblemDetail`) affichés au patient. Mode démo ou Keycloak, comme le reste de la plateforme. |
| **Console du personnel** | Application Angular 19 sur http://localhost:4303 : page d'accueil FR/EN, console filtrée par rôle (tableau de bord, appels, triage, patients, rendez-vous, avis, rapports, migration). Elle garde aussi une vue patient simplifiée (`/portail`). |
| **Rapport quotidien serverless** | Step Functions orchestre deux Lambda Java 21 (`ValiderExport`, `GenererRapport`) sur l'export du jour déposé dans S3 → rapport JSON + CSV. En local, l'API exécute le même code en suivant la machine à états, et la console affiche chaque état. |
| **Reprise de l'ancien système Access** | Import d'un export CSV d'Access : normalisation, mêmes validations que l'API, rapport ligne par ligne. |
| **Sécurité** | JWT RS256, rôles `ADMIN`, `MEDECIN`, `INFIRMIER`, `ACCUEIL`, `PATIENT`, accès du patient limité à son dossier (`patient_id`), erreurs `ProblemDetail` (RFC 9457), en-têtes CSP. Mode démo autonome ou Keycloak (OIDC + PKCE). |
| **Exploitation** | Actuator + Prometheus, tableau Grafana, journaux JSON pour ELK, manifestes Kubernetes (Kustomize) et Argo CD, pipelines GitHub Actions, Jenkins et Azure DevOps, test de charge JMeter. |

<p align="center">
  <img src="docs/screenshot-app.png" alt="Console du personnel" width="440">
  <img src="docs/screenshot-portail.png" alt="Portail patient" width="440">
</p>

### Architecture

```mermaid
flowchart LR
  navigateur["Personnel<br/>Angular 19"] -->|":4303"| nginx["nginx<br/>SPA + relais"]
  patient["Patient<br/>React 18"] -->|":4313"| nginxp["nginx<br/>portail + relais /api"]
  nginx -->|"/api, /fhir, /swagger-ui"| api["API Spring Boot 3.4<br/>Java 21"]
  nginxp -->|"/api"| api
  nginx -. "/realms (option)" .-> keycloak["Keycloak 26"]
  api --> postgres[("PostgreSQL 17<br/>Flyway")]
  api --> redis[("Redis<br/>cache")]
  api -->|"rendezvous.confirmes"| kafka{{"Kafka 4 (KRaft)"}}
  kafka --> notif["Service de notifications<br/>Spring Boot"]
  notif -->|"notifications.envoyees"| kafka
  notif -. "invalides" .-> dlq["rendezvous.confirmes.dlq"]
  kafka -->|"comptes rendus"| api
  api -. "export du jour" .-> s3[("S3")]
  s3 --> sfn["Step Functions"]
  sfn --> l1["λ ValiderExport"] --> l2["λ GenererRapport"]
  api -. "/actuator/prometheus" .-> prom["Prometheus → Grafana"]
```

Patrons utilisés : **Stratégie** (triage adulte / pédiatrique), **Chaîne de responsabilité** (validation des rendez-vous),
**Observateur** (événements de domaine publiés après validation), **Adaptateur** (FHIR R4, stockage S3 / mémoire,
avis Kafka / local), **Fabrique** (canaux de notification). Décisions consignées dans [`docs/adr/`](docs/adr).

### Pile technique

| Domaine | Technologies |
|---|---|
| API | Java 21, Spring Boot 3.4, Spring Data JPA, Spring Security (resource server), Bean Validation, springdoc-openapi |
| Données | PostgreSQL 17, Flyway, Redis (cache) |
| Messagerie | Apache Kafka 4 (KRaft), Spring Kafka, contrats partagés (`cliniflow-contrats`) |
| Authentification | Jetons de démonstration RS256 ou Keycloak 26 (OIDC, PKCE) |
| Console du personnel | Angular 19 (composants autonomes, signaux, routes paresseuses), keycloak-js, nginx |
| Portail patient | React 18, TypeScript 5, Vite 6, Tailwind CSS 4, keycloak-js, nginx |
| Serverless | AWS Lambda (Java 21, SnapStart), Step Functions, S3, AWS SAM |
| Déploiement | Docker, Docker Compose, Kubernetes (Kustomize), Argo CD |
| Observabilité | Micrometer, Prometheus, Grafana, ELK (Elasticsearch, Kibana, Filebeat) |
| Qualité | JUnit 5, Mockito, AssertJ, MockMvc, Cucumber, Testcontainers, Kafka embarqué, Jasmine/Karma, Vitest + Testing Library, JaCoCo, JMeter |
| CI/CD | GitHub Actions, Jenkins, Azure DevOps, SonarQube |

### Structure du projet

```
cliniflow/
├── pom.xml, mvnw                 # POM parent (réacteur Maven) et Maven Wrapper
├── cliniflow-contrats/           # Messages Kafka partagés (records Java), composition FR/EN, masquage
├── backend/                      # API Spring Boot : patient, rendezvous, triage, appel, avis, rapport, fhir, migration, auth
│   └── src/main/resources/db/migration/   # Migrations Flyway V1 à V4
├── notification-service/         # Consommateur Kafka : canaux courriel/SMS bac à sable, idempotence, DLQ
├── lambda-rapports/              # Lambda Java + machine à états (statemachine/) + modèle SAM (template.yaml)
├── frontend/                     # Angular 19 : accueil, connexion, console du personnel (et vue patient) ; nginx
├── portail-patient/              # Portail patient React 18 + TypeScript (Vite, Tailwind, Vitest) ; nginx
├── infra/                        # Keycloak (royaume), Prometheus, Grafana, Filebeat
├── k8s/                          # Kustomize (base, overlays/dev) et application Argo CD
├── perf/jmeter/                  # Test de charge
├── donnees/migration/            # Exemple d'export Access (CSV fictif)
├── docs/                         # Contrat d'API, ADR, guide de revue, logo, captures
├── docker-compose.yml            # Pile complète ; docker-compose.keycloak.yml : surcharge Keycloak
└── Jenkinsfile, azure-pipelines.yml, .github/workflows/ci.yml
```

### Prérequis

- **Docker** avec Compose v2 (pour la pile complète et les tests Testcontainers)
- Pour le mode développement : **JDK 21** et **Node.js 22** (Maven n'est pas nécessaire : `./mvnw`)
- Ports libres : **4303** (console du personnel), **4313** (portail patient), **8103** (API en développement), **55103** (PostgreSQL)

### Lancer en local

**Option 1 : tout avec Docker Compose**

```bash
git clone https://github.com/mbasonny/cliniflow.git && cd cliniflow
docker compose up --build
```

Ouvrez **http://localhost:4313** pour le portail patient (compte `patient.demo`) et **http://localhost:4303** pour la
console du personnel. Swagger UI : http://localhost:4303/swagger-ui.html. Ports modifiables avec `PORTAIL_PORT` et `FRONTEND_PORT`.
La première construction prend quelques minutes (dépendances Maven et npm, mises en cache ensuite).
Arrêt et nettoyage : `docker compose down -v`.

> Si votre version de Docker Compose plante pendant la construction (`panic: ... doBuildBake`), relancez avec
> `COMPOSE_BAKE=false docker compose up --build`.

Variantes :

```bash
# Authentification Keycloak (royaume importé, mêmes comptes) au lieu du jeton de démonstration, console et portail
docker compose -f docker-compose.yml -f docker-compose.keycloak.yml up --build
# Prometheus + Grafana (Grafana sous http://localhost:4303/grafana/, admin / admin)
docker compose --profile observabilite up -d
# Elasticsearch + Kibana + Filebeat (Kibana sous http://localhost:4303/kibana/ ; images lourdes, ~2 Go de RAM)
docker compose --profile elk up -d
```

**Option 2 : mode développement (rechargement à chaud de l'interface)**

```bash
docker compose up -d postgres                    # PostgreSQL 17 sur localhost:55103
./mvnw -pl backend -am spring-boot:run           # API sur http://localhost:8103 (Kafka désactivé : avis en bac à sable local)
cd frontend && npm ci && npm start               # console : http://localhost:4303, relais /api vers 8103
cd portail-patient && npm ci && npm run dev      # portail patient : http://localhost:4313, relais /api vers 8103
```

Pour tester le vrai circuit Kafka en développement, lancez la pile Compose complète (option 1).

**Comptes de démonstration** (mot de passe commun **`Demo123!`**) :

| Utilisateur | Rôle | Accès |
|---|---|---|
| `infirmier.demo` | INFIRMIER | Ligne de consultation, triage, patients, rendez-vous |
| `medecin.demo` | MEDECIN | Triage, rendez-vous, avis, rapports, FHIR |
| `accueil.demo` | ACCUEIL | Patients, agenda, avis |
| `admin.demo` | ADMIN | Tout, dont la migration Access et les rapports |
| `patient.demo` | PATIENT | Portail patient (http://localhost:4313) de Julie Tremblay (dossier 1) |

Au démarrage, l'API crée un jeu de données daté autour d'aujourd'hui (rendez-vous, appels, avis) : désactivez-le avec `DEMO_DATA=false`.

### Tests

```bash
./mvnw verify                                    # Tous les tests Java (Docker requis pour Testcontainers)
cd frontend && npm run test:ci                   # Tests Angular (Chrome headless ; CHROME_BIN si besoin)
cd portail-patient && npm test                   # Tests du portail patient React (Vitest, jsdom)
```

| Module | Contenu |
|---|---|
| `cliniflow-contrats` | 11 tests : composition des messages FR/EN, masquage |
| `lambda-rapports` | 16 tests : validation de l'export, calculs, CSV, gestionnaires Lambda, exécution de la machine à états |
| `backend` | 38 tests unitaires (JUnit 5, Mockito, AssertJ) + 5 scénarios Cucumber + 20 tests d'intégration (MockMvc + PostgreSQL 17 Testcontainers, `@DataJpaTest`, jeu de démonstration) ; seuil JaCoCo 70 % |
| `notification-service` | 10 tests, dont un test de bout en bout avec Kafka embarqué (KRaft) |
| `frontend` | 21 tests Jasmine/Karma : JWT, intercepteurs, service d'authentification, i18n, page d'accueil, triage |
| `portail-patient` | 43 tests Vitest + Testing Library : connexion (démo, refus, session expirée, déconnexion), mes rendez-vous, annulation, demande de rendez-vous et plages libres, erreurs `ProblemDetail`, validation, configuration, JWT |

Test de charge : `jmeter -n -t perf/jmeter/cliniflow-charge.jmx -Jport=8103 -Jutilisateurs=20 -Jduree=120 -l resultats.jtl`.

### Variables d'environnement

Les valeurs par défaut conviennent au développement local ; copiez `.env.example` en `.env` pour personnaliser Compose.

| Variable | Défaut | Rôle |
|---|---|---|
| `PORT` | `8103` | Port HTTP de l'API |
| `DB_URL` | `jdbc:postgresql://localhost:55103/cliniflow` | Connexion JDBC |
| `DB_USER` / `DB_PASSWORD` | `cliniflow` / `cliniflow` | Identifiants PostgreSQL (développement) |
| `DB_PORT` | `55103` | Port PostgreSQL publié par Compose |
| `FRONTEND_PORT` | `4303` | Port de la console du personnel publié par Compose |
| `PORTAIL_PORT` | `4313` | Port du portail patient React publié par Compose |
| `SECURITY_MODE` | `demo` | `demo` (jetons émis par l'API) ; le profil Spring `keycloak` passe en OIDC |
| `DEMO_PASSWORD` | `Demo123!` | Mot de passe des comptes de démonstration |
| `JWT_ISSUER` | `http://localhost:8103/cliniflow-demo` | Émetteur des jetons de démonstration |
| `KEYCLOAK_ISSUER` / `KEYCLOAK_JWK_SET_URI` | voir `application-keycloak.yml` | Émetteur et clés publiques Keycloak |
| `KAFKA_ENABLED` | `false` (`true` en Compose) | Active la publication Kafka ; sinon avis en bac à sable local |
| `KAFKA_BROKERS` | `localhost:9092` | Adresse des courtiers Kafka |
| `CACHE_TYPE` / `REDIS_HOST` | `simple` / `localhost` | `redis` en Compose |
| `CORS_ORIGINS` | `http://localhost:4303,http://localhost:4313` | Origines autorisées |
| `DEMO_DATA` | `true` | Jeu de données relatif à aujourd'hui |
| `AUTH_MODE` | `demo` | Mode d'authentification de la console et du portail (écrit dans `/config.json` au démarrage de nginx) |

### API et documentation

- Swagger UI : http://localhost:4303/swagger-ui.html (ou :8103 en développement) ; OpenAPI : `/v3/api-docs`
- Obtenir un jeton : `curl -X POST localhost:8103/api/auth/jeton -H 'Content-Type: application/json' -d '{"nomUtilisateur":"medecin.demo","motDePasse":"Demo123!"}'`
- Contrat d'API et événements Kafka : [`docs/contrat-api.md`](docs/contrat-api.md)
- Décisions d'architecture : [`docs/adr/`](docs/adr) · Déploiement AWS des Lambda : `lambda-rapports/template.yaml` (`sam build && sam deploy --guided`)

### Contribuer

Branches courtes depuis `main`, Conventional Commits, demande de fusion avec CI verte ; voir [CONTRIBUTING.md](CONTRIBUTING.md).

### Licence

[MIT](LICENSE) © 2025 Sonny MBA

---

## EN

### Features

- **Phone consultation (8-1-1-style line)**: the nurse records reported vital signs; adult and paediatric triage strategies suggest a CTAS level (1 to 5), a disposition, a target delay and the reasons. Calls are logged and can lead to an appointment.
- **Patients and appointments**: patient records (masked health card number), per-provider schedule, free 30-minute slots, validation chain (opening hours, business days, overlap → 422), planned → confirmed → completed / cancelled lifecycle, optimistic locking.
- **Email/SMS notifications through Kafka**: each confirmation publishes `rendezvous.confirmes` after commit. A Spring Boot notification service writes the message in the patient's language, sends it through sandbox channels, retries, routes invalid messages to a DLQ and publishes a delivery report that the API stores idempotently.
- **React patient portal (FR/EN)**: a React 18 + TypeScript app (Vite, Tailwind CSS, Vitest) at http://localhost:4313. Patients sign in, see their upcoming and past appointments, request an appointment on a free slot and cancel one. API errors (`ProblemDetail`) are shown to the patient. It supports demo mode or Keycloak, like the rest of the platform.
- **Staff console**: an Angular 19 app at http://localhost:4303 with a FR/EN landing page and a role-filtered console. It also keeps a simplified patient view (`/portail`).
- **Serverless daily report**: Step Functions orchestrates two Java 21 Lambdas (`ValiderExport`, `GenererRapport`) over the daily S3 export, producing JSON and CSV. Locally, the API runs the same handler code following the state machine, and the console shows each state.
- **Legacy Access migration**: CSV import with normalisation, the same validation rules as the API and a per-line report.
- **Security and operations**: RS256 JWT, five roles, patient-scoped access, RFC 9457 errors; standalone demo mode or Keycloak (OIDC + PKCE). Prometheus/Grafana, JSON logs for ELK, Kubernetes + Argo CD, GitHub Actions / Jenkins / Azure DevOps pipelines, JMeter.

### Architecture

See the diagram in the French section above. Staff browsers talk to nginx on port 4303, which serves the Angular SPA and proxies `/api`, `/fhir` and Swagger to the API, plus Keycloak and Grafana when those are enabled. Patients use the React portal on port 4313, whose own nginx serves the Vite build and proxies `/api` to the same API. The API owns PostgreSQL (Flyway) and Redis. It publishes appointment events to Kafka and consumes delivery reports from the notification service. The daily report runs on Step Functions + Lambda on AWS, or in-process locally.

### Tech stack

| Area | Technologies |
|---|---|
| Patient portal | React 18, TypeScript 5, Vite 6, Tailwind CSS 4, Vitest + Testing Library, keycloak-js, nginx |
| Staff console | Angular 19, keycloak-js, nginx, Jasmine/Karma |

Back end and platform: Java 21 · Spring Boot 3.4 · Spring Data JPA · Flyway · PostgreSQL 17 · Redis · Kafka 4 (KRaft) · Keycloak 26 · AWS Lambda (Java) · Step Functions · AWS SAM · Docker · Kubernetes · Argo CD · Prometheus · Grafana · ELK · JUnit 5 · Mockito · AssertJ · Cucumber · Testcontainers · Jasmine/Karma · JMeter.

### Project structure

The layout is the same as in the French section: `cliniflow-contrats`, `backend`, `notification-service`, `lambda-rapports`, `frontend` (Angular staff console), `portail-patient` (React patient portal), `infra`, `k8s`, `perf`, `docs`.

### Prerequisites

Docker with Compose v2. For dev mode, add JDK 21 and Node.js 22. Ports 4303 (staff console), 4313 (patient portal), 8103 and 55103 must be free.

### Run locally

```bash
git clone https://github.com/mbasonny/cliniflow.git && cd cliniflow
docker compose up --build            # patient portal: http://localhost:4313 · staff console: http://localhost:4303
docker compose down -v               # stop and clean up
```

Override the published ports with `PORTAIL_PORT` and `FRONTEND_PORT`.

- **If Compose crashes during the build** (`panic: ... doBuildBake`), rerun with `COMPOSE_BAKE=false docker compose up --build`.
- **Keycloak instead of demo tokens** (staff console and patient portal):

  ```bash
  docker compose -f docker-compose.yml -f docker-compose.keycloak.yml up --build
  ```

- **Monitoring:** add `--profile observabilite` for Prometheus and Grafana, or `--profile elk` for the ELK stack (Grafana at http://localhost:4303/grafana/, Kibana at http://localhost:4303/kibana/).

**Dev mode:**

```bash
docker compose up -d postgres
./mvnw -pl backend -am spring-boot:run       # API on :8103, Kafka off (local sandbox notifications)
cd frontend && npm ci && npm start           # staff console on :4303, proxies /api to :8103
cd portail-patient && npm ci && npm run dev  # patient portal on :4313, proxies /api to :8103
```

**Demo accounts** (password **`Demo123!`**):

| Account | Role |
|---|---|
| `infirmier.demo` | nurse |
| `medecin.demo` | physician |
| `accueil.demo` | front desk |
| `admin.demo` | administrator |
| `patient.demo` | patient portal (http://localhost:4313), Julie Tremblay |

### Tests

- **Java:** `./mvnw verify` (Docker required). It runs:
  - unit tests
  - Cucumber
  - embedded Kafka
  - Testcontainers PostgreSQL 17
  - the JaCoCo gate
- **Angular:** `cd frontend && npm run test:ci`.
- **React patient portal:** `cd portail-patient && npm test` (43 Vitest + Testing Library tests: sign-in, my appointments, cancellation, appointment request, API error notices).

The per-module counts are in the French section.

### Environment variables

See the table in the French section and `.env.example`. Every default is a harmless development value, and the repository contains no secrets.

### API / Swagger

- **Swagger UI:** http://localhost:4303/swagger-ui.html
- **OpenAPI:** `/v3/api-docs`
- **Get a demo token:** `POST /api/auth/jeton` with `{"nomUtilisateur":"medecin.demo","motDePasse":"Demo123!"}`
- **Full contract and Kafka events:** [`docs/contrat-api.md`](docs/contrat-api.md)

### Contributing

Fork, branch from `main`, use Conventional Commits and open a PR with green CI. See [CONTRIBUTING.md](CONTRIBUTING.md).

### License

[MIT](LICENSE) © 2025 Sonny MBA
