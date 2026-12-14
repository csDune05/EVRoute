package com.evroute.routing.domain.model.projection;

public record NodeRouteCost(
        long targetNodeId,
        double distanceMeters,
        double durationSeconds,
        int edgeCount
) {
}
