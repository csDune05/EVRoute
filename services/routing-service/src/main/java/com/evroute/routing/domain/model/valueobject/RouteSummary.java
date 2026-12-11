package com.evroute.routing.domain.model.valueobject;

import com.evroute.routing.common.error.DomainException;

public record RouteSummary(double distanceMeters, double durationSeconds, int edgeCount) {

    public RouteSummary {
        if (!Double.isFinite(distanceMeters) || distanceMeters < 0) {
            throw DomainException.invalidField("distanceMeters", "phải là số không âm hợp lệ");
        }
        if (!Double.isFinite(durationSeconds) || durationSeconds < 0) {
            throw DomainException.invalidField("durationSeconds", "phải là số không âm hợp lệ");
        }
        if (edgeCount < 0) {
            throw DomainException.invalidField("edgeCount", "không được nhỏ hơn 0");
        }
    }
}
