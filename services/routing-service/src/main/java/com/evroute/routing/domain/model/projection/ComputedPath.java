package com.evroute.routing.domain.model.projection;

import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.RouteStep;
import com.evroute.routing.domain.model.valueobject.RouteSummary;

import java.util.List;
import java.util.Objects;

public record ComputedPath(
        RouteSummary summary,
        GeoLineString geometry,
        List<RouteStep> steps
) {

    public ComputedPath {
        Objects.requireNonNull(summary, "summary must not be null");
        steps = steps == null ? List.of() : List.copyOf(steps);
    }
}
