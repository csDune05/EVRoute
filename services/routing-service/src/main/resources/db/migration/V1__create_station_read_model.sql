-- CQRS Read-Model for EV charging & battery-swap stations inside evroute_routing.
-- Populated asynchronously by routing-service Kafka consumers listening to:
--   1. evroute.charging.station-profile.v1      (compacted profile + pre-snapped graph nodes)
--   2. evroute.charging.station-availability.v1 (lightweight realtime availability updates)
--
-- Pre-requisite already verified on evroute_routing:
--   routing.road_edge_profile already contains populated & indexed `is_main_component` and `component_id`.

CREATE TABLE IF NOT EXISTS routing.station_read_model (
    station_id                   UUID             PRIMARY KEY,

    -- Station profile snapshot (from station-profile.v1)
    profile_synced               BOOLEAN          NOT NULL DEFAULT false,
    name                         VARCHAR(255),
    address                      TEXT,
    status                       VARCHAR(32)      NOT NULL DEFAULT 'ACTIVE',
    timezone                     VARCHAR(50)      NOT NULL DEFAULT 'Asia/Ho_Chi_Minh',
    latitude                     DOUBLE PRECISION,
    longitude                    DOUBLE PRECISION,
    geom                         GEOMETRY(Point, 4326) GENERATED ALWAYS AS (
                                     CASE
                                         WHEN longitude IS NOT NULL AND latitude IS NOT NULL
                                         THEN ST_SetSRID(ST_MakePoint(longitude, latitude), 4326)
                                         ELSE NULL
                                     END
                                 ) STORED,
    coordinate_confidence_low    BOOLEAN          NOT NULL DEFAULT false,
    administrative_area_id       INTEGER,
    administrative_area_name     VARCHAR(150),

    -- Fast-filter capability arrays & raw schedule/price rules (evaluated locally with Clock)
    service_types                TEXT[]           NOT NULL DEFAULT '{}',
    connector_type_codes         TEXT[]           NOT NULL DEFAULT '{}',
    current_types                TEXT[]           NOT NULL DEFAULT '{}',
    maximum_power_kw             NUMERIC(8, 2),
    opening_hours_known          BOOLEAN          NOT NULL DEFAULT false,
    opening_periods_json         JSONB            NOT NULL DEFAULT '[]'::jsonb,
    services_json                JSONB            NOT NULL DEFAULT '[]'::jsonb,

    -- Pre-snapped main-component pgRouting graph nodes (updated only when coordinates change)
    car_node_id                  BIGINT           REFERENCES routing.road_node(node_id) ON DELETE SET NULL,
    car_snap_distance_m          DOUBLE PRECISION,
    motorcycle_node_id           BIGINT           REFERENCES routing.road_node(node_id) ON DELETE SET NULL,
    motorcycle_snap_distance_m   DOUBLE PRECISION,
    snapped_at                   TIMESTAMPTZ,

    -- Realtime availability (from station-availability.v1; NULL = unknown, never fabricated as 0)
    overall_availability_state   VARCHAR(32)      NOT NULL DEFAULT 'UNKNOWN',
    total_operational_ports      INTEGER,
    total_available_ports        INTEGER,
    total_operational_swap_slots INTEGER,
    total_ready_batteries        INTEGER,
    availability_observed_at     TIMESTAMPTZ,
    availability_services_json   JSONB            NOT NULL DEFAULT '[]'::jsonb,

    -- Idempotency & monotonic anti-stale guards
    last_profile_event_id        UUID,
    profile_occurred_at          TIMESTAMPTZ,
    station_updated_at           TIMESTAMPTZ,
    last_availability_event_id   UUID,
    availability_occurred_at     TIMESTAMPTZ,

    created_at                   TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    updated_at                   TIMESTAMPTZ      NOT NULL DEFAULT NOW(),

    CONSTRAINT ck_station_read_model_status
        CHECK (status IN ('ACTIVE', 'INACTIVE', 'MAINTENANCE', 'TEMPORARILY_CLOSED')),
    CONSTRAINT ck_station_read_model_availability_state
        CHECK (overall_availability_state IN ('AVAILABLE', 'FULL', 'UNAVAILABLE', 'UNKNOWN')),
    CONSTRAINT ck_station_read_model_lat
        CHECK (latitude IS NULL OR (latitude >= -90.0 AND latitude <= 90.0)),
    CONSTRAINT ck_station_read_model_lon
        CHECK (longitude IS NULL OR (longitude >= -180.0 AND longitude <= 180.0)),
    CONSTRAINT ck_station_read_model_max_power
        CHECK (maximum_power_kw IS NULL OR maximum_power_kw > 0),
    CONSTRAINT ck_station_read_model_ports
        CHECK (
            (total_operational_ports IS NULL OR total_operational_ports >= 0)
            AND (total_available_ports IS NULL OR total_available_ports >= 0)
        ),
    CONSTRAINT ck_station_read_model_swaps
        CHECK (
            (total_operational_swap_slots IS NULL OR total_operational_swap_slots >= 0)
            AND (total_ready_batteries IS NULL OR total_ready_batteries >= 0)
        )
);

CREATE INDEX IF NOT EXISTS idx_station_read_model_active_geom
    ON routing.station_read_model USING GIST (geom)
    WHERE profile_synced = true AND status = 'ACTIVE' AND geom IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_station_read_model_service_types
    ON routing.station_read_model USING GIN (service_types);

CREATE INDEX IF NOT EXISTS idx_station_read_model_connector_codes
    ON routing.station_read_model USING GIN (connector_type_codes);

CREATE INDEX IF NOT EXISTS idx_station_read_model_current_types
    ON routing.station_read_model USING GIN (current_types);

CREATE INDEX IF NOT EXISTS idx_station_read_model_car_node
    ON routing.station_read_model (car_node_id)
    WHERE profile_synced = true AND status = 'ACTIVE' AND car_node_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_station_read_model_motorcycle_node
    ON routing.station_read_model (motorcycle_node_id)
    WHERE profile_synced = true AND status = 'ACTIVE' AND motorcycle_node_id IS NOT NULL;
