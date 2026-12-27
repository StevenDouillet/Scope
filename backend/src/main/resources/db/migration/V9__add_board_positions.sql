-- Rang d'une carte dans sa colonne de kanban, choisi par glisser-déposer (1, 2, 3…).
-- 0 = pas encore placée : la carte s'affiche en tête de colonne, selon les règles de tri du module.
ALTER TABLE tasks ADD COLUMN position INTEGER NOT NULL DEFAULT 0;
ALTER TABLE projects ADD COLUMN position INTEGER NOT NULL DEFAULT 0;
ALTER TABLE job_applications ADD COLUMN position INTEGER NOT NULL DEFAULT 0;

-- Les nouveaux projets arrivent désormais en tête de colonne, comme les tâches :
-- les projets existants gardent leur ordre actuel (les plus anciens d'abord).
UPDATE projects
SET position = ranked.rank
FROM (SELECT id, row_number() OVER (PARTITION BY owner_id, status ORDER BY created_at) AS rank FROM projects) ranked
WHERE projects.id = ranked.id;
