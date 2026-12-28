-- Module Garage (voir docs/architecture/GARAGE.md). Énumérations en VARCHAR, contrôlées par l'application.
-- Compteurs : kilomètres, heures moteur et journées circuit, tous facultatifs.

CREATE TABLE garage_vehicles (
    id                  UUID           PRIMARY KEY,
    owner_id            UUID           NOT NULL,
    -- Surnom facultatif : sans lui, le véhicule s'appelle « Marque Modèle ».
    name                VARCHAR(100),
    make                VARCHAR(100)   NOT NULL,
    model               VARCHAR(100)   NOT NULL,
    trim_level          VARCHAR(100),
    model_year          INTEGER,
    color               VARCHAR(100),
    license_plate       VARCHAR(20),
    vin                 VARCHAR(30),
    engine              VARCHAR(100),
    displacement_cc     INTEGER,
    power_hp            INTEGER,
    torque_nm           INTEGER,
    fuel                VARCHAR(20),
    gearbox             VARCHAR(20),
    drivetrain          VARCHAR(20),
    weight_kg           INTEGER,
    purchased_on        DATE,
    purchase_price      NUMERIC(12, 2),
    -- Kilométrage à l'achat : base du coût au kilomètre.
    purchase_mileage_km INTEGER,
    estimated_value     NUMERIC(12, 2),
    -- Renseignée, le véhicule est vendu : plus d'alerte.
    sold_on             DATE,
    sale_price          NUMERIC(12, 2),
    usage_profile       VARCHAR(20)    NOT NULL,
    vehicle_condition   VARCHAR(20)    NOT NULL,
    notes               VARCHAR(10000),
    mileage_km          INTEGER,
    engine_hours        NUMERIC(8, 1),
    track_days          INTEGER,
    archived            BOOLEAN        NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ    NOT NULL,
    updated_at          TIMESTAMPTZ    NOT NULL,
    version             BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT fk_garage_vehicles_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_garage_vehicles_make CHECK (btrim(make) <> ''),
    CONSTRAINT ck_garage_vehicles_model CHECK (btrim(model) <> '')
);
CREATE INDEX idx_garage_vehicles_owner ON garage_vehicles (owner_id);

-- Suivis activés pour un véhicule (kilométrage, assurance, contrôle technique…).
CREATE TABLE garage_vehicle_features (
    vehicle_id UUID        NOT NULL,
    feature    VARCHAR(20) NOT NULL,
    PRIMARY KEY (vehicle_id, feature),
    CONSTRAINT fk_garage_vehicle_features_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES garage_vehicles (id) ON DELETE CASCADE
);

-- Relevés de compteurs, un par jour au plus.
CREATE TABLE garage_meter_readings (
    id           UUID          PRIMARY KEY,
    owner_id     UUID          NOT NULL,
    vehicle_id   UUID          NOT NULL,
    read_on      DATE          NOT NULL,
    mileage_km   INTEGER,
    engine_hours NUMERIC(8, 1),
    track_days   INTEGER,
    CONSTRAINT fk_garage_meter_readings_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_garage_meter_readings_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES garage_vehicles (id) ON DELETE CASCADE,
    CONSTRAINT uk_garage_meter_readings_day UNIQUE (vehicle_id, read_on)
);

-- Échéances : entretien prévu, règle de récurrence ou simple rappel.
CREATE TABLE garage_schedules (
    id                  UUID          PRIMARY KEY,
    owner_id            UUID          NOT NULL,
    vehicle_id          UUID          NOT NULL,
    type                VARCHAR(30)   NOT NULL,
    title               VARCHAR(200),
    description         VARCHAR(10000),
    -- Récurrence : le premier critère atteint déclenche l'échéance. Tout NULL = une seule fois.
    interval_months     INTEGER,
    interval_km         INTEGER,
    interval_hours      NUMERIC(8, 1),
    interval_track_days INTEGER,
    -- Dernière réalisation, base de calcul de la prochaine échéance.
    last_on             DATE,
    last_km             INTEGER,
    last_hours          NUMERIC(8, 1),
    last_track_days     INTEGER,
    due_on              DATE,
    due_km              INTEGER,
    due_hours           NUMERIC(8, 1),
    due_track_days      INTEGER,
    -- Anticipation de l'alerte.
    lead_days           INTEGER       NOT NULL,
    lead_km             INTEGER       NOT NULL,
    lead_hours          NUMERIC(8, 1) NOT NULL,
    lead_track_days     INTEGER       NOT NULL,
    active              BOOLEAN       NOT NULL DEFAULT TRUE,
    completed           BOOLEAN       NOT NULL DEFAULT FALSE,
    snoozed_until       DATE,
    created_at          TIMESTAMPTZ   NOT NULL,
    version             BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT fk_garage_schedules_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_garage_schedules_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES garage_vehicles (id) ON DELETE CASCADE
);
CREATE INDEX idx_garage_schedules_owner_vehicle ON garage_schedules (owner_id, vehicle_id);

