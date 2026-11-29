package com.cliniflow.rendezvous;

import java.util.Set;

/**
 * Cycle de vie d'un rendez-vous. Chaque statut connaît les statuts qu'il peut atteindre :
 * la règle de transition vit dans le domaine, pas dispersée dans les contrôleurs.
 */
public enum StatutRendezVous {
    PLANIFIE,
    CONFIRME,
    ANNULE,
    COMPLETE;

    public boolean peutPasserA(StatutRendezVous cible) {
        return switch (this) {
            case PLANIFIE -> Set.of(CONFIRME, ANNULE).contains(cible);
            case CONFIRME -> Set.of(ANNULE, COMPLETE).contains(cible);
            case ANNULE, COMPLETE -> false;
        };
    }
}
