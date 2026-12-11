package com.evroute.routing.domain.service;

import com.evroute.routing.common.constants.GeoConstants;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;

import java.util.List;

public class RoutingBoundingBoxCalculator {

    public BoundingBox computeEnvelope(GeoPoint first, GeoPoint second, double bufferDegrees) {
        return computeEnvelope(List.of(first, second), bufferDegrees);
    }

    public BoundingBox computeEnvelope(List<GeoPoint> points, double bufferDegrees) {
        if (points == null || points.isEmpty()) {
            throw DomainException.invalidField("points", "cần ít nhất một tọa độ để tính vùng bao tìm tuyến");
        }
        if (!Double.isFinite(bufferDegrees) || bufferDegrees <= 0) {
            throw DomainException.invalidField("bufferDegrees", "phải lớn hơn 0");
        }

        double minLon = Double.POSITIVE_INFINITY;
        double minLat = Double.POSITIVE_INFINITY;
        double maxLon = Double.NEGATIVE_INFINITY;
        double maxLat = Double.NEGATIVE_INFINITY;

        for (GeoPoint point : points) {
            minLon = Math.min(minLon, point.longitude());
            minLat = Math.min(minLat, point.latitude());
            maxLon = Math.max(maxLon, point.longitude());
            maxLat = Math.max(maxLat, point.latitude());
        }

        double bufferedMinLon = Math.max(GeoConstants.MIN_LONGITUDE, minLon - bufferDegrees);
        double bufferedMinLat = Math.max(GeoConstants.MIN_LATITUDE, minLat - bufferDegrees);
        double bufferedMaxLon = Math.min(GeoConstants.MAX_LONGITUDE, maxLon + bufferDegrees);
        double bufferedMaxLat = Math.min(GeoConstants.MAX_LATITUDE, maxLat + bufferDegrees);

        return new BoundingBox(bufferedMinLon, bufferedMinLat, bufferedMaxLon, bufferedMaxLat);
    }
}
