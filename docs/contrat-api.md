# Contrat d'API CliniFlow

Ce document fixe les échanges entre les composants. Toute modification passe par une revue de code.

## Adresses locales

| Composant | Adresse |
|---|---|
| Interface Angular (Compose : nginx ; développement : `ng serve`) | http://localhost:4303 |
| Portail patient React (Compose : nginx ; développement : `npm run dev`), relaie `/api` | http://localhost:4313 |
| API Spring Boot (développement) ; en Compose, relayée par nginx sur 4303 | http://localhost:8103 |
| Swagger UI | http://localhost:4303/swagger-ui.html |
| PostgreSQL 17 | localhost:55103 |
| Keycloak (surcharge `docker-compose.keycloak.yml`) | http://localhost:4303/realms/cliniflow |
| Kafka, Redis, service de notifications | réseau Docker interne seulement |

## Authentification

Rôles : `ADMIN`, `MEDECIN`, `INFIRMIER`, `ACCUEIL`, `PATIENT`. Chaque appel porte `Authorization: Bearer <jeton>`.

- **Mode démo** (défaut) : `POST /api/auth/jeton` `{ "nomUtilisateur": "infirmier.demo", "motDePasse": "Demo123!" }`
  renvoie `{ "accessToken": "...", "tokenType": "Bearer", "expiresIn": 28800, "utilisateur": { ... } }`. Clés publiques : `GET /api/auth/jwks`.
  Liste des comptes : `GET /api/auth/comptes`. Profil courant : `GET /api/moi`.
- **Mode Keycloak** (profil `keycloak`) : royaume `cliniflow`, client public `cliniflow-web` (code d'autorisation + PKCE).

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

### Rapport quotidien serverless

- `GET /api/rapports/export?date=2026-11-30` : export JSON du jour, tel que déposé dans S3 (`exports/AAAA-MM-JJ.json`)
- `POST /api/rapports/quotidien?date=2026-11-30` : exécute la machine à états `rapport_quotidien.asl.json`
  (ValiderExport → VerifierNombre → GenererRapport) avec le code Java des Lambda ; renvoie `statut`
  (`SUCCES`, `AUCUN_RENDEZ_VOUS`, `ECHEC`), `etapes`, `rapport` et `csv`. Rôles `ADMIN`, `MEDECIN`.

### Avis aux patients, clinique et tableau de bord

- `GET /api/avis?rendezVousId=10` : journal des avis envoyés (coordonnées masquées). Rôles `ACCUEIL`, `MEDECIN`, `ADMIN`
- `GET /api/clinique` : heures d'ouverture et professionnels
- `GET /api/rendez-vous/disponibilites?date=2026-11-30&professionnel=Dre%20Martin` : plages libres de 30 minutes
- `POST /api/rendez-vous/{id}/completion` : rendez-vous confirmé → complété. Rôles `MEDECIN`, `INFIRMIER`, `ADMIN`
- `GET /api/tableau-de-bord` : indicateurs du jour pour la console du personnel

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

Le service de notifications publie ensuite, pour chaque canal, un compte rendu sur `notifications.envoyees` :

```json
{ "evenementId": "8c1f0b8e-...", "rendezVousId": 10, "patientId": 1, "canal": "SMS",
  "destinataireMasque": "***-***-0101", "sujet": "CliniFlow : rendez-vous confirmé", "corps": "Bonjour Julie, ...",
  "statut": "ENVOYE", "fournisseur": "sandbox-sms", "identifiantFournisseur": "sandbox-sms-...", "erreur": null,
  "traiteeLe": "2026-11-29T19:18:59Z" }
```

Les messages invalides partent sur `rendezvous.confirmes.dlq`.
