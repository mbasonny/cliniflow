package com.cliniflow.triage;

import com.cliniflow.triage.dto.EvaluationTriageRequest;
import org.springframework.stereotype.Component;

/** Seuils adaptés aux enfants : fièvre plus préoccupante chez le nourrisson, fréquence cardiaque plus haute. */
@Component
public class StrategiePediatrique implements StrategieTriage {

    @Override
    public boolean sApplique(EvaluationTriageRequest signes) {
        return signes.age() < 18;
    }

    @Override
    public Resultat evaluer(EvaluationTriageRequest s) {
        boolean nourrisson = s.age() < 1;
        int frequenceMax = s.age() < 5 ? 160 : 140;

        EvaluateurSignes e = new EvaluateurSignes();
        e.si(s.etatConscience() == EtatConscience.INCONSCIENT, NiveauPriorite.REANIMATION, "Enfant inconscient");
        e.si(s.saturationOxygene() < 90, NiveauPriorite.REANIMATION, "Saturation en oxygène inférieure à 90 %");
        e.si(s.saturationOxygene() >= 90 && s.saturationOxygene() < 94, NiveauPriorite.TRES_URGENT,
                "Saturation en oxygène inférieure à 94 %");
        e.si(s.etatConscience() == EtatConscience.CONFUS, NiveauPriorite.TRES_URGENT, "Enfant léthargique ou confus");
        e.si(s.frequenceCardiaque() > frequenceMax, NiveauPriorite.TRES_URGENT, "Tachycardie pour l'âge");
        e.si(nourrisson && s.temperature() >= 38.0, NiveauPriorite.TRES_URGENT, "Fièvre chez un nourrisson de moins d'un an");
        e.si(!nourrisson && s.temperature() >= 39.5, NiveauPriorite.URGENT, "Fièvre élevée");
        e.si(s.douleur() >= 7, NiveauPriorite.URGENT, "Douleur intense");
        e.si(!nourrisson && s.temperature() >= 38.0 && s.temperature() < 39.5, NiveauPriorite.MOINS_URGENT, "Fièvre");
        e.si(s.douleur() >= 4 && s.douleur() < 7, NiveauPriorite.MOINS_URGENT, "Douleur modérée");
        return e.resultat();
    }

    @Override
    public String nom() {
        return "PEDIATRIQUE";
    }
}
