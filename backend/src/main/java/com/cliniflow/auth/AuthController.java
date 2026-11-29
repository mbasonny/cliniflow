package com.cliniflow.auth;

import com.cliniflow.auth.EmetteurJetonDemo.JetonEmis;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Connexion des comptes de démonstration. Absent en mode « keycloak » : c'est alors Keycloak qui émet les jetons. */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentification (démo)", description = "Jetons JWT pour les comptes de démonstration")
@ConditionalOnProperty(prefix = "cliniflow.securite", name = "mode", havingValue = "demo", matchIfMissing = true)
public class AuthController {

    private final ComptesDemonstration comptes;
    private final EmetteurJetonDemo emetteur;

    public AuthController(ComptesDemonstration comptes, EmetteurJetonDemo emetteur) {
        this.comptes = comptes;
        this.emetteur = emetteur;
    }

    public record ConnexionRequest(@NotBlank @Size(max = 100) String nomUtilisateur,
                                   @NotBlank @Size(max = 200) String motDePasse) {
    }

    public record JetonResponse(String accessToken, String tokenType, long expiresIn, CompteDemonstration utilisateur) {
    }

    @PostMapping("/jeton")
    @SecurityRequirements
    @Operation(summary = "Obtenir un jeton pour un compte de démonstration (mot de passe Demo123!)")
    public JetonResponse jeton(@Valid @RequestBody ConnexionRequest requete) {
        // Message identique que le compte existe ou non : on ne révèle pas les noms d'utilisateur valides.
        CompteDemonstration compte = comptes.authentifier(requete.nomUtilisateur(), requete.motDePasse())
                .orElseThrow(() -> new BadCredentialsException("Nom d'utilisateur ou mot de passe invalide."));
        JetonEmis jeton = emetteur.emettre(compte);
        return new JetonResponse(jeton.valeur(), "Bearer", jeton.expireDansSecondes(), compte);
    }

    @GetMapping("/comptes")
    @SecurityRequirements
    @Operation(summary = "Lister les comptes de démonstration disponibles")
    public List<CompteDemonstration> comptes() {
        return comptes.tous();
    }

    @GetMapping("/jwks")
    @SecurityRequirements
    @Operation(summary = "Clé publique de signature des jetons (JWKS)")
    public Map<String, Object> jwks() {
        return emetteur.jwks();
    }
}
