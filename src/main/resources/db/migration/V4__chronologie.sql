CREATE TABLE evenement (
    id              BIGSERIAL PRIMARY KEY,
    candidature_id  BIGINT      NOT NULL REFERENCES candidature(id) ON DELETE CASCADE,
    contact_id      BIGINT      REFERENCES contact(id) ON DELETE SET NULL,
    date_evenement  DATE        NOT NULL,
    type            VARCHAR(30) NOT NULL,
    description     TEXT,
    automatique     BOOLEAN     NOT NULL DEFAULT FALSE,
    cree_le         TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_evenement_candidature ON evenement(candidature_id, date_evenement DESC);

-- Reprise de l'existant : un événement "Envoi" pour chaque candidature déjà envoyée
INSERT INTO evenement (candidature_id, date_evenement, type, description, automatique, cree_le)
SELECT id, date_candidature, 'ENVOI', 'Candidature envoyée', TRUE, now()
FROM candidature
WHERE date_candidature IS NOT NULL;
