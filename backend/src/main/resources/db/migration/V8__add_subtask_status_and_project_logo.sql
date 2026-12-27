-- Kanban par projet : une étape est à faire, en cours ou terminée (avant : cochée ou non).
ALTER TABLE project_subtasks ADD COLUMN status VARCHAR(20) NOT NULL DEFAULT 'TODO';
UPDATE project_subtasks SET status = 'DONE' WHERE done;
ALTER TABLE project_subtasks
    ADD CONSTRAINT ck_project_subtasks_status CHECK (status IN ('TODO', 'ACTIVE', 'DONE'));
ALTER TABLE project_subtasks DROP COLUMN done;

-- Logo réduit par le client à une petite image, stocké en « data URL » ; NULL = initiales du projet.
ALTER TABLE projects ADD COLUMN logo VARCHAR(100000);
