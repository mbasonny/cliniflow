package com.cliniflow.config;

import java.util.Set;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Protection contre l'accès direct à la ressource d'autrui (IDOR, OWASP API1).
 * Le rôle PATIENT donne accès aux rendez-vous, mais seulement aux siens :
 * l'identifiant vient de la revendication « patient_id » du jeton, pas du paramètre d'URL.
 */
@Component
public class AccesPatient {

    /** Keycloak ajoute aussi des rôles techniques (offline_access, etc.) : on compare à une liste explicite. */
    private static final Set<String> ROLES_PERSONNEL =
            Set.of("ROLE_ADMIN", "ROLE_MEDECIN", "ROLE_INFIRMIER", "ROLE_ACCUEIL");

    public Long patientAutorise(Authentication auth, Long patientIdDemande) {
        boolean estPersonnel = auth.getAuthorities().stream()
                .anyMatch(a -> ROLES_PERSONNEL.contains(a.getAuthority()));
        if (estPersonnel) {
            return patientIdDemande;
        }
        Object claim = auth.getPrincipal() instanceof Jwt jwt ? jwt.getClaim("patient_id") : null;
        if (claim == null) {
            throw new AccessDeniedException("Le jeton du patient ne contient pas d'identifiant de dossier.");
        }
        Long sonDossier = Long.valueOf(String.valueOf(claim));
        if (patientIdDemande != null && !patientIdDemande.equals(sonDossier)) {
            throw new AccessDeniedException("Un patient ne peut consulter que son propre dossier.");
        }
        return sonDossier;
    }
}
