package com.cliniflow.triage;

import java.util.ArrayList;
import java.util.List;

/**
 * Petit accumulateur partagé par les stratégies : chaque critère propose un niveau,
 * on garde le plus urgent et on note la raison. Le résultat est donc explicable,
 * ce qui compte en santé : l'infirmière doit voir pourquoi le système propose ce niveau.
 */
final class EvaluateurSignes {

    private NiveauPriorite niveau = NiveauPriorite.NON_URGENT;
    private final List<String> raisons = new ArrayList<>();

    void si(boolean condition, NiveauPriorite propose, String raison) {
        if (condition) {
            niveau = niveau.plusUrgentQue(propose);
            raisons.add(raison);
        }
    }

    StrategieTriage.Resultat resultat() {
        if (raisons.isEmpty()) {
            raisons.add("Aucun signe d'alerte");
        }
        return new StrategieTriage.Resultat(niveau, List.copyOf(raisons));
    }
}
