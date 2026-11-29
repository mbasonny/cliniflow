package com.cliniflow.migration;

import com.cliniflow.migration.RapportMigration.ErreurLigne;
import com.cliniflow.patient.Langue;
import com.cliniflow.patient.Patient;
import com.cliniflow.patient.PatientRepository;
import com.cliniflow.patient.dto.PatientRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reprise des patients d'une ancienne base Access, exportée en CSV.
 * Démarche en trois temps, comme pour toute migration :
 *  1. Extraire : lire chaque ligne du fichier.
 *  2. Transformer et valider : normaliser (majuscules, formats de date) et appliquer
 *     les mêmes règles que l'API, pour qu'une donnée migrée ne soit pas moins fiable
 *     qu'une donnée saisie.
 *  3. Charger : enregistrer les lignes valides et rendre compte des rejets ligne par ligne.
 */
@Service
public class MigrationPatientsService {

    static final String ENTETE_ATTENDUE = "NOM;PRENOM;DATE_NAISSANCE;NO_RAMQ;COURRIEL;TELEPHONE;LANGUE";
    /** STRICT refuse le 31/02 au lieu de le corriger en silence en 28/02 (comportement par défaut). */
    private static final DateTimeFormatter FORMAT_ACCESS =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final PatientRepository repository;
    private final Validator validator;

    public MigrationPatientsService(PatientRepository repository, Validator validator) {
        this.repository = repository;
        this.validator = validator;
    }

    @Transactional
    public RapportMigration importer(InputStream fichier) throws IOException {
        List<ErreurLigne> erreurs = new ArrayList<>();
        List<Patient> aImporter = new ArrayList<>();
        Set<String> numerosVus = new HashSet<>();
        int lues = 0;

        try (BufferedReader lecteur = new BufferedReader(new InputStreamReader(fichier, StandardCharsets.UTF_8))) {
            String entete = lecteur.readLine();
            if (entete == null || !ENTETE_ATTENDUE.equalsIgnoreCase(entete.replace("﻿", "").trim())) {
                return new RapportMigration(0, 0, 0,
                        List.of(new ErreurLigne(1, "En-tête attendu : " + ENTETE_ATTENDUE)));
            }

            String ligne;
            int numeroLigne = 1;
            while ((ligne = lecteur.readLine()) != null) {
                numeroLigne++;
                if (ligne.isBlank()) {
                    continue;
                }
                lues++;
                try {
                    PatientRequest requete = transformer(ligne);
                    String erreur = valider(requete, numerosVus);
                    if (erreur != null) {
                        erreurs.add(new ErreurLigne(numeroLigne, erreur));
                        continue;
                    }
                    numerosVus.add(requete.numeroAssuranceMaladie());
                    aImporter.add(new Patient(requete.nom(), requete.prenom(), requete.dateNaissance(),
                            requete.numeroAssuranceMaladie(), requete.courriel(), requete.telephone(),
                            requete.languePreferee()));
                } catch (IllegalArgumentException | DateTimeParseException e) {
                    erreurs.add(new ErreurLigne(numeroLigne, e.getMessage()));
                }
            }
        }

        repository.saveAll(aImporter);
        return new RapportMigration(lues, aImporter.size(), erreurs.size(), erreurs);
    }

    /** Transforme une ligne brute en requête normalisée. Lève IllegalArgumentException si la structure est fausse. */
    PatientRequest transformer(String ligne) {
        // -1 conserve les colonnes vides en fin de ligne (courriel ou téléphone absents)
        String[] c = ligne.split(";", -1);
        if (c.length != 7) {
            throw new IllegalArgumentException("7 colonnes attendues, " + c.length + " trouvées");
        }
        return new PatientRequest(
                normaliserNom(c[0]),
                normaliserNom(c[1]),
                lireDate(c[2].trim()),
                c[3].trim().replace(" ", "").toUpperCase(Locale.ROOT),
                videVersNull(c[4]),
                videVersNull(c[5]),
                lireLangue(c[6]));
    }

    private String valider(PatientRequest requete, Set<String> numerosVus) {
        Set<ConstraintViolation<PatientRequest>> violations = validator.validate(requete);
        if (!violations.isEmpty()) {
            return violations.stream()
                    .map(v -> v.getPropertyPath() + " : " + v.getMessage())
                    .sorted()
                    .collect(Collectors.joining(", "));
        }
        if (numerosVus.contains(requete.numeroAssuranceMaladie())) {
            return "NO_RAMQ en double dans le fichier";
        }
        if (repository.existsByNumeroAssuranceMaladie(requete.numeroAssuranceMaladie())) {
            return "NO_RAMQ déjà présent dans la base";
        }
        return null;
    }

    /** Access exporte souvent les dates en JJ/MM/AAAA; on accepte aussi le format ISO. */
    static LocalDate lireDate(String valeur) {
        if (valeur.contains("/")) {
            return LocalDate.parse(valeur, FORMAT_ACCESS);
        }
        return LocalDate.parse(valeur);
    }

    private static Langue lireLangue(String valeur) {
        String v = valeur.trim().toUpperCase(Locale.ROOT);
        return v.startsWith("EN") || v.startsWith("AN") ? Langue.EN : Langue.FR;
    }

    /** « TREMBLAY » ou « tremblay » devient « Tremblay ». */
    static String normaliserNom(String valeur) {
        String v = valeur.trim();
        if (v.isEmpty()) {
            return v;
        }
        return v.substring(0, 1).toUpperCase(Locale.CANADA_FRENCH) + v.substring(1).toLowerCase(Locale.CANADA_FRENCH);
    }

    private static String videVersNull(String valeur) {
        String v = valeur.trim();
        return v.isEmpty() ? null : v;
    }
}
