-- The graph rows are imported separately; these schema prerequisites are mandatory.
DO $$
DECLARE
    required_table text;
BEGIN
    FOREACH required_table IN ARRAY ARRAY[
        'vehicle_profile', 'configurations', 'configuration_profile',
        'road_node', 'road_edge', 'road_edge_profile', 'station_read_model'
    ] LOOP
        IF to_regclass('routing.' || required_table) IS NULL THEN
            RAISE EXCEPTION 'Incomplete routing baseline: missing table %', required_table;
        END IF;
    END LOOP;

    IF NOT EXISTS (SELECT 1 FROM pg_extension WHERE extname = 'pgrouting')
       OR NOT EXISTS (SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'routing' AND table_name = 'road_edge_profile'
          AND column_name = 'is_main_component' AND data_type = 'boolean' AND is_nullable = 'NO')
       OR NOT EXISTS (SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'routing' AND table_name = 'station_read_model'
          AND column_name = 'bookable' AND data_type = 'boolean' AND is_nullable = 'NO')
       OR to_regclass('routing.idx_station_read_model_bookable') IS NULL THEN
        RAISE EXCEPTION 'Incomplete routing baseline: verify extensions, main component and bookable';
    END IF;
END;
$$;
