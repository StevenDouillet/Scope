-- Refresh tokens émis par Scope (ADR 0004). Seul le hachage SHA-256 est stocké.
CREATE TABLE refresh_tokens (
    id         UUID        PRIMARY KEY,
    user_id    UUID        NOT NULL,
    -- SHA-256 hexadécimal de la valeur remise au client.
    token_hash CHAR(64)    NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    -- Renseigné quand le jeton est utilisé (rotation), révoqué (déconnexion) ou invalidé (vol).
    revoked_at TIMESTAMPTZ,
    CONSTRAINT uk_refresh_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_refresh_tokens_user_active ON refresh_tokens (user_id) WHERE revoked_at IS NULL;

-- Verrouillage optimiste des utilisateurs (connexions simultanées depuis plusieurs clients).
ALTER TABLE users ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
