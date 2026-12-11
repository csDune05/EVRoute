package com.evroute.charging.presentation.rest.dto.request;

import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

@Schema(description = "Một dịch vụ hạ tầng sạc hoặc đổi pin tại trạm.")
public record StationServiceWriteRequest(
        @NotNull(message = "operatorId không được để trống")
        @Schema(description = "UUID nhà vận hành từ GET /api/v1/operators.")
        UUID operatorId,

        @NotNull(message = "serviceType không được để trống")
        @Schema(description = "Loại dịch vụ: CAR_CHARGING, MOTORBIKE_CHARGING, BATTERY_SWAP.",
                example = "CAR_CHARGING")
        StationServiceType serviceType,

        @Schema(description = "Trạng thái dịch vụ (mặc định OPERATIONAL).", example = "OPERATIONAL")
        StationServiceStatus status,

        @Schema(description = "Danh sách năng lực sạc (chỉ áp dụng cho dịch vụ sạc điện).")
        List<@Valid ChargingCapabilityWriteRequest> chargingCapabilities,

        @Schema(description = "Danh sách năng lực đổi pin (chỉ áp dụng cho BATTERY_SWAP).")
        List<@Valid SwapCapabilityWriteRequest> swapCapabilities,

        @Schema(description = "Bảng giá tham khảo của dịch vụ.")
        List<@Valid ServicePriceWriteRequest> prices
) {
}
