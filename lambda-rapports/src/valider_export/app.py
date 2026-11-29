"""Fonction Lambda ValiderExport.

Cette fonction est la première étape de la machine à états du rapport quotidien.
Elle vérifie que l'export des rendez-vous existe dans S3, que son contenu est une
liste JSON et que chaque élément respecte le format RendezVousResponse du contrat
d'API. Elle renvoie {bucket, cle, nombre} à Step Functions.

En cas de problème de données, elle lève ExportInvalideError. Step Functions reçoit
alors une erreur dont le nom est exactement le nom de la classe Python, ce qui
permet à l'état Catch de la machine à états de la reconnaître.
"""

from __future__ import annotations

import json
import os
import re
from datetime import date
from typing import Any

import boto3
from aws_lambda_powertools import Logger
from botocore.exceptions import ClientError

# Le journaliseur Powertools écrit une ligne JSON par message sur la sortie standard.
# Lambda envoie la sortie standard vers CloudWatch Logs, où chaque champ devient
# interrogeable avec CloudWatch Logs Insights. Le nom du service provient de la
# variable d'environnement POWERTOOLS_SERVICE_NAME.
logger = Logger()

# Bucket utilisé lorsque l'événement ne précise pas de bucket.
BUCKET_PAR_DEFAUT = os.environ.get("BUCKET_NAME", "")

# Le client boto3 est créé une seule fois, au chargement du module, donc pendant
# la phase d'initialisation (démarrage à froid). Lambda réutilise ensuite le même
# environnement d'exécution pour les invocations suivantes : le client, ses
# connexions HTTP et ses identifiants restent en mémoire, ce qui évite de les
# recréer à chaque appel et réduit la latence.
s3 = boto3.client("s3")

CHAMPS_REQUIS = (
    "id",
    "patientId",
    "patientNomComplet",
    "debut",
    "fin",
    "motif",
    "professionnel",
    "statut",
)
STATUTS_VALIDES = {"PLANIFIE", "CONFIRME", "ANNULE", "COMPLETE"}
MOTIF_CLE = re.compile(r"^exports/(\d{4}-\d{2}-\d{2})\.json$")


class ExportInvalideError(Exception):
    """Signale un export absent, illisible ou non conforme au contrat d'API."""


def extraire_date(cle: str) -> str:
    """Retourne la date AAAA-MM-JJ contenue dans la clé, ou lève ExportInvalideError."""
    correspondance = MOTIF_CLE.match(cle or "")
    if not correspondance:
        raise ExportInvalideError(f"La clé « {cle} » ne suit pas le format exports/AAAA-MM-JJ.json.")
    texte = correspondance.group(1)
    try:
        date.fromisoformat(texte)
    except ValueError as erreur:
        raise ExportInvalideError(f"La date « {texte} » de la clé n'existe pas.") from erreur
    return texte


def valider_contenu(donnees: Any) -> int:
    """Vérifie la structure de l'export et retourne le nombre de rendez-vous.

    Cette fonction est pure : elle ne fait aucun appel AWS et se teste directement.
    """
    if not isinstance(donnees, list):
        raise ExportInvalideError("Le contenu de l'export doit être une liste JSON.")

    for position, element in enumerate(donnees):
        if not isinstance(element, dict):
            raise ExportInvalideError(f"L'élément {position} n'est pas un objet JSON.")
        manquants = [champ for champ in CHAMPS_REQUIS if champ not in element]
        if manquants:
            raise ExportInvalideError(
                f"L'élément {position} ne contient pas les champs requis : {', '.join(manquants)}."
            )
        if element["statut"] not in STATUTS_VALIDES:
            raise ExportInvalideError(
                f"L'élément {position} a un statut inconnu : {element['statut']}."
            )
        if "niveauTriage" in element and element["niveauTriage"] is not None:
            niveau = element["niveauTriage"]
            # bool est une sous-classe de int en Python; on l'exclut explicitement.
            if isinstance(niveau, bool) or not isinstance(niveau, int) or not 1 <= niveau <= 5:
                raise ExportInvalideError(
                    f"L'élément {position} a un niveau de triage invalide : {niveau}."
                )
    return len(donnees)


def lire_export(bucket: str, cle: str) -> Any:
    """Télécharge et décode l'export JSON, ou lève ExportInvalideError s'il est absent."""
    try:
        reponse = s3.get_object(Bucket=bucket, Key=cle)
    except ClientError as erreur:
        code = erreur.response.get("Error", {}).get("Code", "")
        if code in ("NoSuchKey", "404", "NoSuchBucket"):
            raise ExportInvalideError(f"L'objet s3://{bucket}/{cle} est introuvable.") from erreur
        # Les autres erreurs (droits, limitation) ne sont pas des problèmes de données :
        # on les laisse remonter pour que Step Functions puisse appliquer ses règles.
        raise
    try:
        return json.loads(reponse["Body"].read())
    except (json.JSONDecodeError, UnicodeDecodeError) as erreur:
        raise ExportInvalideError(f"L'objet s3://{bucket}/{cle} n'est pas un JSON valide.") from erreur


@logger.inject_lambda_context(log_event=True)
def handler(event: dict, context: Any) -> dict:
    """Point d'entrée Lambda : valide l'export et retourne {bucket, cle, nombre}."""
    bucket = event.get("bucket") or BUCKET_PAR_DEFAUT
    cle = event.get("cle", "")
    if not bucket:
        raise ExportInvalideError("Aucun bucket fourni dans l'événement ni dans BUCKET_NAME.")

    date_export = extraire_date(cle)
    logger.append_keys(bucket=bucket, cle=cle, dateExport=date_export)

    try:
        nombre = valider_contenu(lire_export(bucket, cle))
    except ExportInvalideError as erreur:
        logger.warning("Export invalide", extra={"raison": str(erreur)})
        raise

    logger.info("Export valide", extra={"nombre": nombre})
    return {"bucket": bucket, "cle": cle, "nombre": nombre}
