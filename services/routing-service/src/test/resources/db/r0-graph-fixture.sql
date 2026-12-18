-- Small deterministic graph for read-model synchronization tests only.
INSERT INTO routing.vehicle_profile (vehicle_profile_id, code, name, osm_access_tags)
VALUES (1, 'CAR', 'R0 test car', ARRAY['motorcar']),
       (2, 'MOTORCYCLE', 'R0 test motorcycle', ARRAY['motorcycle'])
ON CONFLICT (vehicle_profile_id) DO NOTHING;
INSERT INTO routing.configurations (configuration_id, tag_key, tag_value)
VALUES (2147480000, 'highway', 'r0_fixture');
INSERT INTO routing.road_node (node_id, source_node_id, geom)
VALUES (9000000000001, 9000000000001, ST_SetSRID(ST_MakePoint(105.854165, 21.028511), 4326)),
       (9000000000002, 9000000000002, ST_SetSRID(ST_MakePoint(105.855165, 21.028511), 4326));
INSERT INTO routing.road_edge (edge_id, source_edge_id, osm_way_id, from_node_id, to_node_id,
                             configuration_id, length_m, geom)
VALUES (9000000000001, 9000000000001, 9000000000001,
        9000000000001, 9000000000002, 2147480000, 104,
        ST_SetSRID(ST_MakeLine(ST_MakePoint(105.854165, 21.028511),
                             ST_MakePoint(105.855165, 21.028511)), 4326));
INSERT INTO routing.road_edge_profile (vehicle_profile_id, road_edge_id,
    forward_allowed, backward_allowed, forward_speed_kmh, backward_speed_kmh,
    component_id, is_main_component)
VALUES (1, 9000000000001, true, true, 30, 30, 1, true),
       (2, 9000000000001, true, true, 30, 30, 1, true);
