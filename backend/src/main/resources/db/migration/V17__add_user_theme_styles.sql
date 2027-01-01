-- Retouches de l'utilisateur sur chaque thème : {"GARDEN": {"colors": {"PRIMARY": "#a8573f"}, …}}.
-- Vide, les thèmes gardent leur aspect d'origine (ADR 0015).
ALTER TABLE users
    ADD COLUMN theme_styles JSONB NOT NULL DEFAULT '{}'::jsonb;
