# Contrat d'API CliniFlow

Ce document fixe les échanges entre les composants. Toute modification passe par une revue de code.

## Adresses locales

| Composant | Adresse |
|---|---|
| API Spring Boot | http://localhost:8080 |
| Keycloak | http://localhost:8180 (royaume `cliniflow`) |
| Console d'administration Angular | http://localhost:4200 |
| Portail patient React | http://localhost:5173 |
| Service de notifications Node.js | http://localhost:3001 |
| Kafka | localhost:9092 |

## Authentification

Keycloak, royaume `cliniflow`. Rôles de royaume : `ADMIN`, `MEDECIN`, `INFIRMIER`, `ACCUEIL`, `PATIENT`.
Clients publics (PKCE) : `cliniflow-admin` (Angular) et `cliniflow-portail` (React).
Chaque appel à l'API porte l'en-tête `Authorization: Bearer <jeton>`.

Utilisateurs de démonstration (mot de passe `Demo123!`) : `admin.demo`, `medecin.demo`, `infirmier.demo`, `accueil.demo`, `patient.demo`.

## Ressources REST (préfixe `/api`)

### Patients

- `GET /api/patients?recherche=texte` : liste de `PatientResponse`
- `GET /api/patients/{id}` : un `PatientResponse`
- `POST /api/patients` : corps `PatientRequest`, réponse 201 + `PatientResponse`

```json
// PatientRequest
{
  "nom": "Tremblay",
  "prenom": "Julie",
  "dateNaissance": "1985-04-12",
  "numeroAssuranceMaladie": "TREJ85541218",
  "courriel": "julie.tremblay@example.com",
  "telephone": "514-555-0101",
  "languePreferee": "FR"
}
// PatientResponse
{
  "id": 1,
  "nom": "Tremblay",
  "prenom": "Julie",
  "dateNaissance": "1985-04-12",
  "numeroAssuranceMaladieMasque": "TREJ ****1218",
  "courriel": "julie.tremblay@example.com",
  "telephone": "514-555-0101",
  "languePreferee": "FR"
}
```

### Rendez-vous

- `GET /api/rendez-vous?patientId=1` ou `GET /api/rendez-vous?date=2026-11-03`
- `POST /api/rendez-vous` : corps `RendezVousRequest`, réponse 201
- `POST /api/rendez-vous/{id}/confirmation` : confirme et publie un événement Kafka
- `POST /api/rendez-vous/{id}/annulation`

```json
// RendezVousRequest
{ "patientId": 1, "debut": "2026-11-03T09:30:00", "dureeMinutes": 30,
  "motif": "Suivi de diabète", "professionnel": "Dre Martin" }
// RendezVousResponse
{ "id": 10, "patientId": 1, "patientNomComplet": "Julie Tremblay",
  "debut": "2026-11-03T09:30:00", "fin": "2026-11-03T10:00:00",
  "motif": "Suivi de diabète", "professionnel": "Dre Martin",
  "statut": "PLANIFIE" }
```

Valeurs de `statut` : `PLANIFIE`, `CONFIRME`, `ANNULE`, `COMPLETE`.

### Triage

- `POST /api/triage/evaluation`

```json
// EvaluationTriageRequest
{ "age": 34, "frequenceCardiaque": 128, "saturationOxygene": 91,
  "temperature": 39.4, "douleur": 7, "etatConscience": "ALERTE" }
// EvaluationTriageResponse
{ "niveau": 2, "libelle": "Très urgent", "delaiMaximalMinutes": 15,
  "orientation": "URGENCE", "strategie": "ADULTE",
  "raisons": ["Saturation en oxygène inférieure à 92 %", "Fréquence cardiaque anormale",
              "Douleur modérée", "Fièvre"] }
```

La réponse contient aussi `orientation` : `APPEL_911` (niveau 1), `URGENCE` (niveaux 2 et 3), `CONSULTATION_24_48H` (niveau 4), `AUTOSOINS` (niveau 5).

`etatConscience` : `ALERTE`, `CONFUS`, `INCONSCIENT`. Les niveaux 1 à 5 suivent l'esprit de l'Échelle canadienne de triage et de gravité (ÉTG).

### Consultation téléphonique (contexte Info-Santé 8-1-1)

Une infirmière reçoit un appel, saisit les signes rapportés, le système calcule le niveau et l'orientation, puis l'appel est consigné.

- `POST /api/appels` : rôles `INFIRMIER`, `MEDECIN`, réponse 201
- `GET /api/appels?date=2026-11-03` : appels reçus ce jour-là

```json
// AppelRequest
{ "patientId": 1, "nomAppelant": "Julie Tremblay", "telephoneAppelant": "514-555-0101",
  "motif": "Fièvre et difficulté à respirer", "notes": "Symptômes depuis 2 jours",
  "evaluation": { "age": 34, "frequenceCardiaque": 128, "saturationOxygene": 91,
                  "temperature": 39.4, "douleur": 7, "etatConscience": "ALERTE" } }
// AppelResponse
{ "id": 5, "recuLe": "2026-11-03T14:05:12Z", "patientId": 1, "nomAppelant": "Julie Tremblay",
  "motif": "Fièvre et difficulté à respirer", "niveau": 2, "libelle": "Très urgent",
  "orientation": "URGENCE", "infirmiere": "infirmier.demo", "notes": "Symptômes depuis 2 jours" }
```

### Rapports (SQL avancé)

- `GET /api/rapports/appels-par-niveau?debut=2026-11-01&fin=2026-11-30` : rôles `ADMIN`, `MEDECIN`

```json
[ { "niveau": 2, "nombre": 14, "pourcentage": 23.33, "dureeMoyenneEntreAppelsMinutes": 41.5 } ]
```

### Migration de données (Access vers PostgreSQL)

- `POST /api/migration/patients` : rôle `ADMIN`, `multipart/form-data`, champ `fichier` (CSV exporté d'Access, séparateur `;`, encodage UTF-8)

Colonnes : `NOM;PRENOM;DATE_NAISSANCE;NO_RAMQ;COURRIEL;TELEPHONE;LANGUE` (date au format `AAAA-MM-JJ` ou `JJ/MM/AAAA`).

```json
// RapportMigration
{ "lignesLues": 120, "importees": 116, "rejetees": 4,
  "erreurs": [ { "ligne": 7, "message": "NO_RAMQ : format attendu 4 lettres puis 8 chiffres" } ] }
```

### Interopérabilité

- `GET /fhir/Patient/{id}` : ressource FHIR R4 `Patient`, type `application/fhir+json`

## Erreurs

Format `ProblemDetail` (RFC 9457) : `type`, `title`, `status`, `detail`, `instance`.

## Événement Kafka

Sujet : `rendezvous.confirmes`. Clé : identifiant du rendez-vous. Valeur JSON :

```json
{
  "evenementId": "8c1f0b8e-6a1e-4b8a-9d1a-2f3c4d5e6f70",
  "rendezVousId": 10,
  "patientId": 1,
  "patientPrenom": "Julie",
  "courriel": "julie.tremblay@example.com",
  "telephone": "514-555-0101",
  "langue": "FR",
  "debut": "2026-11-03T09:30:00",
  "professionnel": "Dre Martin",
  "survenuLe": "2026-10-28T13:05:00Z"
}
```
