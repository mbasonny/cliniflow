package com.cliniflow.appel;

import com.cliniflow.patient.Patient;
import com.cliniflow.triage.EtatConscience;
import com.cliniflow.triage.Orientation;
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
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Trace d'une consultation téléphonique. On conserve les signes saisis ET le résultat calculé :
 * si les règles de triage changent plus tard, on sait toujours sur quelle base la décision a été prise.
 */
@Entity
@Table(name = "appel")
public class Appel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recu_le", nullable = false)
    private Instant recuLe;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id")
    private Patient patient;

    @Column(name = "nom_appelant", nullable = false)
    private String nomAppelant;

    @Column(name = "telephone_appelant", nullable = false)
    private String telephoneAppelant;

    @Column(nullable = false)
    private String motif;

    @Column(length = 2000)
    private String notes;

    @Column(nullable = false)
    private short age;

    @Column(name = "frequence_cardiaque", nullable = false)
    private short frequenceCardiaque;

    @Column(name = "saturation_oxygene", nullable = false)
    private short saturationOxygene;

    @Column(nullable = false, precision = 4, scale = 1)
    private BigDecimal temperature;

    @Column(nullable = false)
    private short douleur;

    @Enumerated(EnumType.STRING)
    @Column(name = "etat_conscience", nullable = false)
    private EtatConscience etatConscience;

    @Column(nullable = false)
    private short niveau;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Orientation orientation;

    @Column(nullable = false)
    private String infirmiere;

    protected Appel() {
    }

    /** Constructeur utilisé par AppelService; les signes vitaux sont copiés depuis la requête validée. */
    public Appel(Instant recuLe, Patient patient, String nomAppelant, String telephoneAppelant, String motif, String notes,
          int age, int frequenceCardiaque, int saturationOxygene, double temperature, int douleur,
          EtatConscience etatConscience, int niveau, Orientation orientation, String infirmiere) {
        this.recuLe = recuLe;
        this.patient = patient;
        this.nomAppelant = nomAppelant;
        this.telephoneAppelant = telephoneAppelant;
        this.motif = motif;
        this.notes = notes;
        this.age = (short) age;
        this.frequenceCardiaque = (short) frequenceCardiaque;
        this.saturationOxygene = (short) saturationOxygene;
        this.temperature = BigDecimal.valueOf(temperature);
        this.douleur = (short) douleur;
        this.etatConscience = etatConscience;
        this.niveau = (short) niveau;
        this.orientation = orientation;
        this.infirmiere = infirmiere;
    }

    public Long getId() {
        return id;
    }

    public Instant getRecuLe() {
        return recuLe;
    }

    public Patient getPatient() {
        return patient;
    }

    public String getNomAppelant() {
        return nomAppelant;
    }

    public String getMotif() {
        return motif;
    }

    public String getNotes() {
        return notes;
    }

    public int getNiveau() {
        return niveau;
    }

    public Orientation getOrientation() {
        return orientation;
    }

    public String getInfirmiere() {
        return infirmiere;
    }
}
