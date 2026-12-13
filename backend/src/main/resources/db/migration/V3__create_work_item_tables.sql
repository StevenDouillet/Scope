-- Éléments de travail : une table par type, colonnes techniques communes
-- (voir docs/architecture/WORK_ITEM_MODEL.md). Statuts en VARCHAR + CHECK.

CREATE TABLE tasks (
    id         UUID          PRIMARY KEY,
    owner_id   UUID          NOT NULL,
    title      VARCHAR(1000) NOT NULL,
    status     VARCHAR(20)   NOT NULL,
    priority   BOOLEAN       NOT NULL DEFAULT FALSE,
    -- Échéance sans heure, dans le fuseau de l'utilisateur.
    deadline   DATE,
    created_at TIMESTAMPTZ   NOT NULL,
    updated_at TIMESTAMPTZ   NOT NULL,
    version    BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT fk_tasks_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_tasks_status CHECK (status IN ('TODO', 'DOING', 'WAITING', 'DONE')),
    CONSTRAINT ck_tasks_title CHECK (btrim(title) <> '')
);
CREATE INDEX idx_tasks_owner_deadline ON tasks (owner_id, deadline);

CREATE TABLE projects (
    id         UUID          PRIMARY KEY,
    owner_id   UUID          NOT NULL,
    title      VARCHAR(1000) NOT NULL,
    status     VARCHAR(20)   NOT NULL,
    deadline   DATE,
    created_at TIMESTAMPTZ   NOT NULL,
    updated_at TIMESTAMPTZ   NOT NULL,
    version    BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT fk_projects_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_projects_status CHECK (status IN ('IDEA', 'ACTIVE', 'PAUSED', 'DONE')),
    CONSTRAINT ck_projects_title CHECK (btrim(title) <> '')
);
CREATE INDEX idx_projects_owner_deadline ON projects (owner_id, deadline);

CREATE TABLE project_subtasks (
    id         UUID          PRIMARY KEY,
    project_id UUID          NOT NULL,
    title      VARCHAR(1000) NOT NULL,
    done       BOOLEAN       NOT NULL DEFAULT FALSE,
    -- Ordre d'affichage dans le projet (0, 1, 2…).
    position   INTEGER       NOT NULL,
    CONSTRAINT fk_project_subtasks_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT ck_project_subtasks_title CHECK (btrim(title) <> '')
);
CREATE INDEX idx_project_subtasks_project ON project_subtasks (project_id, position);

CREATE TABLE job_applications (
    id               UUID           PRIMARY KEY,
    owner_id         UUID           NOT NULL,
    company          VARCHAR(200)   NOT NULL,
    role             VARCHAR(200)   NOT NULL DEFAULT '',
    url              VARCHAR(2048)  NOT NULL DEFAULT '',
    notes            VARCHAR(10000) NOT NULL DEFAULT '',
    status           VARCHAR(20)    NOT NULL,
    -- Posée au premier passage hors « À postuler », jamais modifiée ensuite.
    applied_at       TIMESTAMPTZ,
    -- Dernier mouvement (candidature, relance, changement d'étape) : sert aux relances.
    last_activity_at TIMESTAMPTZ    NOT NULL,
    deadline         DATE,
    created_at       TIMESTAMPTZ    NOT NULL,
    updated_at       TIMESTAMPTZ    NOT NULL,
    version          BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT fk_job_applications_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_job_applications_status
        CHECK (status IN ('WISHLIST', 'APPLIED', 'INTERVIEW', 'OFFER', 'REJECTED')),
    CONSTRAINT ck_job_applications_company CHECK (btrim(company) <> '')
);
CREATE INDEX idx_job_applications_owner_deadline ON job_applications (owner_id, deadline);
