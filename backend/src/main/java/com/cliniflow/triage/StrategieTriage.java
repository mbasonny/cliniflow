package com.cliniflow.triage;

import com.cliniflow.triage.dto.EvaluationTriageRequest;
import java.util.List;

/**
 * Patron Stratégie : une même question (« quel niveau de priorité ? »),
 * plusieurs algorithmes selon la population. Les seuils normaux d'un enfant
 * ne sont pas ceux d'un adulte : une fréquence cardiaque de 130 est alarmante
 * chez un adulte et courante chez un nourrisson.
 */
public interface StrategieTriage {

    /** Indique si la stratégie s'applique à ce patient. */
    boolean sApplique(EvaluationTriageRequest signes);

    Resultat evaluer(EvaluationTriageRequest signes);

    String nom();

    record Resultat(NiveauPriorite niveau, List<String> raisons) {
    }
}
