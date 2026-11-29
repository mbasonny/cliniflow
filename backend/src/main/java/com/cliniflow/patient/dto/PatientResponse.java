package com.cliniflow.patient.dto;

import com.cliniflow.patient.Langue;
import com.cliniflow.patient.Patient;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * Vue d'un patient exposée par l'API. Le numéro d'assurance maladie est masqué :
 * l'écran d'accueil n'a pas besoin du numéro complet pour identifier la personne.
 * Serializable, car cette réponse est mise en cache dans Redis.
 */
public record PatientResponse(
        Long id,
        String nom,
        String prenom,
        LocalDate dateNaissance,
        String numeroAssuranceMaladieMasque,
        String courriel,
        String telephone,
        Langue languePreferee) implements Serializable {

    public static PatientResponse depuis(Patient p) {
        return new PatientResponse(p.getId(), p.getNom(), p.getPrenom(), p.getDateNaissance(),
                masquer(p.getNumeroAssuranceMaladie()), p.getCourriel(), p.getTelephone(), p.getLanguePreferee());
    }

    /** TREJ85541218 devient « TREJ ****1218 ». */
    static String masquer(String numero) {
        if (numero == null || numero.length() != 12) {
            return "****";
        }
        return numero.substring(0, 4) + " ****" + numero.substring(8);
    }
}
