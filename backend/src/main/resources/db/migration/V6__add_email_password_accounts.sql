-- Comptes par e-mail et mot de passe (ADR 0010), à côté de la connexion Google.

-- Un compte créé avec un e-mail n'a pas (encore) de compte Google rattaché.
ALTER TABLE users ALTER COLUMN google_subject DROP NOT NULL;

-- Les adresses sont comparées sans tenir compte de la casse : elles sont stockées en minuscules.
UPDATE users SET email = lower(btrim(email));

ALTER TABLE users
    -- Hachage du mot de passe (format {id}hash de Spring Security) ; absent pour un compte Google seul.
    ADD COLUMN password_hash         VARCHAR(255),
    -- Date de confirmation de l'adresse ; absente tant que le lien reçu par e-mail n'a pas été ouvert.
    ADD COLUMN email_verified_at     TIMESTAMPTZ,
    -- Échecs de connexion consécutifs avec un mot de passe, remis à zéro après une réussite.
    ADD COLUMN failed_login_attempts INTEGER NOT NULL DEFAULT 0,
    -- Connexion par mot de passe refusée jusqu'à cet instant après trop d'échecs.
    ADD COLUMN locked_until          TIMESTAMPTZ,
    ADD CONSTRAINT ck_users_email_lowercase CHECK (email = lower(email)),
    ADD CONSTRAINT ck_users_credentials CHECK (google_subject IS NOT NULL OR password_hash IS NOT NULL);

-- Une adresse fournie par Google est déjà vérifiée.
UPDATE users SET email_verified_at = created_at WHERE google_subject IS NOT NULL;

-- Liens envoyés par e-mail : confirmation d'adresse et réinitialisation du mot de passe.
-- Seul le hachage SHA-256 est stocké, comme pour les refresh tokens.
CREATE TABLE email_tokens (
    id         UUID        PRIMARY KEY,
    user_id    UUID        NOT NULL,
    purpose    VARCHAR(20) NOT NULL,
    token_hash CHAR(64)    NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    -- Renseigné quand le lien est utilisé ou remplacé par un plus récent.
    used_at    TIMESTAMPTZ,
    CONSTRAINT uk_email_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT ck_email_tokens_purpose CHECK (purpose IN ('VERIFY_EMAIL', 'RESET_PASSWORD')),
    CONSTRAINT fk_email_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX idx_email_tokens_user_purpose ON email_tokens (user_id, purpose, created_at);
