package com.evroute.routing.presentation.rest.dto.response;

import com.evroute.routing.domain.enums.VehicleProfileCode;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Hồ sơ phương tiện hỗ trợ định tuyến trên đồ thị đường")
public record VehicleProfileResponse(
        @Schema(description = "Mã định danh hồ sơ phương tiện", example = "1")
        int id,
        @Schema(description = "Mã chuẩn hồ sơ phương tiện", example = "CAR")
        VehicleProfileCode code,
        @Schema(description = "Tên hiển thị của hồ sơ phương tiện", example = "Ô tô")
        String name,
        @Schema(description = "Hồ sơ phương tiện có đang hoạt động hay không", example = "true")
        boolean active
) {
}
