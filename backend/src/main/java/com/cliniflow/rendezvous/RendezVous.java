package com.cliniflow.rendezvous;

import com.cliniflow.commun.RegleMetierException;
import com.cliniflow.patient.Patient;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "rendez_vous")
public class RendezVous {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** LAZY : on ne charge le patient que si on en a besoin (voir @EntityGraph dans le repository). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id")
    private Patient patient;

    @Column(nullable = false)
    private LocalDateTime debut;

    @Column(nullable = false)
    private LocalDateTime fin;

    @Column(nullable = false)
    private String motif;

    @Column(nullable = false, length = 100)
    private String professionnel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutRendezVous statut = StatutRendezVous.PLANIFIE;

    /**
     * Verrouillage optimiste : si deux personnes confirment et annulent le même
     * rendez-vous en même temps, la seconde écriture échoue au lieu d'écraser la première.
     */
    @Version
    private Long version;

    /** Niveau de triage (1 à 5) de la consultation téléphonique d'origine, s'il y en a une. */
    @Column(name = "niveau_triage")
    private Short niveauTriage;

    @Column(name = "appel_id")
    private Long appelId;

    @Column(name = "cree_le", nullable = false, updatable = false)
    private Instant creeLe = Instant.now();

    protected RendezVous() {
    }

    public RendezVous(Patient patient, LocalDateTime debut, LocalDateTime fin, String motif, String professionnel) {
        this.patient = patient;
        this.debut = debut;
        this.fin = fin;
        this.motif = motif;
        this.professionnel = professionnel;
    }

    /** Rattache le rendez-vous à la consultation téléphonique qui l'a recommandé. */
    public void rattacherAuTriage(Long appelId, Integer niveau) {
        this.appelId = appelId;
        this.niveauTriage = niveau == null ? null : niveau.shortValue();
    }

    public void confirmer() {
        changerStatut(StatutRendezVous.CONFIRME);
    }

    public void annuler() {
        changerStatut(StatutRendezVous.ANNULE);
    }

    public void completer() {
        changerStatut(StatutRendezVous.COMPLETE);
    }

    private void changerStatut(StatutRendezVous cible) {
        if (!statut.peutPasserA(cible)) {
            throw new RegleMetierException("transition-invalide",
                    "Impossible de passer de " + statut + " à " + cible + ".");
        }
        this.statut = cible;
    }

    public Long getId() {
        return id;
    }

    public Patient getPatient() {
        return patient;
    }

    public LocalDateTime getDebut() {
        return debut;
    }

    public LocalDateTime getFin() {
        return fin;
    }

    public String getMotif() {
        return motif;
    }

    public String getProfessionnel() {
        return professionnel;
    }

    public StatutRendezVous getStatut() {
        return statut;
    }

    public Integer getNiveauTriage() {
        return niveauTriage == null ? null : niveauTriage.intValue();
    }

    public Long getAppelId() {
        return appelId;
    }
}
