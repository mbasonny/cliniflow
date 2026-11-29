"""Tests du module pur de calculs : aucun service AWS n'est simulé ici."""

import csv
import io

from generer_rapport import calculs


def test_totaux_par_statut(export_exemple):
    assert calculs.totaux_par_statut(export_exemple) == {
        "PLANIFIE": 2,
        "CONFIRME": 3,
        "ANNULE": 2,
        "COMPLETE": 1,
    }


def test_totaux_par_professionnel(export_exemple):
    assert calculs.totaux_par_professionnel(export_exemple) == {
        "Dr Gagnon": 3,
        "Dre Bouchard": 2,
        "Dre Martin": 3,
    }


def test_taux_annulation(export_exemple):
    assert calculs.taux_annulation(export_exemple) == 0.25
    assert calculs.taux_annulation([]) == 0.0


def test_repartition_triage(export_exemple):
    assert calculs.repartition_triage(export_exemple) == {
        "1": 0,
        "2": 1,
        "3": 2,
        "4": 1,
        "5": 2,
        "nonEvalue": 2,
    }


def test_construire_rapport_et_csv(export_exemple):
    rapport = calculs.construire_rapport(export_exemple, "2026-11-03", "2026-11-03T06:00:00+00:00")
    assert rapport["nombreRendezVous"] == 8
    assert rapport["date"] == "2026-11-03"

    lignes = list(csv.reader(io.StringIO(calculs.rapport_en_csv(rapport))))
    assert lignes[0] == ["categorie", "cle", "valeur"]
    assert ["statut", "ANNULE", "2"] in lignes
    assert ["professionnel", "Dre Martin", "3"] in lignes
    assert ["triage", "nonEvalue", "2"] in lignes
