package com.cliniflow.rendezvous;

import com.cliniflow.contrats.RendezVousConfirme;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/** Traduit le modèle interne vers le contrat publié : l'entité JPA ne sort jamais de l'API. */
public final class EvenementsRendezVous {

    private EvenementsRendezVous() {
    }

    public static RendezVousConfirme confirme(RendezVous r, Clock horloge) {
        var p = r.getPatient();
        return new RendezVousConfirme(UUID.randomUUID(), r.getId(), p.getId(), p.getPrenom(),
                p.getCourriel(), p.getTelephone(), p.getLanguePreferee().name(),
                r.getDebut(), r.getProfessionnel(), Instant.now(horloge));
    }
}
