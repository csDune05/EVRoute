-- Fail closed when a legacy schema was baselined without the required catalog.
DO $$
DECLARE
    required_table text;
BEGIN
    FOREACH required_table IN ARRAY ARRAY[
        'administrative_areas', 'connector_types', 'data_sources', 'operators', 'stations',
        'station_services', 'charging_capabilities', 'swap_capabilities', 'service_prices',
        'station_opening_periods', 'outbox_events'
    ] LOOP
        IF to_regclass('public.' || required_table) IS NULL THEN
            RAISE EXCEPTION 'Incomplete charging baseline: missing table %', required_table;
        END IF;
    END LOOP;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'stations'
          AND column_name = 'bookable' AND data_type = 'boolean' AND is_nullable = 'NO')
       OR NOT EXISTS (SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'stations'
          AND column_name = 'geom' AND is_generated = 'ALWAYS')
       OR to_regclass('public.idx_stations_bookable') IS NULL
       OR to_regclass('public.idx_station_geom_gist') IS NULL THEN
        RAISE EXCEPTION 'Incomplete charging baseline: verify bookable, generated geom and indexes';
    END IF;
END;
$$;
