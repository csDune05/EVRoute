package com.evroute.routing.presentation.rest.dto.response;

import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "Danh sách các trạm sạc/đổi pin nằm dọc hành lang tuyến cơ sở kèm độ lệch thực tế")
public record CorridorStationsResponse(
        VehicleProfileCode vehicleProfile,
        RouteObjective routeObjective,
        SnappedPointResponse originSnap,
        SnappedPointResponse destinationSnap,
        RouteSummaryResponse baseRouteSummary,
        GeoJsonLineStringResponse baseRouteGeometry,
        int corridorBufferMeters,
        int evaluatedCandidateCount,
        List<CorridorStationOptionResponse> stations,
        Instant generatedAt
) {
}
