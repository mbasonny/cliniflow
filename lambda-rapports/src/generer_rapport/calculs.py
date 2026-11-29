"""Calculs du rapport quotidien des rendez-vous.

Ce module est volontairement pur : il ne dépend ni de boto3 ni de Lambda. Il reçoit
une liste de RendezVousResponse et retourne des structures Python, ce qui permet de
le tester rapidement sans simuler AWS.
"""

from __future__ import annotations

import csv
import io
from collections import Counter
from typing import Any, Iterable

STATUTS = ("PLANIFIE", "CONFIRME", "ANNULE", "COMPLETE")
NIVEAUX_TRIAGE = ("1", "2", "3", "4", "5")
CLE_SANS_TRIAGE = "nonEvalue"


def totaux_par_statut(rendez_vous: Iterable[dict]) -> dict[str, int]:
    """Compte les rendez-vous par statut; chaque statut connu apparaît, même à zéro."""
    compteur = Counter(rv.get("statut") for rv in rendez_vous)
    resultat = {statut: compteur.get(statut, 0) for statut in STATUTS}
    # Un statut inattendu est conservé plutôt que perdu silencieusement.
    for statut, total in compteur.items():
        if statut not in resultat:
            resultat[str(statut)] = total
    return resultat


def totaux_par_professionnel(rendez_vous: Iterable[dict]) -> dict[str, int]:
    """Compte les rendez-vous par professionnel, triés par nom pour un rapport stable."""
    compteur = Counter(rv.get("professionnel", "Inconnu") for rv in rendez_vous)
    return dict(sorted(compteur.items()))


def taux_annulation(rendez_vous: list[dict]) -> float:
    """Retourne la proportion de rendez-vous annulés, entre 0 et 1, arrondie à 4 décimales."""
    if not rendez_vous:
        return 0.0
    annules = sum(1 for rv in rendez_vous if rv.get("statut") == "ANNULE")
    return round(annules / len(rendez_vous), 4)


def repartition_triage(rendez_vous: Iterable[dict]) -> dict[str, int]:
    """Compte les rendez-vous par niveau de triage (1 à 5) et ceux sans évaluation."""
    resultat = {niveau: 0 for niveau in NIVEAUX_TRIAGE}
    resultat[CLE_SANS_TRIAGE] = 0
    for rv in rendez_vous:
        niveau = rv.get("niveauTriage")
        cle = str(niveau) if niveau is not None else CLE_SANS_TRIAGE
        resultat[cle if cle in resultat else CLE_SANS_TRIAGE] += 1
    return resultat


def construire_rapport(rendez_vous: list[dict], date_rapport: str, genere_le: str) -> dict[str, Any]:
    """Assemble le rapport complet sous forme de dictionnaire sérialisable en JSON."""
    return {
        "date": date_rapport,
        "genereLe": genere_le,
        "nombreRendezVous": len(rendez_vous),
        "parStatut": totaux_par_statut(rendez_vous),
        "parProfessionnel": totaux_par_professionnel(rendez_vous),
        "tauxAnnulation": taux_annulation(rendez_vous),
        "repartitionTriage": repartition_triage(rendez_vous),
    }


def rapport_en_csv(rapport: dict[str, Any]) -> str:
    """Convertit le rapport en CSV à trois colonnes : categorie, cle, valeur.

    Ce format long reste lisible dans un tableur et se recharge facilement.
    """
    tampon = io.StringIO()
    ecrivain = csv.writer(tampon, lineterminator="\n")
    ecrivain.writerow(["categorie", "cle", "valeur"])
    ecrivain.writerow(["resume", "date", rapport["date"]])
    ecrivain.writerow(["resume", "nombreRendezVous", rapport["nombreRendezVous"]])
    ecrivain.writerow(["resume", "tauxAnnulation", rapport["tauxAnnulation"]])
    for statut, total in rapport["parStatut"].items():
        ecrivain.writerow(["statut", statut, total])
    for professionnel, total in rapport["parProfessionnel"].items():
        ecrivain.writerow(["professionnel", professionnel, total])
    for niveau, total in rapport["repartitionTriage"].items():
        ecrivain.writerow(["triage", niveau, total])
    return tampon.getvalue()
