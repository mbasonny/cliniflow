package com.cliniflow.clinique;

import java.time.LocalTime;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Paramètres de la clinique (cliniflow.clinique.*), liés et typés au démarrage. */
@ConfigurationProperties(prefix = "cliniflow.clinique")
public record ProprietesClinique(String nom, LocalTime heureOuverture, LocalTime heureFermeture,
                                 List<String> professionnels) {

    public ProprietesClinique {
        professionnels = professionnels == null ? List.of() : List.copyOf(professionnels);
    }
}
