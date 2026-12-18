package com.evroute.routing.presentation.rest.dto.request;

import com.evroute.routing.domain.enums.ChargingCurrentType;
import com.evroute.routing.domain.enums.ServicePriceType;
import com.evroute.routing.domain.enums.StationServiceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

@Schema(description = "Bộ lọc ứng viên trạm áp dụng trên Read-Model cục bộ")
public record StationCandidateFilterRequest(
        @Schema(description = "Lọc theo loại dịch vụ trạm (`CAR_CHARGING`, `MOTORBIKE_CHARGING`, `BATTERY_SWAP`)")
        List<StationServiceType> serviceTypes,

        @Size(max = 30, message = "tối đa 30 mã đầu nối")
        @Schema(description = "Lọc theo mã đầu nối (ví dụ `CCS2`, `TYPE2`)")
        List<String> connectorTypeCodes,

        @Schema(description = "Lọc theo dòng điện (`AC`, `DC`, `UNKNOWN`)")
        List<ChargingCurrentType> currentTypes,

        @DecimalMin(value = "0.01", message = "công suất tối thiểu phải lớn hơn 0")
        @Schema(description = "Công suất sạc tối thiểu (kW)", example = "60")
        BigDecimal minPowerKw,

        @Schema(description = "Loại giá cần lọc hoặc ưu tiên chấm điểm (`PER_KWH`, `PER_SWAP`, ...)")
        ServicePriceType priceType,

        @DecimalMin(value = "0.0", message = "mức giá tối đa không được âm")
        @Schema(description = "Mức giá tối đa (bắt buộc đi kèm `priceType`)", example = "4500")
        BigDecimal maxPriceAmount,

        @Schema(description = "Chỉ chọn trạm đang mở cửa tại thời điểm gọi", defaultValue = "true")
        Boolean openNow,

        @Schema(description = "Có giữ các trạm chưa có dữ liệu giờ mở cửa hay không", defaultValue = "true")
        Boolean includeUnknownOpeningHours,

        @Schema(description = "Bắt buộc trạm phải có dữ liệu availability còn mới (`FRESH`)", defaultValue = "false")
        Boolean requireKnownAvailability,

        @Min(value = 1, message = "số cổng trống tối thiểu phải >= 1")
        @Schema(description = "Số cổng sạc / pin sẵn sàng tối thiểu")
        Integer minAvailablePorts,

        @Schema(description = "Loại trừ trạm có độ tin cậy tọa độ thấp", defaultValue = "true")
        Boolean excludeLowConfidenceCoordinates,

        @Schema(description = "Chỉ chọn trạm hỗ trợ đặt chỗ trực tuyến", defaultValue = "false")
        Boolean bookableOnly
) {
}
