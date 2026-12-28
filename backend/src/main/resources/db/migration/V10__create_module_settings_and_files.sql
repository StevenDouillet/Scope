-- Modules désactivés ou réactivés par l'utilisateur (ADR 0011). Sans ligne, un module est activé.
CREATE TABLE module_settings (
    id         UUID        PRIMARY KEY,
    owner_id   UUID        NOT NULL,
    module     VARCHAR(30) NOT NULL,
    enabled    BOOLEAN     NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_module_settings_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uk_module_settings_owner_module UNIQUE (owner_id, module)
);

-- Fichiers des utilisateurs (ADR 0012) : la description est séparée du contenu, plus lourd.
CREATE TABLE stored_files (
    id           UUID         PRIMARY KEY,
    owner_id     UUID         NOT NULL,
    name         VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size_bytes   BIGINT       NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL,
    CONSTRAINT fk_stored_files_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_stored_files_content_type
        CHECK (content_type IN ('application/pdf', 'image/png', 'image/jpeg', 'image/webp'))
);
CREATE INDEX idx_stored_files_owner ON stored_files (owner_id);

CREATE TABLE stored_file_contents (
    file_id UUID  PRIMARY KEY,
    content BYTEA NOT NULL,
    CONSTRAINT fk_stored_file_contents_file FOREIGN KEY (file_id) REFERENCES stored_files (id) ON DELETE CASCADE
);
-- Images et PDF sont déjà compressés : inutile de les recompresser à l'écriture.
ALTER TABLE stored_file_contents ALTER COLUMN content SET STORAGE EXTERNAL;
