package com.evroute.routing.infrastructure.persistence.query;

import com.evroute.routing.common.constants.GeoConstants;
import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.model.projection.ComputedPath;
import com.evroute.routing.domain.model.projection.NodeRouteCost;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.RouteStep;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Repository
@RequiredArgsConstructor
public class PgRoutingRoadGraphQuery {

    private static final String SNAP_MAIN_COMPONENT_SQL = """
            WITH nearest_edges AS (
                SELECT e.edge_id, e.from_node_id, e.to_node_id
                FROM routing.road_edge e
                WHERE EXISTS (
                    SELECT 1
                    FROM routing.road_edge_profile ep
                    WHERE ep.road_edge_id = e.edge_id
                      AND ep.vehicle_profile_id = :vehicleProfileId
                      AND (ep.forward_allowed OR ep.backward_allowed)
                      AND ep.is_main_component = true
                )
                ORDER BY e.geom <-> ST_SetSRID(ST_MakePoint(:lon, :lat), :srid)
                LIMIT 10
            ),
            candidate_nodes AS (
                SELECT DISTINCT node_id
                FROM (
                    SELECT from_node_id AS node_id FROM nearest_edges
                    UNION ALL
                    SELECT to_node_id AS node_id FROM nearest_edges
                ) endpoints
            )
            SELECT
                n.node_id,
                n.lat,
                n.lon,
                ST_Distance(
                    n.geom::geography,
                    ST_SetSRID(ST_MakePoint(:lon, :lat), :srid)::geography
                ) AS snap_distance_m
            FROM candidate_nodes cn
            JOIN routing.road_node n ON n.node_id = cn.node_id
            WHERE ST_Distance(
                n.geom::geography,
                ST_SetSRID(ST_MakePoint(:lon, :lat), :srid)::geography
            ) <= :maxSnapDistanceMeters
            ORDER BY snap_distance_m ASC
            LIMIT 1
            """;

    private static final String FASTEST_SUBGRAPH_TEMPLATE = """
            SELECT e.edge_id AS id,
                   e.from_node_id AS source,
                   e.to_node_id AS target,
                   CASE WHEN ep.forward_allowed
                        THEN (e.length_m / (ep.forward_speed_kmh::double precision / 3.6)) * ep.cost_multiplier::double precision
                        ELSE -1.0 END AS cost,
                   CASE WHEN ep.backward_allowed
                        THEN (e.length_m / (ep.backward_speed_kmh::double precision / 3.6)) * ep.cost_multiplier::double precision
                        ELSE -1.0 END AS reverse_cost
            FROM routing.road_edge e
            JOIN routing.road_edge_profile ep ON ep.road_edge_id = e.edge_id
            WHERE ep.vehicle_profile_id = %s
              AND (ep.forward_allowed OR ep.backward_allowed)
              AND ep.is_main_component = true
              AND e.geom && ST_MakeEnvelope(%s, %s, %s, %s, %s)
            """;

    private static final String SHORTEST_SUBGRAPH_TEMPLATE = """
            SELECT e.edge_id AS id,
                   e.from_node_id AS source,
                   e.to_node_id AS target,
                   CASE WHEN ep.forward_allowed THEN e.length_m ELSE -1.0 END AS cost,
                   CASE WHEN ep.backward_allowed THEN e.length_m ELSE -1.0 END AS reverse_cost
            FROM routing.road_edge e
            JOIN routing.road_edge_profile ep ON ep.road_edge_id = e.edge_id
            WHERE ep.vehicle_profile_id = %s
              AND (ep.forward_allowed OR ep.backward_allowed)
              AND ep.is_main_component = true
              AND e.geom && ST_MakeEnvelope(%s, %s, %s, %s, %s)
            """;

