-- Schéma initial. Une migration Flyway ne se modifie jamais une fois livrée :
-- toute évolution passe par un nouveau fichier V2, V3, etc.

CREATE TABLE patient (
    id                       BIGSERIAL PRIMARY KEY,
    nom                      VARCHAR(100) NOT NULL,
    prenom                   VARCHAR(100) NOT NULL,
    date_naissance           DATE         NOT NULL,
    numero_assurance_maladie VARCHAR(12)  NOT NULL UNIQUE,
    courriel                 VARCHAR(255),
    telephone                VARCHAR(20),
    langue_preferee          VARCHAR(2)   NOT NULL DEFAULT 'FR',
    cree_le                  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_patient_langue CHECK (langue_preferee IN ('FR', 'EN'))
);

-- Recherche par nom insensible à la casse
CREATE INDEX ix_patient_nom ON patient (lower(nom), lower(prenom));

CREATE TABLE rendez_vous (
    id             BIGSERIAL PRIMARY KEY,
    patient_id     BIGINT       NOT NULL REFERENCES patient (id),
    debut          TIMESTAMP    NOT NULL,
    fin            TIMESTAMP    NOT NULL,
    motif          VARCHAR(255) NOT NULL,
    professionnel  VARCHAR(100) NOT NULL,
    statut         VARCHAR(20)  NOT NULL,
    version        BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT ck_rdv_statut CHECK (statut IN ('PLANIFIE', 'CONFIRME', 'ANNULE', 'COMPLETE')),
    CONSTRAINT ck_rdv_periode CHECK (fin > debut)
);

-- Index utilisés par la détection de chevauchement et la liste du jour
CREATE INDEX ix_rdv_professionnel_debut ON rendez_vous (professionnel, debut);
CREATE INDEX ix_rdv_patient ON rendez_vous (patient_id);
