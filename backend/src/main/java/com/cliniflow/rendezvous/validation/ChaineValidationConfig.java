package com.cliniflow.rendezvous.validation;

import com.cliniflow.rendezvous.RendezVousRepository;
import java.time.Clock;
import java.time.LocalTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Assemble la chaîne dans un seul endroit. L'ordre compte : les règles bon marché
 * (calcul en mémoire) passent avant la règle qui interroge la base de données.
 */
@Configuration
public class ChaineValidationConfig {

    @Bean
    public RegleRendezVous chaineValidationRendezVous(
            Clock horloge,
            RendezVousRepository repository,
            @Value("${cliniflow.clinique.heure-ouverture}") LocalTime ouverture,
            @Value("${cliniflow.clinique.heure-fermeture}") LocalTime fermeture) {

        RegleRendezVous premiere = new RegleDebutDansLeFutur(horloge);
        premiere.lier(new RegleHeuresOuverture(ouverture, fermeture))
                .lier(new RegleAbsenceChevauchement(repository));
        return premiere;
    }
}