    private static final String ROUTE_SUMMARY_SQL = """
            WITH route_edges AS (
                SELECT
                    r.path_seq,
                    e.length_m,
                    CASE
                        WHEN r.node = e.from_node_id THEN e.length_m / (ep.forward_speed_kmh::double precision / 3.6)
                        ELSE e.length_m / (ep.backward_speed_kmh::double precision / 3.6)
                    END AS duration_s,
                    CASE
                        WHEN r.node = e.from_node_id THEN e.geom
                        ELSE ST_Reverse(e.geom)
                    END AS oriented_geom
                FROM pgr_bdDijkstra(
                    format(:subgraphTemplate, :vehicleProfileId, :minLon, :minLat, :maxLon, :maxLat, :srid),
                    CAST(:startNodeId AS bigint),
                    CAST(:endNodeId AS bigint),
                    true
                ) r
                JOIN routing.road_edge e ON e.edge_id = r.edge
                JOIN routing.road_edge_profile ep
                  ON ep.road_edge_id = e.edge_id
                 AND ep.vehicle_profile_id = :vehicleProfileId
                WHERE r.edge > 0
            )
            SELECT
                COUNT(*)::integer AS edge_count,
                COALESCE(SUM(length_m), 0.0)::double precision AS total_distance_m,
                COALESCE(SUM(duration_s), 0.0)::double precision AS total_duration_s,
                CASE
                    WHEN :includeGeometry AND COUNT(*) > 0
                    THEN ST_AsText(ST_RemoveRepeatedPoints(ST_MakeLine(oriented_geom ORDER BY path_seq)))
                    ELSE NULL
                END AS route_wkt
            FROM route_edges
            """;

    private static final String ROUTE_STEPS_SQL = """
            SELECT
                ROW_NUMBER() OVER (ORDER BY r.path_seq ASC)::integer AS step_seq,
                e.edge_id,
                e.name,
                e.ref,
                e.length_m,
                CASE
                    WHEN r.node = e.from_node_id THEN e.length_m / (ep.forward_speed_kmh::double precision / 3.6)
                    ELSE e.length_m / (ep.backward_speed_kmh::double precision / 3.6)
                END AS duration_s,
                e.is_bridge,
                e.is_tunnel,
                CASE
                    WHEN :includeGeometry
                    THEN ST_AsText(CASE WHEN r.node = e.from_node_id THEN e.geom ELSE ST_Reverse(e.geom) END)
                    ELSE NULL
                END AS edge_wkt
            FROM pgr_bdDijkstra(
                format(:subgraphTemplate, :vehicleProfileId, :minLon, :minLat, :maxLon, :maxLat, :srid),
                CAST(:startNodeId AS bigint),
                CAST(:endNodeId AS bigint),
                true
            ) r
            JOIN routing.road_edge e ON e.edge_id = r.edge
            JOIN routing.road_edge_profile ep
              ON ep.road_edge_id = e.edge_id
             AND ep.vehicle_profile_id = :vehicleProfileId
            WHERE r.edge > 0
            ORDER BY r.path_seq ASC
            """;

    private static final String ONE_TO_MANY_COSTS_SQL = """
            SELECT
                r.end_vid AS target_node_id,
                COUNT(*)::integer AS edge_count,
                COALESCE(SUM(e.length_m), 0.0)::double precision AS total_distance_m,
                COALESCE(SUM(
                    CASE
                        WHEN r.node = e.from_node_id THEN e.length_m / (ep.forward_speed_kmh::double precision / 3.6)
                        ELSE e.length_m / (ep.backward_speed_kmh::double precision / 3.6)
                    END
                ), 0.0)::double precision AS total_duration_s
            FROM pgr_dijkstra(
                format(:subgraphTemplate, :vehicleProfileId, :minLon, :minLat, :maxLon, :maxLat, :srid),
                CAST(:startNodeId AS bigint),
                ARRAY(SELECT jsonb_array_elements_text(CAST(:targetNodeIdsJson AS jsonb))::bigint),
                true
            ) r
            JOIN routing.road_edge e ON e.edge_id = r.edge
            JOIN routing.road_edge_profile ep
              ON ep.road_edge_id = e.edge_id
             AND ep.vehicle_profile_id = :vehicleProfileId
            WHERE r.edge > 0
            GROUP BY r.end_vid
            """;

