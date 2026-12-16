package com.evroute.routing.presentation.rest.dto.request;

import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

@Schema(description = "Yêu cầu lập kế hoạch hành trình EV có tính pin và điểm dừng sạc dọc tuyến")
public record EvTripPlanRequest(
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

        @NotNull(message = "thông số năng lượng xe không được để trống")
        @Valid
        @Schema(description = "Thông số pin và tiêu hao năng lượng", requiredMode = Schema.RequiredMode.REQUIRED)
        VehicleEnergyProfileRequest vehicleEnergy,

        @Min(value = 500, message = "corridorBufferMeters tối thiểu là 500 mét")
        @Max(value = 15000, message = "corridorBufferMeters tối đa là 15000 mét")
        @Schema(description = "Độ rộng hành lang tìm trạm dọc tuyến (mét)", example = "3000", defaultValue = "3000")
        Integer corridorBufferMeters,

        @Min(value = 1, message = "maxStops phải >= 1")
        @Max(value = 5, message = "maxStops tối đa là 5")
        @Schema(description = "Số điểm dừng sạc tối đa cho phép", example = "3", defaultValue = "3")
        Integer maxStops,

        @Schema(description = "Có trả kèm hình học GeoJSON cho từng chặng hay không", defaultValue = "true")
        Boolean includeGeometry,

        @Valid
        @Schema(description = "Bộ lọc trạm ứng viên dọc hành lang tuyến")
        StationCandidateFilterRequest stationFilters,

        @Valid
        @Schema(description = "Tùy chọn trọng số chấm điểm khi chọn trạm dừng sạc")
        StationRankingPreferenceRequest ranking,

        @Size(max = 5, message = "viaStationIds tối đa 5 trạm trung gian")
        @Schema(description = "Danh sách UUID các trạm trung gian muốn chủ động đi qua theo đúng thứ tự (tùy chọn)")
        List<UUID> viaStationIds
) {
}
