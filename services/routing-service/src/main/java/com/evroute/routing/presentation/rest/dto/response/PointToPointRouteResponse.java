package com.evroute.routing.presentation.rest.dto.response;

import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(description = "Kết quả định tuyến điểm-tới-điểm")
public record PointToPointRouteResponse(
        @Schema(description = "Hồ sơ phương tiện đã sử dụng", example = "CAR")
        VehicleProfileCode vehicleProfile,
        @Schema(description = "Mục tiêu tối ưu tuyến đã sử dụng", example = "FASTEST")
        RouteObjective objective,
        @Schema(description = "Thông tin snap điểm xuất phát")
        SnappedPointResponse originSnap,
        @Schema(description = "Thông tin snap điểm đích")
        SnappedPointResponse destinationSnap,
        @Schema(description = "Tổng quan chiều dài, ETA và số đoạn đường")
        RouteSummaryResponse summary,
        @Schema(description = "Hình học tuyến đường GeoJSON LineString (null nếu includeGeometry = false)")
        GeoJsonLineStringResponse geometry,
        @Schema(description = "Danh sách chi tiết từng đoạn đường (rỗng nếu includeSteps = false)")
        List<RouteStepResponse> steps,
        @Schema(description = "Thời điểm tính tuyến (UTC)", example = "2026-12-11T10:15:30Z")
        Instant generatedAt
) {
}
