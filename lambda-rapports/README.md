# CliniFlow, rapport quotidien des rendez-vous (AWS serverless)

Chaque matin à 6 h UTC, EventBridge démarre une machine à états Step Functions :

1. `EntreeFournie` / `CalculerCleDuJour` : si l'entrée ne contient pas `bucket` et `cle`, la clé `exports/AAAA-MM-JJ.json` est calculée à partir de `$$.Execution.StartTime` (date UTC).
2. `ValiderExport` (Lambda `valider_export.app.handler`) : vérifie l'export et renvoie `{bucket, cle, nombre}`. Une `ExportInvalideError` mène à l'état `EchecValidation` (Fail).
3. `VerifierNombre` : si `nombre` vaut 0, la machine se termine sur `AucunRendezVous` (Succeed).
4. `GenererRapport` (Lambda `generer_rapport.app.handler`) : écrit `rapports/AAAA-MM-JJ.json` et `rapports/AAAA-MM-JJ.csv`, puis publie la métrique EMF `RendezVousTraites` (espace de noms `CliniFlow`).

Une alarme CloudWatch surveille `AWS/States ExecutionsFailed` et notifie un sujet SNS. L'abonnement par courriel est optionnel (paramètre `CourrielAlerte`).

## Structure

```
template.yaml                         Gabarit AWS SAM
statemachine/rapport_quotidien.asl.json
src/valider_export/app.py
src/generer_rapport/app.py, calculs.py (module pur)
src/requirements.txt                  Dépendances d'exécution
requirements-dev.txt                  Dépendances de test
events/exemple.json                   Événement de test
donnees/exports/2026-11-03.json       Export de 8 rendez-vous
tests/                                pytest + moto
```

## Tests locaux

```bash
python -m venv .venv && source .venv/bin/activate
pip install -r requirements-dev.txt
python -m pytest -q
cfn-lint template.yaml
```

## Déploiement

```bash
sam build
sam deploy --guided            # crée samconfig.toml lors du premier déploiement
```

Déposer l'export du jour, puis lancer la machine à états à la main :

```bash
BUCKET=cliniflow-rapports-<compte>-<region>
aws s3 cp donnees/exports/2026-11-03.json s3://$BUCKET/exports/2026-11-03.json
aws stepfunctions start-execution \
  --state-machine-arn <StateMachineArn> \
  --input "{\"bucket\": \"$BUCKET\", \"cle\": \"exports/2026-11-03.json\"}"
aws s3 ls s3://$BUCKET/rapports/
```

## Invocation locale d'une fonction

`sam local invoke` exige Docker et appelle le vrai S3 avec vos identifiants. Ajustez `bucket` dans `events/exemple.json` au préalable.

```bash
sam local invoke ValiderExportFunction --event events/exemple.json
sam local invoke GenererRapportFunction --event events/exemple.json
```

## Points à retenir pour l'examen Developer Associate

- Le client boto3 est créé hors du handler, il est donc réutilisé tant que l'environnement d'exécution reste « chaud ».
- Les journaux sont du JSON structuré (Powertools Logger), interrogeables avec CloudWatch Logs Insights.
- La métrique EMF est une ligne de journal : CloudWatch l'extrait de façon asynchrone, sans appel `PutMetricData`.
- Le nom de la classe d'exception Python devient le nom d'erreur que voient `Retry` et `Catch` dans Step Functions.
- Les expressions `cron` d'EventBridge sont en UTC.
