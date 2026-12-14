package com.evroute.routing.infrastructure.persistence.query;

import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.model.valueobject.GeoLineString;

import java.util.ArrayList;
import java.util.List;

public final class WktLineStringParser {

    private static final String LINESTRING_PREFIX = "LINESTRING(";
    private static final double DUPLICATE_TOLERANCE_DEGREES = 1e-9;

    private WktLineStringParser() {
    }

    public static GeoLineString parse(String wkt) {
        if (wkt == null || wkt.isBlank()) {
            return null;
        }

        List<GeoPoint> points = parseCoordinates(wkt);
        if (points.isEmpty()) {
            return null;
        }

        return new GeoLineString(points);
    }

    public static GeoLineString mergeOrderedEdges(List<String> edgeWkts) {
        if (edgeWkts == null || edgeWkts.isEmpty()) {
            return null;
        }

        List<GeoPoint> merged = new ArrayList<>();
        for (String edgeWkt : edgeWkts) {
            List<GeoPoint> edgePoints = parseCoordinates(edgeWkt);
            appendWithoutConsecutiveDuplicates(merged, edgePoints);
        }

        return merged.isEmpty() ? null : new GeoLineString(merged);
    }

    public static String toSimplifiedWkt(GeoLineString line, int maxVertices) {
        if (line == null || line.points().size() < 2) {
            return null;
        }

        List<GeoPoint> points = line.points();
        int step = (maxVertices > 2 && points.size() > maxVertices)
                ? Math.max(1, points.size() / maxVertices)
                : 1;

        StringBuilder sb = new StringBuilder(LINESTRING_PREFIX);
        for (int i = 0; i < points.size(); i += step) {
            if (i > 0) {
                sb.append(',');
            }
            GeoPoint p = points.get(i);
            sb.append(p.longitude()).append(' ').append(p.latitude());
        }

        if ((points.size() - 1) % step != 0) {
            GeoPoint last = points.getLast();
            sb.append(',').append(last.longitude()).append(' ').append(last.latitude());
        }

        return sb.append(')').toString();
    }

    private static List<GeoPoint> parseCoordinates(String wkt) {
        if (wkt == null) {
            return List.of();
        }

        String trimmed = wkt.trim();
        if (!trimmed.startsWith(LINESTRING_PREFIX) || !trimmed.endsWith(")")) {
            return List.of();
        }

        String body = trimmed.substring(LINESTRING_PREFIX.length(), trimmed.length() - 1).trim();
        if (body.isEmpty()) {
            return List.of();
        }

        String[] pairs = body.split(",");
        List<GeoPoint> points = new ArrayList<>(pairs.length);

        for (String pair : pairs) {
            String[] coords = pair.trim().split("\\s+");
            if (coords.length >= 2) {
                double longitude = Double.parseDouble(coords[0]);
                double latitude = Double.parseDouble(coords[1]);
                points.add(new GeoPoint(latitude, longitude));
            }
        }

        return points;
    }

    private static void appendWithoutConsecutiveDuplicates(List<GeoPoint> target, List<GeoPoint> additions) {
        for (GeoPoint point : additions) {
            if (target.isEmpty() || !isSamePosition(target.getLast(), point)) {
                target.add(point);
            }
        }
    }

    private static boolean isSamePosition(GeoPoint first, GeoPoint second) {
        return Math.abs(first.latitude() - second.latitude()) <= DUPLICATE_TOLERANCE_DEGREES
                && Math.abs(first.longitude() - second.longitude()) <= DUPLICATE_TOLERANCE_DEGREES;
    }
}
