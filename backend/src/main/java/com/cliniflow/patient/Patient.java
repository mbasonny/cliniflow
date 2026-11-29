package com.cliniflow.patient;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

/**
 * Entité JPA. Elle ne sort jamais de la couche service : les contrôleurs
 * exposent des records (PatientResponse) pour ne pas lier le contrat d'API
 * au schéma de la base.
 */
@Entity
@Table(name = "patient")
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false, length = 100)
    private String prenom;

    @Column(name = "date_naissance", nullable = false)
    private LocalDate dateNaissance;

    @Column(name = "numero_assurance_maladie", nullable = false, unique = true, length = 12)
    private String numeroAssuranceMaladie;

    private String courriel;

    private String telephone;

    @Enumerated(EnumType.STRING)
    @Column(name = "langue_preferee", nullable = false, length = 2)
    private Langue languePreferee = Langue.FR;

    /** Constructeur exigé par JPA. */
    protected Patient() {
    }

    public Patient(String nom, String prenom, LocalDate dateNaissance, String numeroAssuranceMaladie,
                   String courriel, String telephone, Langue languePreferee) {
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = dateNaissance;
        this.numeroAssuranceMaladie = numeroAssuranceMaladie;
        this.courriel = courriel;
        this.telephone = telephone;
        this.languePreferee = languePreferee == null ? Langue.FR : languePreferee;
    }

    public String nomComplet() {
        return prenom + " " + nom;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public LocalDate getDateNaissance() {
        return dateNaissance;
    }

    public String getNumeroAssuranceMaladie() {
        return numeroAssuranceMaladie;
    }

    public String getCourriel() {
        return courriel;
    }

    public String getTelephone() {
        return telephone;
    }

    public Langue getLanguePreferee() {
        return languePreferee;
    }
}
