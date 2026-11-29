package com.cliniflow.rendezvous.validation;

/**
 * Patron Chaîne de responsabilité.
 * Chaque règle vérifie une seule chose (principe de responsabilité unique),
 * puis passe la main à la suivante. Ajouter une règle ne modifie aucune règle
 * existante (principe ouvert/fermé) : on crée une classe et on l'insère dans la chaîne.
 */
public abstract class RegleRendezVous {

    private RegleRendezVous suivante;

    /** Relie cette règle à la suivante et renvoie la suivante pour enchaîner les appels. */
    public RegleRendezVous lier(RegleRendezVous suivante) {
        this.suivante = suivante;
        return suivante;
    }

    public final void valider(DemandeRendezVous demande) {
        verifier(demande);
        if (suivante != null) {
            suivante.valider(demande);
        }
    }

    /** Lève une RegleMetierException si la demande ne respecte pas la règle. */
    protected abstract void verifier(DemandeRendezVous demande);
}
