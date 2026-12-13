-- Utilisateurs de Scope, identifiés par leur compte Google (ADR 0004).
-- Toutes les données métier y seront rattachées par une colonne owner_id (ADR 0001).
CREATE TABLE users (
    id             UUID         PRIMARY KEY,
    -- Identifiant stable du compte Google (claim « sub » de l'ID token).
    google_subject VARCHAR(255) NOT NULL,
    email          VARCHAR(320) NOT NULL,
    -- Prénom affiché dans le message d'accueil.
    first_name     VARCHAR(100),
    created_at     TIMESTAMPTZ  NOT NULL,
    updated_at     TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uk_users_google_subject UNIQUE (google_subject),
    CONSTRAINT uk_users_email UNIQUE (email)
);
