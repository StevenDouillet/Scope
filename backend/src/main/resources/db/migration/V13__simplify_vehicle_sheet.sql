-- Garage : fiche technique réduite à l'essentiel, et plus de colonne « À planifier » dans les améliorations.

ALTER TABLE garage_vehicles
    DROP COLUMN engine,
    DROP COLUMN displacement_cc,
    DROP COLUMN torque_nm,
    DROP COLUMN weight_kg;

UPDATE garage_upgrades SET status = 'IDEA', position = 0 WHERE status = 'TO_PLAN';
