package com.cliniflow.rendezvous.validation;

import com.cliniflow.commun.RegleMetierException;
import java.time.Clock;
import java.time.LocalDateTime;

/**
 * On injecte une Clock au lieu d'appeler LocalDateTime.now() directement :
 * les tests peuvent ainsi figer l'heure et rester déterministes.
 */
public class RegleDebutDansLeFutur extends RegleRendezVous {

    private final Clock horloge;

    public RegleDebutDansLeFutur(Clock horloge) {
        this.horloge = horloge;
    }

    @Override
    protected void verifier(DemandeRendezVous demande) {
        if (!demande.debut().isAfter(LocalDateTime.now(horloge))) {
            throw new RegleMetierException("debut-passe", "Le rendez-vous doit commencer dans le futur.");
        }
    }
}
