package com.cliniflow.rendezvous.validation;

import com.cliniflow.commun.RegleMetierException;
import java.time.DayOfWeek;
import java.time.LocalTime;

/** La clinique reçoit du lundi au vendredi, entre l'heure d'ouverture et l'heure de fermeture. */
public class RegleHeuresOuverture extends RegleRendezVous {

    private final LocalTime ouverture;
    private final LocalTime fermeture;

    public RegleHeuresOuverture(LocalTime ouverture, LocalTime fermeture) {
        this.ouverture = ouverture;
        this.fermeture = fermeture;
    }

    @Override
    protected void verifier(DemandeRendezVous demande) {
        DayOfWeek jour = demande.debut().getDayOfWeek();
        if (jour == DayOfWeek.SATURDAY || jour == DayOfWeek.SUNDAY) {
            throw new RegleMetierException("hors-horaire", "La clinique est fermée la fin de semaine.");
        }
        boolean commenceTropTot = demande.debut().toLocalTime().isBefore(ouverture);
        boolean finitTropTard = demande.fin().toLocalTime().isAfter(fermeture)
                || !demande.fin().toLocalDate().equals(demande.debut().toLocalDate());
        if (commenceTropTot || finitTropTard) {
            throw new RegleMetierException("hors-horaire",
                    "Le rendez-vous doit se tenir entre " + ouverture + " et " + fermeture + ".");
        }
    }
}
