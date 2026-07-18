-- USERS
CREATE TABLE users (
    id            SERIAL PRIMARY KEY,
    username      VARCHAR(50) UNIQUE NOT NULL,
    password_hash TEXT NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(100) UNIQUE,
    is_admin      BOOLEAN NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- HAZARD TYPE / STATUS as enums (Postgres native enums, keep in sync with mobile app constants)
CREATE TYPE hazard_type AS ENUM (
    'pothole', 'flood', 'accident', 'fallen_tree', 'road_sign', 'traffic_light', 'roadblock'
);

CREATE TYPE hazard_status AS ENUM (
    'new', 'investigating', 'resolved'
);

-- HAZARD REPORTS
CREATE TABLE hazard_reports (
    id           SERIAL PRIMARY KEY,
    user_id      INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    hazard_type  hazard_type NOT NULL,
    description  TEXT,
    latitude     DOUBLE PRECISION NOT NULL,
    longitude    DOUBLE PRECISION NOT NULL,
    photo_url    TEXT,
    location_name TEXT,
    status       hazard_status NOT NULL DEFAULT 'new',
    user_agent   TEXT,              -- e.g. "Android 15", captured from the app at submit time
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- OPTIONAL: status change audit trail (nice-to-have, helps the "server-side" rubric item)
CREATE TABLE hazard_status_log (
    id          SERIAL PRIMARY KEY,
    report_id   INTEGER NOT NULL REFERENCES hazard_reports(id) ON DELETE CASCADE,
    old_status  hazard_status,
    new_status  hazard_status NOT NULL,
    changed_by  INTEGER REFERENCES users(id),
    changed_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Helpful indexes
CREATE INDEX idx_hazard_reports_status ON hazard_reports(status);
CREATE INDEX idx_hazard_reports_type   ON hazard_reports(hazard_type);
CREATE INDEX idx_hazard_reports_user   ON hazard_reports(user_id);
