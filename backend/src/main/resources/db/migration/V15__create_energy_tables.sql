-- Compteur électrique suivi par un utilisateur (ADR 0014). Le jeton donne accès à la consommation :
-- il se traite comme un secret (jamais renvoyé par l'API, jamais journalisé).
CREATE TABLE energy_meters (
    id              UUID          PRIMARY KEY,
    owner_id        UUID          NOT NULL,
    point_id        VARCHAR(14)   NOT NULL,
    token           TEXT          NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL,
    -- Dernière lecture tentée, avec sa cause d'échec éventuelle.
    attempted_at    TIMESTAMPTZ   NOT NULL,
    failure         VARCHAR(30),
    -- Tarif, facultatif : prix du kWh et abonnement TTC. Plages creuses : « 22:00-06:00,12:30-14:30 ».
    price           NUMERIC(8, 5),
    off_peak_price  NUMERIC(8, 5),
    off_peak_ranges VARCHAR(60),
    monthly_fee     NUMERIC(8, 2),
    CONSTRAINT uq_energy_meters_owner UNIQUE (owner_id),
    CONSTRAINT fk_energy_meters_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_energy_meters_point CHECK (point_id ~ '^[0-9]{14}$'),
    CONSTRAINT ck_energy_meters_off_peak CHECK ((off_peak_price IS NULL) = (off_peak_ranges IS NULL))
);

-- Consommation d'un jour, tirée des index du compteur, et puissance maximale atteinte.
CREATE TABLE energy_days (
    meter_id UUID        NOT NULL,
    day      DATE        NOT NULL,
    wh       BIGINT,
    peak_va  INTEGER,
    peak_at  TIMESTAMPTZ,
    PRIMARY KEY (meter_id, day),
    CONSTRAINT fk_energy_days_meter FOREIGN KEY (meter_id) REFERENCES energy_meters (id) ON DELETE CASCADE,
    CONSTRAINT ck_energy_days_wh CHECK (wh >= 0)
);

-- Courbe de charge : puissance moyenne sur chaque intervalle (30 minutes en général).
CREATE TABLE energy_loads (
    meter_id  UUID        NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    minutes   SMALLINT    NOT NULL,
    watts     INTEGER     NOT NULL,
    PRIMARY KEY (meter_id, starts_at),
    CONSTRAINT fk_energy_loads_meter FOREIGN KEY (meter_id) REFERENCES energy_meters (id) ON DELETE CASCADE,
    CONSTRAINT ck_energy_loads_values CHECK (minutes > 0 AND watts >= 0)
);
