-- Garage : seul le kilométrage est suivi. Heures moteur et journées circuit disparaissent.

DELETE FROM garage_vehicle_features WHERE feature IN ('ENGINE_HOURS', 'TRACK_DAYS');

ALTER TABLE garage_vehicles DROP COLUMN engine_hours, DROP COLUMN track_days;

DELETE FROM garage_meter_readings WHERE mileage_km IS NULL;
ALTER TABLE garage_meter_readings
    DROP COLUMN engine_hours,
    DROP COLUMN track_days,
    ALTER COLUMN mileage_km SET NOT NULL;

ALTER TABLE garage_schedules
    DROP COLUMN interval_hours,
    DROP COLUMN interval_track_days,
    DROP COLUMN last_hours,
    DROP COLUMN last_track_days,
    DROP COLUMN due_hours,
    DROP COLUMN due_track_days,
    DROP COLUMN lead_hours,
    DROP COLUMN lead_track_days;

ALTER TABLE garage_maintenance DROP COLUMN engine_hours, DROP COLUMN track_days;
