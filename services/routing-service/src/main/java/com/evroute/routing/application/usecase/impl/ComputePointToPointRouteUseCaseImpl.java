package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.application.dto.ComputePointToPointRouteCommand;
import com.evroute.routing.application.usecase.ComputePointToPointRouteUseCase;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.BoundingBox;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.error.RouteErrorCode;
import com.evroute.routing.domain.model.entity.PointToPointRoute;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.domain.model.projection.ComputedPath;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.RoutingGraphConfig;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.domain.port.out.RoadGraphPort;
import com.evroute.routing.domain.port.out.VehicleProfileQueryPort;
import com.evroute.routing.domain.service.RoutingBoundingBoxCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ComputePointToPointRouteUseCaseImpl implements ComputePointToPointRouteUseCase {

    private final VehicleProfileQueryPort vehicleProfileQueryPort;
    private final RoadGraphPort roadGraphPort;
    private final RoutingBoundingBoxCalculator boundingBoxCalculator;
    private final RoutingGraphConfig graphConfig;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public PointToPointRoute execute(ComputePointToPointRouteCommand command) {
        VehicleProfile profile = vehicleProfileQueryPort.findActiveByCode(command.vehicleProfile())
                .orElseThrow(() -> new DomainException(
                        RouteErrorCode.ROUTE_NOT_FOUND,
                        "Hồ sơ phương tiện " + command.vehicleProfile() + " hiện không hoạt động."
                ));

        SnappedPoint originSnap = snapOrThrow(command.origin(), profile.id(), "điểm xuất phát");
        SnappedPoint destinationSnap = snapOrThrow(command.destination(), profile.id(), "điểm đích");
        Instant generatedAt = Instant.now(clock);

        if (originSnap.nodeId() == destinationSnap.nodeId()) {
            return buildZeroDistanceRoute(command, originSnap, destinationSnap, generatedAt);
        }

        ComputedPath path = computeWithTwoTierBoundingBox(command, profile.id(), originSnap, destinationSnap)
                .orElseThrow(() -> new DomainException(RouteErrorCode.ROUTE_NOT_FOUND));

        return new PointToPointRoute(
                command.vehicleProfile(),
                command.objective(),
                originSnap,
                destinationSnap,
                path.summary(),
                path.geometry(),
                path.steps(),
                generatedAt
        );
    }

    private SnappedPoint snapOrThrow(GeoPoint point, short vehicleProfileId, String label) {
        return roadGraphPort.snapToMainComponent(point, vehicleProfileId, graphConfig.snapMaxDistanceMeters())
                .orElseThrow(() -> new DomainException(
                        RouteErrorCode.ROUTE_NOT_FOUND,
                        "Không tìm thấy đoạn đường phù hợp gần " + label + " trong phạm vi phủ sóng."
                ));
    }

    private Optional<ComputedPath> computeWithTwoTierBoundingBox(
            ComputePointToPointRouteCommand command,
            short vehicleProfileId,
            SnappedPoint originSnap,
            SnappedPoint destinationSnap
    ) {
        BoundingBox initialBounds = boundingBoxCalculator.computeEnvelope(
                originSnap.snappedLocation(),
                destinationSnap.snappedLocation(),
                graphConfig.bboxInitialBufferDegrees()
        );

        Optional<ComputedPath> initialResult = roadGraphPort.findShortestPath(
                vehicleProfileId,
                originSnap.nodeId(),
                destinationSnap.nodeId(),
                command.objective(),
                initialBounds,
                command.includeGeometry(),
                command.includeSteps()
        );
        if (initialResult.isPresent()) {
            return initialResult;
        }

        BoundingBox fallbackBounds = boundingBoxCalculator.computeEnvelope(
                originSnap.snappedLocation(),
                destinationSnap.snappedLocation(),
                graphConfig.bboxFallbackBufferDegrees()
        );

        return roadGraphPort.findShortestPath(
                vehicleProfileId,
                originSnap.nodeId(),
                destinationSnap.nodeId(),
                command.objective(),
                fallbackBounds,
                command.includeGeometry(),
                command.includeSteps()
        );
    }

    private PointToPointRoute buildZeroDistanceRoute(
            ComputePointToPointRouteCommand command,
            SnappedPoint originSnap,
            SnappedPoint destinationSnap,
            Instant generatedAt
    ) {
        GeoLineString geometry = command.includeGeometry()
                ? new GeoLineString(List.of(originSnap.snappedLocation(), destinationSnap.snappedLocation()))
                : null;

        return new PointToPointRoute(
                command.vehicleProfile(),
                command.objective(),
                originSnap,
                destinationSnap,
                new RouteSummary(0.0, 0.0, 0),
                geometry,
                List.of(),
                generatedAt
        );
    }
}
