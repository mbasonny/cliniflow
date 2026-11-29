package com.cliniflow.auth;

import java.util.List;

/** Compte fictif utilisable sans Keycloak. Les rôles reprennent exactement ceux du royaume Keycloak. */
public record CompteDemonstration(String nomUtilisateur, String nomComplet, List<String> roles, Long patientId) {
}
