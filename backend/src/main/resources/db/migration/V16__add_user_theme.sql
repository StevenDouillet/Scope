-- Thème de l'interface, choisi dans les réglages (ADR 0015).
ALTER TABLE users
    ADD COLUMN theme VARCHAR(20) NOT NULL DEFAULT 'MIDNIGHT',
    ADD CONSTRAINT ck_users_theme CHECK (theme IN ('MIDNIGHT', 'GARDEN'));
