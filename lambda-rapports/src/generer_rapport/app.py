"""Fonction Lambda GenererRapport.

Cette fonction reçoit la sortie de ValiderExport ({bucket, cle, nombre}), relit
l'export, calcule les statistiques avec le module pur calculs et écrit deux objets
dans le même bucket : rapports/AAAA-MM-JJ.json et rapports/AAAA-MM-JJ.csv.
"""

from __future__ import annotations

import json
import os
import re
from datetime import datetime, timezone
from typing import Any

import boto3
from aws_lambda_powertools import Logger, Metrics
from aws_lambda_powertools.metrics import MetricUnit

from generer_rapport.calculs import construire_rapport, rapport_en_csv

# Journalisation JSON structurée sur la sortie standard, envoyée vers CloudWatch Logs.
logger = Logger()

# Powertools Metrics produit des métriques au format EMF (Embedded Metric Format).
# Il s'agit d'une ligne JSON spéciale, écrite dans les journaux, qui contient une
# clé "_aws" décrivant l'espace de noms, les dimensions et les métriques. CloudWatch
# Logs reconnaît ce format et en extrait automatiquement des métriques CloudWatch,
# sans appel synchrone à l'API PutMetricData : aucune latence ajoutée et aucune
# permission cloudwatch:PutMetricData nécessaire. L'espace de noms vient de la
# variable d'environnement POWERTOOLS_METRICS_NAMESPACE.
metrics = Metrics()

PREFIXE_RAPPORTS = os.environ.get("PREFIXE_RAPPORTS", "rapports/")
MOTIF_CLE = re.compile(r"(\d{4}-\d{2}-\d{2})\.json$")

# Client créé hors du handler : il est initialisé une seule fois par environnement
# d'exécution, puis réutilisé par toutes les invocations « à chaud ».
s3 = boto3.client("s3")


def date_depuis_cle(cle: str) -> str:
    """Extrait la date AAAA-MM-JJ de la clé de l'export."""
    correspondance = MOTIF_CLE.search(cle)
    if not correspondance:
        raise ValueError(f"Impossible de lire la date dans la clé « {cle} ».")
    return correspondance.group(1)


@metrics.log_metrics
@logger.inject_lambda_context(log_event=True)
def handler(event: dict, context: Any) -> dict:
    """Point d'entrée Lambda : produit les rapports JSON et CSV pour la date de l'export."""
    bucket = event["bucket"]
    cle = event["cle"]
    date_rapport = date_depuis_cle(cle)
    logger.append_keys(bucket=bucket, cle=cle, dateRapport=date_rapport)

    rendez_vous = json.loads(s3.get_object(Bucket=bucket, Key=cle)["Body"].read())
    genere_le = datetime.now(timezone.utc).isoformat(timespec="seconds")
    rapport = construire_rapport(rendez_vous, date_rapport, genere_le)

    cle_json = f"{PREFIXE_RAPPORTS}{date_rapport}.json"
    cle_csv = f"{PREFIXE_RAPPORTS}{date_rapport}.csv"
    s3.put_object(
        Bucket=bucket,
        Key=cle_json,
        Body=json.dumps(rapport, ensure_ascii=False, indent=2).encode("utf-8"),
        ContentType="application/json; charset=utf-8",
    )
    # L'encodage utf-8-sig ajoute une marque d'ordre d'octets : Excel affiche alors
    # correctement les accents des noms de professionnels.
    s3.put_object(
        Bucket=bucket,
        Key=cle_csv,
        Body=rapport_en_csv(rapport).encode("utf-8-sig"),
        ContentType="text/csv; charset=utf-8",
    )

    metrics.add_metric(name="RendezVousTraites", unit=MetricUnit.Count, value=len(rendez_vous))
    logger.info(
        "Rapport généré",
        extra={"cleJson": cle_json, "cleCsv": cle_csv, "tauxAnnulation": rapport["tauxAnnulation"]},
    )
    return {"bucket": bucket, "cleJson": cle_json, "cleCsv": cle_csv, "nombre": len(rendez_vous)}
