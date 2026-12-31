-- Calendriers externes suivis en lecture seule (ADR 0013). L'adresse donne accès au calendrier :
-- elle se traite comme un secret (jamais renvoyée par l'API, jamais journalisée).
CREATE TABLE calendar_sources (
    id           UUID         PRIMARY KEY,
    owner_id     UUID         NOT NULL,
    name         VARCHAR(100) NOT NULL,
    color        VARCHAR(20)  NOT NULL,
    visible      BOOLEAN      NOT NULL,
    url          TEXT         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    -- Dernière lecture réussie, et dernière tentative avec sa cause d'échec éventuelle.
    synced_at    TIMESTAMPTZ  NOT NULL,
    attempted_at TIMESTAMPTZ  NOT NULL,
    failure      VARCHAR(30),
    CONSTRAINT fk_calendar_sources_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_calendar_sources_name CHECK (btrim(name) <> ''),
    CONSTRAINT ck_calendar_sources_url CHECK (url ~ '^https://')
);
CREATE INDEX idx_calendar_sources_owner ON calendar_sources (owner_id);

-- Contenu iCalendar de la dernière lecture réussie, à part car bien plus lourd que la description.
CREATE TABLE calendar_feeds (
    source_id UUID PRIMARY KEY,
    content   TEXT NOT NULL,
    CONSTRAINT fk_calendar_feeds_source FOREIGN KEY (source_id) REFERENCES calendar_sources (id) ON DELETE CASCADE
);
