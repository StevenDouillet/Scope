-- Raccourcis de l'utilisateur (page Raccourcis, bandeau de la vue d'ensemble, Alt+1…9).
CREATE TABLE shortcuts (
    id         UUID          PRIMARY KEY,
    owner_id   UUID          NOT NULL,
    name       VARCHAR(100)  NOT NULL,
    url        VARCHAR(2048) NOT NULL,
    -- Ordre d'affichage (0, 1, 2…) ; les neuf premiers ont un raccourci clavier.
    position   INTEGER       NOT NULL,
    created_at TIMESTAMPTZ   NOT NULL,
    version    BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT fk_shortcuts_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_shortcuts_name CHECK (btrim(name) <> ''),
    CONSTRAINT ck_shortcuts_url CHECK (url ~* '^https?://')
);
CREATE INDEX idx_shortcuts_owner_position ON shortcuts (owner_id, position);
