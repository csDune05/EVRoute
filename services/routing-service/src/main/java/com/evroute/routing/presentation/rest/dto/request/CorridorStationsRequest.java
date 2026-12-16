package com.evroute.routing.presentation.rest.dto.request;

import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu tìm các trạm sạc/đổi pin dọc hành lang tuyến đường giữa điểm đi và điểm đến")
public record CorridorStationsRequest(
        @NotNull(message = "điểm xuất phát không được để trống")
        @Valid
        @Schema(description = "Tọa độ điểm xuất phát", requiredMode = Schema.RequiredMode.REQUIRED)
        GeoPointRequest origin,

        @NotNull(message = "điểm đích không được để trống")
        @Valid
        @Schema(description = "Tọa độ điểm đích", requiredMode = Schema.RequiredMode.REQUIRED)
        GeoPointRequest destination,

        @NotNull(message = "hồ sơ phương tiện không được để trống")
        @Schema(description = "Hồ sơ phương tiện (`CAR`, `MOTORCYCLE`)", example = "CAR", requiredMode = Schema.RequiredMode.REQUIRED)
        VehicleProfileCode vehicleProfile,

        @Schema(description = "Mục tiêu tối ưu tuyến đường (`FASTEST` mặc định hoặc `SHORTEST`)", defaultValue = "FASTEST")
        RouteObjective routeObjective,

        @Min(value = 300, message = "corridorBufferMeters tối thiểu là 300 mét")
        @Max(value = 15000, message = "corridorBufferMeters tối đa là 15000 mét")
        @Schema(description = "Độ rộng hành lang tìm kiếm tính từ tuyến cơ sở (mét)", example = "2000", defaultValue = "2000")
        Integer corridorBufferMeters,

        @Min(value = 100, message = "maxDetourMeters tối thiểu là 100 mét")
        @Max(value = 30000, message = "maxDetourMeters tối đa là 30000 mét")
        @Schema(description = "Ngưỡng độ lệch quãng đường tối đa cho phép (mét, tùy chọn)")
        Integer maxDetourMeters,

        @Min(value = 1, message = "limit phải >= 1")
        @Max(value = 20, message = "limit tối đa là 20")
        @Schema(description = "Số lượng trạm trả về tối đa", example = "8", defaultValue = "8")
        Integer limit,

        @Schema(description = "Có trả kèm hình học GeoJSON của tuyến cơ sở hay không", defaultValue = "false")
        Boolean includeBaseRouteGeometry,

        @Valid
        @Schema(description = "Bộ lọc trạm ứng viên dọc hành lang tuyến")
        StationCandidateFilterRequest filters
) {
}
