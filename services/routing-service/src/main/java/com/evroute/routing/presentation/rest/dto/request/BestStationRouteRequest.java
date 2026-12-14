package com.evroute.routing.presentation.rest.dto.request;

import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu tìm và xếp hạng tuyến đường tới các trạm sạc/đổi pin tối ưu đa tiêu chí")
public record BestStationRouteRequest(
        @NotNull(message = "điểm xuất phát không được để trống")
        @Valid
        @Schema(description = "Tọa độ hiện tại của người dùng", requiredMode = Schema.RequiredMode.REQUIRED)
        GeoPointRequest origin,

        @NotNull(message = "hồ sơ phương tiện không được để trống")
        @Schema(
                description = "Hồ sơ phương tiện (`CAR`, `MOTORCYCLE`)",
                example = "CAR",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        VehicleProfileCode vehicleProfile,

        @Schema(description = "Mục tiêu tối ưu tuyến đường (`FASTEST` mặc định hoặc `SHORTEST`)", defaultValue = "FASTEST")
        RouteObjective routeObjective,

        @Min(value = 500, message = "bán kính tìm kiếm tối thiểu là 500 mét")
        @Max(value = 50000, message = "bán kính tìm kiếm tối đa là 50000 mét")
        @Schema(description = "Bán kính tìm ứng viên trạm (mét)", example = "10000", defaultValue = "10000")
        Integer searchRadiusMeters,

        @Min(value = 1, message = "maxCandidates phải >= 1")
        @Max(value = 60, message = "maxCandidates tối đa là 60")
        @Schema(description = "Số trạm ứng viên tối đa đưa vào 1-to-Many Dijkstra", example = "30", defaultValue = "30")
        Integer maxCandidates,

        @Min(value = 1, message = "limit phải >= 1")
        @Max(value = 10, message = "limit tối đa là 10")
        @Schema(description = "Số lượng trạm xếp hạng cao nhất cần trả về", example = "5", defaultValue = "5")
        Integer limit,

        @Schema(description = "Có trả kèm GeoJSON LineString cho Top trạm đề xuất hay không", defaultValue = "true")
        Boolean includeGeometry,

        @Valid
        @Schema(description = "Bộ lọc trạm ứng viên")
        StationCandidateFilterRequest filters,

        @Valid
        @Schema(description = "Tùy chọn trọng số chấm điểm đa tiêu chí")
        StationRankingPreferenceRequest ranking
) {
}
