package com.cliniflow.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Profil de la personne connectée, lu dans le jeton : fonctionne en mode demo comme avec Keycloak. */
@RestController
@Tag(name = "Authentification (démo)")
public class ProfilController {

    public record Profil(String nomUtilisateur, String nomComplet, List<String> roles, Object patientId) {
    }

    @GetMapping("/api/moi")
    @Operation(summary = "Profil de la personne connectée")
    public Profil moi(@AuthenticationPrincipal Jwt jeton, JwtAuthenticationToken authentification) {
        List<String> roles = authentification.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(a -> a.startsWith("ROLE_"))
                .map(a -> a.substring(5))
                .toList();
        String nom = jeton.getClaimAsString("preferred_username");
        String nomComplet = jeton.getClaimAsString("name");
        return new Profil(nom, nomComplet == null ? nom : nomComplet, roles, jeton.getClaim("patient_id"));
    }
}
