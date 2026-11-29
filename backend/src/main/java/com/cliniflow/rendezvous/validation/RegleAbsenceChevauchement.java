package com.cliniflow.rendezvous.validation;

import com.cliniflow.commun.RegleMetierException;
import com.cliniflow.rendezvous.RendezVousRepository;
import com.cliniflow.rendezvous.StatutRendezVous;

/** Un professionnel ne peut pas avoir deux rendez-vous actifs sur la même plage. */
public class RegleAbsenceChevauchement extends RegleRendezVous {

    private final RendezVousRepository repository;

    public RegleAbsenceChevauchement(RendezVousRepository repository) {
        this.repository = repository;
    }

    @Override
    protected void verifier(DemandeRendezVous demande) {
        boolean occupe = repository.existsByProfessionnelAndStatutNotAndDebutLessThanAndFinGreaterThan(
                demande.professionnel(), StatutRendezVous.ANNULE, demande.fin(), demande.debut());
        if (occupe) {
            throw new RegleMetierException("chevauchement",
                    demande.professionnel() + " a déjà un rendez-vous sur cette plage.");
        }
    }
}