-- Entretiens réalisés. Leur coût alimente directement les dépenses, sans copie.
CREATE TABLE garage_maintenance (
    id           UUID           PRIMARY KEY,
    owner_id     UUID           NOT NULL,
    vehicle_id   UUID           NOT NULL,
    -- Échéance clôturée ou renouvelée par cet entretien.
    schedule_id  UUID,
    type         VARCHAR(30)    NOT NULL,
    title        VARCHAR(200),
    description  VARCHAR(10000),
    done_on      DATE           NOT NULL,
    mileage_km   INTEGER,
    engine_hours NUMERIC(8, 1),
    track_days   INTEGER,
    self_made    BOOLEAN        NOT NULL,
    provider     VARCHAR(200),
    parts        VARCHAR(10000),
    parts_cost   NUMERIC(12, 2),
    labor_cost   NUMERIC(12, 2),
    total_cost   NUMERIC(12, 2),
    notes        VARCHAR(10000),
    created_at   TIMESTAMPTZ    NOT NULL,
    version      BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT fk_garage_maintenance_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_garage_maintenance_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES garage_vehicles (id) ON DELETE CASCADE,
    CONSTRAINT fk_garage_maintenance_schedule
        FOREIGN KEY (schedule_id) REFERENCES garage_schedules (id) ON DELETE SET NULL
);
CREATE INDEX idx_garage_maintenance_owner_vehicle ON garage_maintenance (owner_id, vehicle_id);
CREATE INDEX idx_garage_maintenance_schedule ON garage_maintenance (schedule_id);

CREATE TABLE garage_upgrades (
    id             UUID           PRIMARY KEY,
    owner_id       UUID           NOT NULL,
    vehicle_id     UUID           NOT NULL,
    title          VARCHAR(200)   NOT NULL,
    description    VARCHAR(10000),
    category       VARCHAR(20)    NOT NULL,
    priority       VARCHAR(20)    NOT NULL,
    status         VARCHAR(20)    NOT NULL,
    estimated_cost NUMERIC(12, 2),
    actual_cost    NUMERIC(12, 2),
    supplier       VARCHAR(200),
    part_reference VARCHAR(200),
    product_url    VARCHAR(2048),
    notes          VARCHAR(10000),
    done_on        DATE,
    -- Rang dans la colonne du kanban ; 0 = pas encore placée, en tête.
    position       INTEGER        NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ    NOT NULL,
    version        BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT fk_garage_upgrades_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_garage_upgrades_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES garage_vehicles (id) ON DELETE CASCADE,
    CONSTRAINT ck_garage_upgrades_title CHECK (btrim(title) <> ''),
    CONSTRAINT ck_garage_upgrades_url CHECK (product_url IS NULL OR product_url ~* '^https?://')
);
CREATE INDEX idx_garage_upgrades_owner_vehicle ON garage_upgrades (owner_id, vehicle_id);

-- Dépenses saisies à la main. Achat, entretiens et améliorations n'y sont jamais recopiés.
CREATE TABLE garage_expenses (
    id         UUID           PRIMARY KEY,
    owner_id   UUID           NOT NULL,
    vehicle_id UUID           NOT NULL,
    category   VARCHAR(20)    NOT NULL,
    title      VARCHAR(200)   NOT NULL,
    amount     NUMERIC(12, 2) NOT NULL,
    spent_on   DATE           NOT NULL,
    supplier   VARCHAR(200),
    notes      VARCHAR(10000),
    created_at TIMESTAMPTZ    NOT NULL,
    version    BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT fk_garage_expenses_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_garage_expenses_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES garage_vehicles (id) ON DELETE CASCADE,
    CONSTRAINT ck_garage_expenses_title CHECK (btrim(title) <> '')
);
CREATE INDEX idx_garage_expenses_owner_vehicle ON garage_expenses (owner_id, vehicle_id);

CREATE TABLE garage_documents (
    id            UUID         PRIMARY KEY,
    owner_id      UUID         NOT NULL,
    vehicle_id    UUID         NOT NULL,
    kind          VARCHAR(30)  NOT NULL,
    title         VARCHAR(200),
    description   VARCHAR(10000),
    issued_on     DATE,
    expires_on    DATE,
    -- Rappel avant expiration, en jours ; NULL = pas de rappel.
    reminder_days INTEGER,
    snoozed_until DATE,
    created_at    TIMESTAMPTZ  NOT NULL,
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT fk_garage_documents_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_garage_documents_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES garage_vehicles (id) ON DELETE CASCADE
);
CREATE INDEX idx_garage_documents_owner_vehicle ON garage_documents (owner_id, vehicle_id);

-- Photos du véhicule, factures et photos d'un entretien ou d'une amélioration, pages d'un document.
CREATE TABLE garage_attachments (
    file_id     UUID        PRIMARY KEY,
    owner_id    UUID        NOT NULL,
    vehicle_id  UUID        NOT NULL,
    target_type VARCHAR(20) NOT NULL,
    target_id   UUID        NOT NULL,
    position    INTEGER     NOT NULL,
    CONSTRAINT fk_garage_attachments_file FOREIGN KEY (file_id) REFERENCES stored_files (id) ON DELETE CASCADE,
    CONSTRAINT fk_garage_attachments_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_garage_attachments_vehicle
        FOREIGN KEY (vehicle_id) REFERENCES garage_vehicles (id) ON DELETE CASCADE
);
CREATE INDEX idx_garage_attachments_target ON garage_attachments (owner_id, target_type, target_id);
CREATE INDEX idx_garage_attachments_vehicle ON garage_attachments (vehicle_id);
