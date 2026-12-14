-- ============================================================================
-- EVRoute IAM Service — Initial Schema (Database: evroute_iam)
-- PostgreSQL 18+ (gen_random_uuid() built-in)
-- ============================================================================

CREATE TABLE IF NOT EXISTS users (
    id              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    email           VARCHAR(255)    NOT NULL,
    password_hash   VARCHAR(255)    NOT NULL,
    full_name       VARCHAR(120)    NOT NULL,
    phone_number    VARCHAR(20)     NULL,
    role            VARCHAR(20)     NOT NULL DEFAULT 'USER',
    status          VARCHAR(20)     NOT NULL DEFAULT 'ACTIVE',
    last_login_at   TIMESTAMPTZ     NULL,
    created_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ     NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_users_email       UNIQUE (email),
    CONSTRAINT ck_users_email_lower CHECK (email = LOWER(BTRIM(email))),
    CONSTRAINT ck_users_role        CHECK (role IN ('USER', 'ADMIN')),
    CONSTRAINT ck_users_status      CHECK (status IN ('ACTIVE', 'LOCKED'))
);

CREATE INDEX IF NOT EXISTS idx_users_role_status
    ON users (role, status);

CREATE INDEX IF NOT EXISTS idx_users_created_at
    ON users (created_at DESC);

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id                      UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                 UUID            NOT NULL,
    token_hash              VARCHAR(64)     NOT NULL,
    expires_at              TIMESTAMPTZ     NOT NULL,
    revoked_at              TIMESTAMPTZ     NULL,
    replaced_by_token_id    UUID            NULL,
    user_agent              VARCHAR(255)    NULL,
    created_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_refresh_tokens_token_hash
        UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_refresh_tokens_replaced_by
        FOREIGN KEY (replaced_by_token_id) REFERENCES refresh_tokens (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user_id
    ON refresh_tokens (user_id);

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_expires_at
    ON refresh_tokens (expires_at);

CREATE TABLE IF NOT EXISTS user_vehicles (
    id                          UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                     UUID            NOT NULL,
    nickname                    VARCHAR(80)     NOT NULL,
    vehicle_profile_code        VARCHAR(20)     NOT NULL,
    battery_capacity_kwh        NUMERIC(6, 2)   NOT NULL,
    consumption_kwh_per_100km   NUMERIC(6, 2)   NOT NULL,
    preferred_connector_code    VARCHAR(50)     NULL,
    is_default                  BOOLEAN         NOT NULL DEFAULT FALSE,
    created_at                  TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ     NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_user_vehicles_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_user_vehicles_profile_code
        CHECK (vehicle_profile_code IN ('CAR', 'MOTORCYCLE')),
    CONSTRAINT ck_user_vehicles_battery_positive
        CHECK (battery_capacity_kwh > 0),
    CONSTRAINT ck_user_vehicles_consumption_positive
        CHECK (consumption_kwh_per_100km > 0)
);

CREATE INDEX IF NOT EXISTS idx_user_vehicles_user_id
    ON user_vehicles (user_id);

CREATE UNIQUE INDEX IF NOT EXISTS uq_user_vehicles_default_per_user
    ON user_vehicles (user_id)
    WHERE is_default = TRUE;

CREATE TABLE IF NOT EXISTS user_favorite_stations (
    user_id     UUID            NOT NULL,
    station_id  UUID            NOT NULL,
    note        VARCHAR(200)    NULL,
    created_at  TIMESTAMPTZ     NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_user_favorite_stations
        PRIMARY KEY (user_id, station_id),
    CONSTRAINT fk_user_favorite_stations_user
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_user_favorite_stations_user_created
    ON user_favorite_stations (user_id, created_at DESC);
