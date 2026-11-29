"""Tests des handlers Lambda avec S3 simulé par moto (décorateur mock_aws).

Les modules créent leur client boto3 au chargement. Sous mock_aws, moto intercepte
les appels de tous les clients, y compris ceux créés avant l'activation du décorateur.
"""

import json

import boto3
import pytest
from moto import mock_aws

from conftest import BUCKET
from generer_rapport import app as generer
from valider_export import app as valider


def preparer_bucket(contenu=None, cle="exports/2026-11-03.json"):
    """Crée le bucket simulé et y dépose éventuellement un export."""
    client = boto3.client("s3")
    client.create_bucket(
        Bucket=BUCKET, CreateBucketConfiguration={"LocationConstraint": "ca-central-1"}
    )
    if contenu is not None:
        corps = contenu if isinstance(contenu, (bytes, str)) else json.dumps(contenu)
        client.put_object(Bucket=BUCKET, Key=cle, Body=corps)
    return client


@mock_aws
def test_validation_reussie(export_exemple, contexte_lambda):
    preparer_bucket(export_exemple)
    resultat = valider.handler({"bucket": BUCKET, "cle": "exports/2026-11-03.json"}, contexte_lambda)
    assert resultat == {"bucket": BUCKET, "cle": "exports/2026-11-03.json", "nombre": 8}


@mock_aws
def test_validation_export_vide(contexte_lambda):
    preparer_bucket([])
    resultat = valider.handler({"bucket": BUCKET, "cle": "exports/2026-11-03.json"}, contexte_lambda)
    assert resultat["nombre"] == 0


@mock_aws
@pytest.mark.parametrize(
    "contenu, message",
    [
        (None, "introuvable"),
        (b"{pas du json", "JSON valide"),
        ({"id": 1}, "liste"),
        ([{"id": 1, "statut": "CONFIRME"}], "champs requis"),
    ],
)
def test_validation_echouee(contenu, message, export_exemple, contexte_lambda):
    preparer_bucket(contenu)
    with pytest.raises(valider.ExportInvalideError, match=message):
        valider.handler({"bucket": BUCKET, "cle": "exports/2026-11-03.json"}, contexte_lambda)


@mock_aws
def test_validation_niveau_triage_invalide(export_exemple, contexte_lambda):
    export_exemple[0]["niveauTriage"] = 7
    preparer_bucket(export_exemple)
    with pytest.raises(valider.ExportInvalideError, match="niveau de triage"):
        valider.handler({"bucket": BUCKET, "cle": "exports/2026-11-03.json"}, contexte_lambda)


def test_validation_cle_mal_formee(contexte_lambda):
    with pytest.raises(valider.ExportInvalideError, match="format"):
        valider.handler({"bucket": BUCKET, "cle": "autre/fichier.json"}, contexte_lambda)


def test_nom_exception_pour_step_functions():
    # Step Functions compare le nom de la classe Python à ErrorEquals de l'état Catch.
    assert valider.ExportInvalideError.__name__ == "ExportInvalideError"


@mock_aws
def test_generation_ecrit_json_et_csv(export_exemple, contexte_lambda, capsys):
    client = preparer_bucket(export_exemple)
    resultat = generer.handler(
        {"bucket": BUCKET, "cle": "exports/2026-11-03.json", "nombre": 8}, contexte_lambda
    )

    assert resultat["cleJson"] == "rapports/2026-11-03.json"
    assert resultat["cleCsv"] == "rapports/2026-11-03.csv"

    cles = {o["Key"] for o in client.list_objects_v2(Bucket=BUCKET, Prefix="rapports/")["Contents"]}
    assert cles == {"rapports/2026-11-03.json", "rapports/2026-11-03.csv"}

    rapport = json.loads(client.get_object(Bucket=BUCKET, Key="rapports/2026-11-03.json")["Body"].read())
    assert rapport["parStatut"]["CONFIRME"] == 3
    assert rapport["tauxAnnulation"] == 0.25

    csv_texte = client.get_object(Bucket=BUCKET, Key="rapports/2026-11-03.csv")["Body"].read().decode("utf-8-sig")
    assert csv_texte.startswith("categorie,cle,valeur")

    # La métrique EMF est écrite sur la sortie standard sous forme d'une ligne JSON avec la clé _aws.
    lignes_emf = [json.loads(l) for l in capsys.readouterr().out.splitlines() if '"_aws"' in l]
    assert any(l.get("RendezVousTraites") == [8.0] or l.get("RendezVousTraites") == 8.0 for l in lignes_emf)
