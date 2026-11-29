package com.cliniflow.triage;

import com.cliniflow.triage.dto.EvaluationTriageRequest;
import com.cliniflow.triage.dto.EvaluationTriageResponse;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Spring injecte toutes les implémentations de StrategieTriage.
 * Le service choisit celle qui s'applique : il ne connaît aucune règle clinique lui-même
 * (principe d'inversion des dépendances : il dépend de l'interface, pas des classes concrètes).
 */
@Service
public class TriageService {

    private final List<StrategieTriage> strategies;

    public TriageService(List<StrategieTriage> strategies) {
        this.strategies = strategies;
    }

    public EvaluationTriageResponse evaluer(EvaluationTriageRequest signes) {
        StrategieTriage strategie = strategies.stream()
                .filter(s -> s.sApplique(signes))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Aucune stratégie de triage pour l'âge " + signes.age()));

        StrategieTriage.Resultat r = strategie.evaluer(signes);
        NiveauPriorite n = r.niveau();
        return new EvaluationTriageResponse(n.niveau(), n.libelle(), n.delaiMaximalMinutes(), n.orientation(),
                strategie.nom(), r.raisons());
    }
}
