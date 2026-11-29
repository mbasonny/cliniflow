package com.cliniflow.avis;

import com.cliniflow.contrats.Canal;
import com.cliniflow.contrats.NotificationEnvoyee;
import com.cliniflow.contrats.StatutEnvoi;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Trace d'un avis transmis à un patient. Le destinataire est conservé masqué seulement. */
@Entity
@Table(name = "avis_patient")
public class AvisPatient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "evenement_id", nullable = false)
    private UUID evenementId;

    @Column(name = "rendez_vous_id")
    private Long rendezVousId;

    @Column(name = "patient_id")
    private Long patientId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Canal canal;

    @Column(name = "destinataire_masque")
    private String destinataireMasque;

    @Column(nullable = false)
    private String sujet;

    @Column(nullable = false, length = 1000)
    private String corps;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private StatutEnvoi statut;

    @Column(nullable = false, length = 50)
    private String fournisseur;

    @Column(name = "identifiant_fournisseur", length = 100)
    private String identifiantFournisseur;

    @Column(length = 500)
    private String erreur;

    @Column(name = "traite_le", nullable = false)
    private Instant traiteLe;

    protected AvisPatient() {
    }

    static AvisPatient depuis(NotificationEnvoyee n) {
        AvisPatient a = new AvisPatient();
        a.evenementId = n.evenementId();
        a.rendezVousId = n.rendezVousId();
        a.patientId = n.patientId();
        a.canal = n.canal();
        a.destinataireMasque = n.destinataireMasque();
        a.sujet = n.sujet();
        a.corps = n.corps();
        a.statut = n.statut();
        a.fournisseur = n.fournisseur();
        a.identifiantFournisseur = n.identifiantFournisseur();
        a.erreur = n.erreur();
        a.traiteLe = n.traiteeLe();
        return a;
    }

    public Long getId() { return id; }
    public UUID getEvenementId() { return evenementId; }
    public Long getRendezVousId() { return rendezVousId; }
    public Long getPatientId() { return patientId; }
    public Canal getCanal() { return canal; }
    public String getDestinataireMasque() { return destinataireMasque; }
    public String getSujet() { return sujet; }
    public String getCorps() { return corps; }
    public StatutEnvoi getStatut() { return statut; }
    public String getFournisseur() { return fournisseur; }
    public String getIdentifiantFournisseur() { return identifiantFournisseur; }
    public String getErreur() { return erreur; }
    public Instant getTraiteLe() { return traiteLe; }
}
