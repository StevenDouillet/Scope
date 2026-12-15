-- Réglages de connexion, modifiables en base sans redéploiement (une seule ligne).
-- Comptes par e-mail et mot de passe désactivés pour l'instant : connexion Google seulement.
-- Pour les réactiver :
--   UPDATE sign_in_settings SET password_accounts_enabled = TRUE, updated_at = now();
CREATE TABLE sign_in_settings (
    id                        SMALLINT    PRIMARY KEY,
    -- Inscription, connexion par mot de passe, mot de passe oublié et liens envoyés par e-mail.
    password_accounts_enabled BOOLEAN     NOT NULL,
    updated_at                TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_sign_in_settings_single_row CHECK (id = 1)
);

INSERT INTO sign_in_settings (id, password_accounts_enabled, updated_at) VALUES (1, FALSE, now());
