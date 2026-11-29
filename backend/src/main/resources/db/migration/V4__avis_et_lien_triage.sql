-- Lien entre une consultation téléphonique et le rendez-vous qui en découle,
-- et journal des avis envoyés aux patients (courriel, SMS).

ALTER TABLE rendez_vous ADD COLUMN niveau_triage SMALLINT;
ALTER TABLE rendez_vous ADD COLUMN appel_id BIGINT REFERENCES appel (id);
ALTER TABLE rendez_vous ADD COLUMN cree_le TIMESTAMPTZ NOT NULL DEFAULT now();
ALTER TABLE rendez_vous ADD CONSTRAINT ck_rdv_niveau_triage CHECK (niveau_triage BETWEEN 1 AND 5);

CREATE TABLE avis_patient (
    id                      BIGSERIAL PRIMARY KEY,
    evenement_id            UUID         NOT NULL,
    rendez_vous_id          BIGINT       REFERENCES rendez_vous (id),
    patient_id              BIGINT       REFERENCES patient (id),
    canal                   VARCHAR(10)  NOT NULL,
    destinataire_masque     VARCHAR(255),
    sujet                   VARCHAR(255) NOT NULL,
    corps                   VARCHAR(1000) NOT NULL,
    statut                  VARCHAR(10)  NOT NULL,
    fournisseur             VARCHAR(50)  NOT NULL,
    identifiant_fournisseur VARCHAR(100),
    erreur                  VARCHAR(500),
    traite_le               TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_avis_canal CHECK (canal IN ('COURRIEL', 'SMS')),
    CONSTRAINT ck_avis_statut CHECK (statut IN ('ENVOYE', 'ECHEC')),
    -- Kafka livre « au moins une fois » : la contrainte rend l'enregistrement idempotent.
    CONSTRAINT uq_avis_evenement_canal UNIQUE (evenement_id, canal)
);

CREATE INDEX ix_avis_traite_le ON avis_patient (traite_le DESC);
CREATE INDEX ix_avis_patient ON avis_patient (patient_id);
