"""Fixtures partagées par les tests.

Les variables d'environnement sont définies avant l'import des modules applicatifs,
car ceux-ci créent leur client boto3 au chargement (hors du handler).
"""

import json
import os
from pathlib import Path
from types import SimpleNamespace

import pytest

os.environ.setdefault("AWS_DEFAULT_REGION", "ca-central-1")
os.environ.setdefault("AWS_ACCESS_KEY_ID", "testing")
os.environ.setdefault("AWS_SECRET_ACCESS_KEY", "testing")
os.environ.setdefault("POWERTOOLS_SERVICE_NAME", "cliniflow-rapports-tests")
os.environ.setdefault("POWERTOOLS_METRICS_NAMESPACE", "CliniFlowTests")

RACINE = Path(__file__).resolve().parent.parent
BUCKET = "cliniflow-rapports-tests"


@pytest.fixture
def export_exemple() -> list[dict]:
    """Retourne l'export réaliste de 8 rendez-vous du 3 novembre 2026."""
    return json.loads((RACINE / "donnees" / "exports" / "2026-11-03.json").read_text("utf-8"))


@pytest.fixture
def contexte_lambda():
    """Fournit un faux contexte Lambda, requis par inject_lambda_context de Powertools."""
    return SimpleNamespace(
        function_name="test",
        memory_limit_in_mb=128,
        invoked_function_arn="arn:aws:lambda:ca-central-1:123456789012:function:test",
        aws_request_id="00000000-0000-0000-0000-000000000000",
    )