    private static final String MANY_TO_ONE_COSTS_SQL = """
            SELECT
                r.start_vid AS source_node_id,
                COUNT(*)::integer AS edge_count,
                COALESCE(SUM(e.length_m), 0.0)::double precision AS total_distance_m,
                COALESCE(SUM(
                    CASE
                        WHEN r.node = e.from_node_id THEN e.length_m / (ep.forward_speed_kmh::double precision / 3.6)
                        ELSE e.length_m / (ep.backward_speed_kmh::double precision / 3.6)
                    END
                ), 0.0)::double precision AS total_duration_s
            FROM pgr_dijkstra(
                format(:subgraphTemplate, :vehicleProfileId, :minLon, :minLat, :maxLon, :maxLat, :srid),
                ARRAY(SELECT jsonb_array_elements_text(CAST(:sourceNodeIdsJson AS jsonb))::bigint),
                CAST(:endNodeId AS bigint),
                true
            ) r
            JOIN routing.road_edge e ON e.edge_id = r.edge
            JOIN routing.road_edge_profile ep
              ON ep.road_edge_id = e.edge_id
             AND ep.vehicle_profile_id = :vehicleProfileId
            WHERE r.edge > 0
            GROUP BY r.start_vid
            """;

    private static final String ONE_TO_MANY_GEOMETRIES_SQL = """
            WITH route_edges AS (
                SELECT
                    r.end_vid AS target_node_id,
                    r.path_seq,
                    CASE
                        WHEN r.node = e.from_node_id THEN e.geom
                        ELSE ST_Reverse(e.geom)
                    END AS oriented_geom
                FROM pgr_dijkstra(
                    format(:subgraphTemplate, :vehicleProfileId, :minLon, :minLat, :maxLon, :maxLat, :srid),
                    CAST(:startNodeId AS bigint),
                    ARRAY(SELECT jsonb_array_elements_text(CAST(:targetNodeIdsJson AS jsonb))::bigint),
                    true
                ) r
                JOIN routing.road_edge e ON e.edge_id = r.edge
                WHERE r.edge > 0
            )
            SELECT
                target_node_id,
                ST_AsText(ST_RemoveRepeatedPoints(ST_MakeLine(oriented_geom ORDER BY path_seq))) AS route_wkt
            FROM route_edges
            GROUP BY target_node_id
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public Optional<SnappedPoint> snapToMainComponent(
            GeoPoint point,
            short vehicleProfileId,
            double maxSnapDistanceMeters
    ) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("lon", point.longitude())
                .addValue("lat", point.latitude())
                .addValue("srid", GeoConstants.SRID_WGS84)
                .addValue("vehicleProfileId", vehicleProfileId)
                .addValue("maxSnapDistanceMeters", maxSnapDistanceMeters);

        List<SnappedPoint> rows = jdbcTemplate.query(
                SNAP_MAIN_COMPONENT_SQL,
                params,
                (rs, rowNum) -> new SnappedPoint(
                        point,
                        new GeoPoint(rs.getDouble("lat"), rs.getDouble("lon")),
                        rs.getLong("node_id"),
                        rs.getDouble("snap_distance_m")
                )
        );

        return rows.stream().findFirst();
    }

    public Optional<ComputedPath> findShortestPath(
            short vehicleProfileId,
            long startNodeId,
            long endNodeId,
            RouteObjective objective,
            BoundingBox searchBounds,
            boolean includeGeometry,
            boolean includeSteps
    ) {
        MapSqlParameterSource params = buildRouteParams(
                vehicleProfileId,
                startNodeId,
                endNodeId,
                objective,
                searchBounds,
                includeGeometry
        );

        if (includeSteps) {
            return queryWithSteps(params, includeGeometry);
        }

        return querySummaryOnly(params, includeGeometry);
    }

    public Map<Long, NodeRouteCost> computeOneToManyCosts(
            short vehicleProfileId,
            long startNodeId,
            Set<Long> targetNodeIds,
            RouteObjective objective,
            BoundingBox searchBounds
    ) {
        if (targetNodeIds == null || targetNodeIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, NodeRouteCost> results = new HashMap<>();
        List<Long> remoteTargets = new ArrayList<>(targetNodeIds.size());
        for (Long targetNodeId : targetNodeIds) {
            if (targetNodeId == null) {
                continue;
            }
            if (targetNodeId == startNodeId) {
                results.put(startNodeId, new NodeRouteCost(startNodeId, 0.0, 0.0, 0));
            } else {
                remoteTargets.add(targetNodeId);
            }
        }
        if (remoteTargets.isEmpty()) {
            return results;
        }

        MapSqlParameterSource params = buildOneToManyParams(
                vehicleProfileId,
                startNodeId,
                remoteTargets,
                objective,
                searchBounds
        );

        jdbcTemplate.query(ONE_TO_MANY_COSTS_SQL, params, rs -> {
            long targetNodeId = rs.getLong("target_node_id");
            results.put(targetNodeId, new NodeRouteCost(
                    targetNodeId,
                    rs.getDouble("total_distance_m"),
                    rs.getDouble("total_duration_s"),
                    rs.getInt("edge_count")
            ));
        });

        return results;
    }

    public Map<Long, NodeRouteCost> computeManyToOneCosts(
            short vehicleProfileId,
            Set<Long> sourceNodeIds,
            long endNodeId,
            RouteObjective objective,
            BoundingBox searchBounds
    ) {
        if (sourceNodeIds == null || sourceNodeIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, NodeRouteCost> results = new HashMap<>();
        List<Long> remoteSources = new ArrayList<>(sourceNodeIds.size());

        for (Long sourceNodeId : sourceNodeIds) {
            if (sourceNodeId == null) {
                continue;
            }
            if (sourceNodeId == endNodeId) {
                results.put(endNodeId, new NodeRouteCost(endNodeId, 0.0, 0.0, 0));
            } else {
                remoteSources.add(sourceNodeId);
            }
        }

        if (remoteSources.isEmpty()) {
            return results;
        }

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("subgraphTemplate", resolveSubgraphTemplate(objective))
                .addValue("vehicleProfileId", vehicleProfileId)
                .addValue("minLon", searchBounds.minLongitude())
                .addValue("minLat", searchBounds.minLatitude())
                .addValue("maxLon", searchBounds.maxLongitude())
                .addValue("maxLat", searchBounds.maxLatitude())
                .addValue("srid", GeoConstants.SRID_WGS84)
                .addValue("sourceNodeIdsJson", objectMapper.writeValueAsString(remoteSources))
                .addValue("endNodeId", endNodeId);

        jdbcTemplate.query(MANY_TO_ONE_COSTS_SQL, params, rs -> {
            long sourceNodeId = rs.getLong("source_node_id");
            results.put(sourceNodeId, new NodeRouteCost(
                    sourceNodeId,
                    rs.getDouble("total_distance_m"),
                    rs.getDouble("total_duration_s"),
                    rs.getInt("edge_count")
            ));
        });

        return results;
    }

    public Map<Long, GeoLineString> computeOneToManyGeometries(
            short vehicleProfileId,
            long startNodeId,
            Set<Long> targetNodeIds,
            RouteObjective objective,
            BoundingBox searchBounds
    ) {
        if (targetNodeIds == null || targetNodeIds.isEmpty()) {
            return Map.of();
        }

        List<Long> remoteTargets = targetNodeIds.stream()
                .filter(id -> id != null && id != startNodeId)
                .toList();
        if (remoteTargets.isEmpty()) {
            return Map.of();
        }

        MapSqlParameterSource params = buildOneToManyParams(
                vehicleProfileId,
                startNodeId,
                remoteTargets,
                objective,
                searchBounds
        );

        Map<Long, GeoLineString> geometries = new HashMap<>();
        jdbcTemplate.query(ONE_TO_MANY_GEOMETRIES_SQL, params, rs -> {
            long targetNodeId = rs.getLong("target_node_id");
            GeoLineString geometry = WktLineStringParser.parse(rs.getString("route_wkt"));
            if (geometry != null) {
                geometries.put(targetNodeId, geometry);
            }
        });

        return geometries;
    }

    private Optional<ComputedPath> querySummaryOnly(MapSqlParameterSource params, boolean includeGeometry) {
        List<SummaryRow> rows = jdbcTemplate.query(
                ROUTE_SUMMARY_SQL,
                params,
                (rs, rowNum) -> new SummaryRow(
                        rs.getInt("edge_count"),
                        rs.getDouble("total_distance_m"),
                        rs.getDouble("total_duration_s"),
                        rs.getString("route_wkt")
                )
        );
        if (rows.isEmpty() || rows.getFirst().edgeCount() == 0) {
            return Optional.empty();
        }

        SummaryRow row = rows.getFirst();
        RouteSummary summary = new RouteSummary(row.totalDistanceMeters(), row.totalDurationSeconds(), row.edgeCount());
        GeoLineString geometry = includeGeometry ? WktLineStringParser.parse(row.routeWkt()) : null;

        return Optional.of(new ComputedPath(summary, geometry, List.of()));
    }

    private Optional<ComputedPath> queryWithSteps(MapSqlParameterSource params, boolean includeGeometry) {
        List<StepRow> rows = jdbcTemplate.query(
                ROUTE_STEPS_SQL,
                params,
                (rs, rowNum) -> new StepRow(
                        rs.getInt("step_seq"),
                        rs.getLong("edge_id"),
                        rs.getString("name"),
                        rs.getString("ref"),
                        rs.getDouble("length_m"),
                        rs.getDouble("duration_s"),
                        rs.getBoolean("is_bridge"),
                        rs.getBoolean("is_tunnel"),
                        rs.getString("edge_wkt")
                )
        );
        if (rows.isEmpty()) {
            return Optional.empty();
        }

        double totalDistance = 0.0;
        double totalDuration = 0.0;
        List<RouteStep> steps = new ArrayList<>(rows.size());
        List<String> edgeWkts = includeGeometry ? new ArrayList<>(rows.size()) : List.of();

        for (StepRow row : rows) {
            totalDistance += row.distanceMeters();
            totalDuration += row.durationSeconds();
            steps.add(new RouteStep(
                    row.sequence(),
                    row.edgeId(),
                    row.roadName(),
                    row.roadRef(),
                    row.distanceMeters(),
                    row.durationSeconds(),
                    row.bridge(),
                    row.tunnel()
            ));
            if (includeGeometry && row.edgeWkt() != null) {
                edgeWkts.add(row.edgeWkt());
            }
        }

        RouteSummary summary = new RouteSummary(totalDistance, totalDuration, steps.size());
        GeoLineString geometry = includeGeometry ? WktLineStringParser.mergeOrderedEdges(edgeWkts) : null;

        return Optional.of(new ComputedPath(summary, geometry, steps));
    }

    private MapSqlParameterSource buildOneToManyParams(
            short vehicleProfileId,
            long startNodeId,
            List<Long> targetNodeIds,
            RouteObjective objective,
            BoundingBox searchBounds
    ) {
        return new MapSqlParameterSource()
                .addValue("subgraphTemplate", resolveSubgraphTemplate(objective))
                .addValue("vehicleProfileId", vehicleProfileId)
                .addValue("minLon", searchBounds.minLongitude())
                .addValue("minLat", searchBounds.minLatitude())
                .addValue("maxLon", searchBounds.maxLongitude())
                .addValue("maxLat", searchBounds.maxLatitude())
                .addValue("srid", GeoConstants.SRID_WGS84)
                .addValue("startNodeId", startNodeId)
                .addValue("targetNodeIdsJson", objectMapper.writeValueAsString(targetNodeIds));
    }

    private static MapSqlParameterSource buildRouteParams(
            short vehicleProfileId,
            long startNodeId,
            long endNodeId,
            RouteObjective objective,
            BoundingBox searchBounds,
            boolean includeGeometry
    ) {
        return new MapSqlParameterSource()
                .addValue("subgraphTemplate", resolveSubgraphTemplate(objective))
                .addValue("vehicleProfileId", vehicleProfileId)
                .addValue("minLon", searchBounds.minLongitude())
                .addValue("minLat", searchBounds.minLatitude())
                .addValue("maxLon", searchBounds.maxLongitude())
                .addValue("maxLat", searchBounds.maxLatitude())
                .addValue("srid", GeoConstants.SRID_WGS84)
                .addValue("startNodeId", startNodeId)
                .addValue("endNodeId", endNodeId)
                .addValue("includeGeometry", includeGeometry);
    }

    private static String resolveSubgraphTemplate(RouteObjective objective) {
        return switch (objective) {
            case FASTEST -> FASTEST_SUBGRAPH_TEMPLATE;
            case SHORTEST -> SHORTEST_SUBGRAPH_TEMPLATE;
        };
    }

    private record SummaryRow(
            int edgeCount,
            double totalDistanceMeters,
            double totalDurationSeconds,
            String routeWkt
    ) {
    }

    private record StepRow(
            int sequence,
            long edgeId,
            String roadName,
            String roadRef,
            double distanceMeters,
            double durationSeconds,
            boolean bridge,
            boolean tunnel,
            String edgeWkt
    ) {
    }
}
