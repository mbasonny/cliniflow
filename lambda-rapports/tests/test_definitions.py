"""Vérifications statiques de la définition ASL et du gabarit SAM."""

import json
from pathlib import Path

import yaml

RACINE = Path(__file__).resolve().parent.parent


class ChargeurCloudFormation(yaml.SafeLoader):
    """Chargeur YAML qui accepte les balises courtes de CloudFormation (!Ref, !Sub, etc.)."""


def _constructeur_tolerant(chargeur, suffixe, noeud):
    if isinstance(noeud, yaml.ScalarNode):
        valeur = chargeur.construct_scalar(noeud)
    elif isinstance(noeud, yaml.SequenceNode):
        valeur = chargeur.construct_sequence(noeud, deep=True)
    else:
        valeur = chargeur.construct_mapping(noeud, deep=True)
    return {suffixe: valeur}


ChargeurCloudFormation.add_multi_constructor("!", _constructeur_tolerant)


def charger_asl():
    return json.loads((RACINE / "statemachine" / "rapport_quotidien.asl.json").read_text("utf-8"))


def test_asl_structure():
    asl = charger_asl()
    etats = asl["States"]
    assert asl["StartAt"] in etats
    for nom, etat in etats.items():
        for cle in ("Next", "Default"):
            if cle in etat:
                assert etat[cle] in etats, f"{nom} pointe vers un état inconnu"
        for choix in etat.get("Choices", []):
            assert choix["Next"] in etats
        for capture in etat.get("Catch", []):
            assert capture["Next"] in etats

    assert etats["ValiderExport"]["Catch"][0]["ErrorEquals"] == ["ExportInvalideError"]
    assert etats["ValiderExport"]["Catch"][0]["Next"] == "EchecValidation"
    assert "Lambda.TooManyRequestsException" in etats["ValiderExport"]["Retry"][0]["ErrorEquals"]
    assert etats["AucunRendezVous"]["Type"] == "Succeed"
    assert etats["EchecValidation"]["Type"] == "Fail"


def test_asl_substitutions_declarees_dans_le_gabarit():
    texte_asl = (RACINE / "statemachine" / "rapport_quotidien.asl.json").read_text("utf-8")
    gabarit = yaml.load((RACINE / "template.yaml").read_text("utf-8"), Loader=ChargeurCloudFormation)
    substitutions = gabarit["Resources"]["RapportQuotidienStateMachine"]["Properties"]["DefinitionSubstitutions"]
    for nom in ("ValiderExportArn", "GenererRapportArn", "BucketName"):
        assert "${" + nom + "}" in texte_asl
        assert nom in substitutions


def test_gabarit_proprietes_cles():
    gabarit = yaml.load((RACINE / "template.yaml").read_text("utf-8"), Loader=ChargeurCloudFormation)
    globales = gabarit["Globals"]["Function"]
    assert globales["Runtime"] == "python3.12"
    assert globales["Architectures"] == ["arm64"]
    ressources = gabarit["Resources"]
    assert ressources["ValiderExportFunction"]["Properties"]["Handler"] == "valider_export.app.handler"
    assert ressources["GenererRapportFunction"]["Properties"]["Handler"] == "generer_rapport.app.handler"
    assert ressources["ValiderExportLogGroup"]["Properties"]["RetentionInDays"] == 30
    evenement = ressources["RapportQuotidienStateMachine"]["Properties"]["Events"]["ChaqueMatin"]
    assert evenement["Properties"]["Schedule"] == "cron(0 6 * * ? *)"
