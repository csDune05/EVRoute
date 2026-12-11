package com.evroute.routing.presentation.rest.dto.request;

import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Yêu cầu tính tuyến đường điểm-tới-điểm trên mạng đường thực tế")
public record PointToPointRouteRequest(
        @NotNull(message = "điểm xuất phát không được để trống")
        @Valid
        @Schema(description = "Tọa độ điểm xuất phát", requiredMode = Schema.RequiredMode.REQUIRED)
        GeoPointRequest origin,

        @NotNull(message = "điểm đích không được để trống")
        @Valid
        @Schema(description = "Tọa độ điểm đích", requiredMode = Schema.RequiredMode.REQUIRED)
        GeoPointRequest destination,

        @NotNull(message = "hồ sơ phương tiện không được để trống")
        @Schema(
                description = "Hồ sơ phương tiện (`CAR`, `MOTORCYCLE`)",
                example = "CAR",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        VehicleProfileCode vehicleProfile,

        @Schema(
                description = "Mục tiêu tối ưu tuyến đường (`FASTEST` mặc định hoặc `SHORTEST`)",
                example = "FASTEST",
                defaultValue = "FASTEST"
        )
        RouteObjective objective,

        @Schema(description = "Có trả kèm hình học GeoJSON LineString hay không", defaultValue = "true")
        Boolean includeGeometry,

        @Schema(description = "Có trả chi tiết từng đoạn đường (steps) hay không", defaultValue = "false")
        Boolean includeSteps
) {
}
