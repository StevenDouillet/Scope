-- Réglages de l'utilisateur, modifiables depuis la page Réglages.
ALTER TABLE users
    -- Nom affiché dans le message d'accueil ; absent par défaut (« Bonjour » seul).
    ADD COLUMN display_name VARCHAR(100),
    -- Langue de l'interface (code ISO 639-1).
    ADD COLUMN language     VARCHAR(2) NOT NULL DEFAULT 'fr',
    ADD CONSTRAINT ck_users_language CHECK (language IN ('fr', 'en')),
    ADD CONSTRAINT ck_users_display_name CHECK (display_name IS NULL OR btrim(display_name) <> '');
