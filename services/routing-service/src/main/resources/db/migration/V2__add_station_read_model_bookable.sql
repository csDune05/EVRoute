-- =============================================================================
-- Slice R0: Station Read Model Booking Flag (`bookable`)
-- Adds `bookable` projection column to routing.station_read_model synced from
-- charging-infrastructure-service Kafka station-profile events.
-- =============================================================================

ALTER TABLE routing.station_read_model
    ADD COLUMN IF NOT EXISTS bookable BOOLEAN NOT NULL DEFAULT false;

CREATE INDEX IF NOT EXISTS idx_station_read_model_bookable
    ON routing.station_read_model (station_id)
    WHERE profile_synced = true AND status = 'ACTIVE' AND bookable = true;
