package com.cliniflow.triage;

import com.cliniflow.triage.dto.EvaluationTriageRequest;
import org.springframework.stereotype.Component;

@Component
public class StrategieAdulte implements StrategieTriage {

    @Override
    public boolean sApplique(EvaluationTriageRequest signes) {
        return signes.age() >= 18;
    }

    @Override
    public Resultat evaluer(EvaluationTriageRequest s) {
        EvaluateurSignes e = new EvaluateurSignes();
        e.si(s.etatConscience() == EtatConscience.INCONSCIENT, NiveauPriorite.REANIMATION, "Patient inconscient");
        e.si(s.saturationOxygene() < 85, NiveauPriorite.REANIMATION, "Saturation en oxygène inférieure à 85 %");
        e.si(s.saturationOxygene() >= 85 && s.saturationOxygene() < 92, NiveauPriorite.TRES_URGENT,
                "Saturation en oxygène inférieure à 92 %");
        e.si(s.etatConscience() == EtatConscience.CONFUS, NiveauPriorite.TRES_URGENT, "État de confusion");
        e.si(s.frequenceCardiaque() > 120 || s.frequenceCardiaque() < 45, NiveauPriorite.TRES_URGENT,
                "Fréquence cardiaque anormale");
        e.si(s.temperature() >= 40.0, NiveauPriorite.URGENT, "Fièvre élevée (40 °C ou plus)");
        e.si(s.douleur() >= 8, NiveauPriorite.URGENT, "Douleur intense (8 sur 10 ou plus)");
        e.si(s.douleur() >= 4 && s.douleur() < 8, NiveauPriorite.MOINS_URGENT, "Douleur modérée");
        e.si(s.temperature() >= 38.0 && s.temperature() < 40.0, NiveauPriorite.MOINS_URGENT, "Fièvre");
        return e.resultat();
    }

    @Override
    public String nom() {
        return "ADULTE";
    }
}
