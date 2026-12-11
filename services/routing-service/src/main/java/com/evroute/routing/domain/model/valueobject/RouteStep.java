package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.common.error.DomainException;

public record RouteStep(
        int sequence,
        long edgeId,
        String roadName,
        String roadRef,
        double distanceMeters,
        double durationSeconds,
        boolean bridge,
        boolean tunnel
) {

    public RouteStep {
        if (sequence <= 0) {
            throw DomainException.invalidField("sequence", "phải lớn hơn 0");
        }
        if (edgeId <= 0) {
            throw DomainException.invalidField("edgeId", "phải lớn hơn 0");
        }
        if (!Double.isFinite(distanceMeters) || distanceMeters < 0) {
            throw DomainException.invalidField("distanceMeters", "phải là số không âm hợp lệ");
        }
        if (!Double.isFinite(durationSeconds) || durationSeconds < 0) {
            throw DomainException.invalidField("durationSeconds", "phải là số không âm hợp lệ");
        }
    }
}
