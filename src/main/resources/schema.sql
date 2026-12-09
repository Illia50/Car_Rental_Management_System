-- Car Rental Management System - SQLite schema
-- Vehicles use class-table inheritance: common columns in "vehicles",
-- type-specific columns in one detail table per subclass.

CREATE TABLE IF NOT EXISTS users (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    username       TEXT    NOT NULL UNIQUE,
    password_hash  TEXT    NOT NULL,
    password_salt  TEXT    NOT NULL,
    full_name      TEXT    NOT NULL,
    role           TEXT    NOT NULL CHECK (role IN ('ADMIN', 'MANAGER', 'MECHANIC', 'CUSTOMER')),
    active         INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1)),
    -- filled only for customer accounts: the customer this login belongs to
    customer_id    INTEGER UNIQUE REFERENCES customers (id) ON DELETE CASCADE,
    CHECK ((role = 'CUSTOMER') = (customer_id IS NOT NULL))
);

CREATE TABLE IF NOT EXISTS customers (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    first_name      TEXT NOT NULL,
    last_name       TEXT NOT NULL,
    email           TEXT NOT NULL UNIQUE,
    phone           TEXT NOT NULL,
    date_of_birth   TEXT NOT NULL,
    license_number  TEXT NOT NULL UNIQUE,
    license_expiry  TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS vehicles (
    id                    INTEGER PRIMARY KEY AUTOINCREMENT,
    vehicle_type          TEXT    NOT NULL CHECK (vehicle_type IN ('CAR', 'ELECTRIC_CAR', 'VAN', 'MOTORCYCLE')),
    plate_number          TEXT    NOT NULL UNIQUE,
    brand                 TEXT    NOT NULL,
    model                 TEXT    NOT NULL,
    production_year       INTEGER NOT NULL CHECK (production_year >= 1990),
    daily_rate            REAL    NOT NULL CHECK (daily_rate > 0),
    mileage               INTEGER NOT NULL DEFAULT 0 CHECK (mileage >= 0),
    last_service_mileage  INTEGER NOT NULL DEFAULT 0 CHECK (last_service_mileage >= 0),
    status                TEXT    NOT NULL DEFAULT 'AVAILABLE'
                                  CHECK (status IN ('AVAILABLE', 'RENTED', 'MAINTENANCE', 'RETIRED'))
);

CREATE TABLE IF NOT EXISTS car_details (
    vehicle_id    INTEGER PRIMARY KEY REFERENCES vehicles (id) ON DELETE CASCADE,
    seats         INTEGER NOT NULL CHECK (seats BETWEEN 2 AND 9),
    transmission  TEXT    NOT NULL CHECK (transmission IN ('MANUAL', 'AUTOMATIC'))
);

CREATE TABLE IF NOT EXISTS electric_car_details (
    vehicle_id            INTEGER PRIMARY KEY REFERENCES car_details (vehicle_id) ON DELETE CASCADE,
    battery_capacity_kwh  REAL    NOT NULL CHECK (battery_capacity_kwh > 0),
    range_km              INTEGER NOT NULL CHECK (range_km > 0)
);

CREATE TABLE IF NOT EXISTS van_details (
    vehicle_id       INTEGER PRIMARY KEY REFERENCES vehicles (id) ON DELETE CASCADE,
    cargo_volume_m3  REAL    NOT NULL CHECK (cargo_volume_m3 > 0),
    max_load_kg      INTEGER NOT NULL CHECK (max_load_kg > 0)
);

CREATE TABLE IF NOT EXISTS motorcycle_details (
    vehicle_id  INTEGER PRIMARY KEY REFERENCES vehicles (id) ON DELETE CASCADE,
    engine_cc   INTEGER NOT NULL CHECK (engine_cc > 0)
);

CREATE TABLE IF NOT EXISTS rentals (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    customer_id         INTEGER NOT NULL REFERENCES customers (id) ON DELETE RESTRICT,
    vehicle_id          INTEGER NOT NULL REFERENCES vehicles (id) ON DELETE RESTRICT,
    created_by          INTEGER NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    start_date          TEXT    NOT NULL,
    planned_end_date    TEXT    NOT NULL,
    actual_return_date  TEXT,
    start_mileage       INTEGER NOT NULL CHECK (start_mileage >= 0),
    end_mileage         INTEGER,
    daily_rate          REAL    NOT NULL CHECK (daily_rate > 0),
    with_insurance      INTEGER NOT NULL DEFAULT 0 CHECK (with_insurance IN (0, 1)),
    deposit             REAL    NOT NULL CHECK (deposit >= 0),
    planned_price       REAL    NOT NULL CHECK (planned_price >= 0),
    extra_charges       REAL    NOT NULL DEFAULT 0 CHECK (extra_charges >= 0),
    final_price         REAL,
    status              TEXT    NOT NULL CHECK (status IN ('RESERVED', 'ACTIVE', 'COMPLETED', 'CANCELLED')),
    CHECK (planned_end_date > start_date),
    CHECK (end_mileage IS NULL OR end_mileage >= start_mileage),
    CHECK (status <> 'COMPLETED' OR (actual_return_date IS NOT NULL AND final_price IS NOT NULL))
);

CREATE TABLE IF NOT EXISTS maintenance_records (
    id                  INTEGER PRIMARY KEY AUTOINCREMENT,
    vehicle_id          INTEGER NOT NULL REFERENCES vehicles (id) ON DELETE CASCADE,
    mechanic_id         INTEGER REFERENCES users (id) ON DELETE SET NULL,
    maintenance_type    TEXT    NOT NULL CHECK (maintenance_type IN ('SCHEDULED_SERVICE', 'OIL_CHANGE', 'TIRES',
                                       'BRAKES', 'BATTERY_CHECK', 'INSPECTION', 'REPAIR')),
    description         TEXT    NOT NULL,
    scheduled_date      TEXT    NOT NULL,
    started_date        TEXT,
    completed_date      TEXT,
    cost                REAL    NOT NULL DEFAULT 0 CHECK (cost >= 0),
    mileage_at_service  INTEGER CHECK (mileage_at_service IS NULL OR mileage_at_service >= 0),
    CHECK (completed_date IS NULL OR completed_date >= scheduled_date),
    CHECK (completed_date IS NULL OR started_date IS NOT NULL)
);

CREATE TABLE IF NOT EXISTS damage_reports (
    id                   INTEGER PRIMARY KEY AUTOINCREMENT,
    vehicle_id           INTEGER NOT NULL REFERENCES vehicles (id) ON DELETE CASCADE,
    rental_id            INTEGER REFERENCES rentals (id) ON DELETE SET NULL,
    reported_date        TEXT    NOT NULL,
    description          TEXT    NOT NULL,
    severity             TEXT    NOT NULL CHECK (severity IN ('MINOR', 'MODERATE', 'SEVERE')),
    repair_cost          REAL    NOT NULL DEFAULT 0 CHECK (repair_cost >= 0),
    charged_to_customer  INTEGER NOT NULL DEFAULT 0 CHECK (charged_to_customer IN (0, 1)),
    repaired             INTEGER NOT NULL DEFAULT 0 CHECK (repaired IN (0, 1))
);

CREATE INDEX IF NOT EXISTS idx_rentals_vehicle_status ON rentals (vehicle_id, status);
CREATE INDEX IF NOT EXISTS idx_rentals_customer ON rentals (customer_id);
CREATE INDEX IF NOT EXISTS idx_maintenance_vehicle ON maintenance_records (vehicle_id);
CREATE INDEX IF NOT EXISTS idx_damage_vehicle ON damage_reports (vehicle_id);
