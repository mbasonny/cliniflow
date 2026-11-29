package com.cliniflow.auth;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Annuaire des comptes de démonstration (mode « demo »). Les mêmes comptes existent dans le royaume Keycloak
 * fourni (infra/keycloak), ce qui permet de passer d'un mode à l'autre sans changer les données.
 * Les personnes sont fictives.
 */
@Component
@ConditionalOnProperty(prefix = "cliniflow.securite", name = "mode", havingValue = "demo", matchIfMissing = true)
public class ComptesDemonstration {

    private static final List<CompteDemonstration> COMPTES = List.of(
            new CompteDemonstration("admin.demo", "Alexandre Admin", List.of("ADMIN"), null),
            new CompteDemonstration("medecin.demo", "Dre Claire Martin", List.of("MEDECIN"), null),
            new CompteDemonstration("infirmier.demo", "Inf. Samuel Bouchard", List.of("INFIRMIER"), null),
            new CompteDemonstration("accueil.demo", "Nadia Accueil", List.of("ACCUEIL"), null),
            new CompteDemonstration("patient.demo", "Julie Tremblay", List.of("PATIENT"), 1L));

    private final Map<String, CompteDemonstration> parNom =
            COMPTES.stream().collect(Collectors.toMap(CompteDemonstration::nomUtilisateur, Function.identity()));
    private final byte[] motDePasse;

    public ComptesDemonstration(@Value("${cliniflow.demo.mot-de-passe:Demo123!}") String motDePasse) {
        this.motDePasse = motDePasse.getBytes(StandardCharsets.UTF_8);
    }

    /** Comparaison en temps constant : la durée de la vérification ne révèle rien du mot de passe. */
    public Optional<CompteDemonstration> authentifier(String nomUtilisateur, String motDePasseSaisi) {
        CompteDemonstration compte = parNom.get(nomUtilisateur == null ? "" : nomUtilisateur.trim().toLowerCase());
        boolean valide = MessageDigest.isEqual(motDePasse, motDePasseSaisi.getBytes(StandardCharsets.UTF_8));
        return compte != null && valide ? Optional.of(compte) : Optional.empty();
    }

    public List<CompteDemonstration> tous() {
        return COMPTES;
    }
}
