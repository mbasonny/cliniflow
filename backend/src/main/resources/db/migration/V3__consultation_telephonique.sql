-- Consignation des appels reçus par la ligne de consultation téléphonique.
-- Le patient est facultatif : l'appelant n'est pas toujours connu du système.

CREATE TABLE appel (
    id                  BIGSERIAL PRIMARY KEY,
    recu_le             TIMESTAMPTZ  NOT NULL,
    patient_id          BIGINT       REFERENCES patient (id),
    nom_appelant        VARCHAR(150) NOT NULL,
    telephone_appelant  VARCHAR(20)  NOT NULL,
    motif               VARCHAR(255) NOT NULL,
    notes               VARCHAR(2000),
    age                 SMALLINT     NOT NULL,
    frequence_cardiaque SMALLINT     NOT NULL,
    saturation_oxygene  SMALLINT     NOT NULL,
    temperature         NUMERIC(4,1) NOT NULL,
    douleur             SMALLINT     NOT NULL,
    etat_conscience     VARCHAR(12)  NOT NULL,
    niveau              SMALLINT     NOT NULL,
    orientation         VARCHAR(25)  NOT NULL,
    infirmiere          VARCHAR(100) NOT NULL,
    CONSTRAINT ck_appel_niveau CHECK (niveau BETWEEN 1 AND 5),
    CONSTRAINT ck_appel_douleur CHECK (douleur BETWEEN 0 AND 10)
);

-- Les rapports filtrent toujours sur une période : index sur la date de réception
CREATE INDEX ix_appel_recu_le ON appel (recu_le);
