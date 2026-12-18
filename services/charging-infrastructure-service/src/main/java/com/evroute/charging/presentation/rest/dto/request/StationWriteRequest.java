package com.evroute.charging.presentation.rest.dto.request;

import com.evroute.charging.domain.enums.StationStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Payload tạo mới hoặc cập nhật toàn bộ hồ sơ trạm sạc/đổi pin.")
public record StationWriteRequest(
        @NotBlank(message = "tên trạm không được để trống")
        @Size(min = 2, max = 255, message = "tên trạm phải có độ dài từ 2 đến 255 ký tự")
        @Schema(description = "Tên trạm.", example = "Trạm sạc nhanh VinFast Mỹ Đình")
        String name,

        @NotBlank(message = "địa chỉ không được để trống")
        @Size(min = 5, max = 500, message = "địa chỉ phải có độ dài từ 5 đến 500 ký tự")
        @Schema(description = "Địa chỉ trạm.", example = "Số 1 Lê Đức Thọ, Nam Từ Liêm, Hà Nội")
        String address,

        @Valid
        @Schema(description = "Tọa độ WGS84 (bắt buộc khác null khi status = ACTIVE).", nullable = true)
        GeoPointRequest location,

        @Min(value = 1, message = "administrativeAreaId phải lớn hơn hoặc bằng 1")
        @Schema(description = "ID khu vực hành chính từ GET /api/v1/administrative-areas.", example = "9",
                nullable = true)
        Integer administrativeAreaId,

        @Schema(description = "UUID nguồn dữ liệu (tùy chọn; mặc định tự gán nguồn MANUAL).", nullable = true)
        UUID dataSourceId,

        @Size(max = 50, message = "timezone không được vượt quá 50 ký tự")
        @Schema(description = "Múi giờ IANA (mặc định Asia/Ho_Chi_Minh).", example = "Asia/Ho_Chi_Minh")
        String timezone,

        @Size(max = 30, message = "phoneNumber không được vượt quá 30 ký tự")
        @Schema(description = "Số điện thoại liên hệ.", example = "1900232389", nullable = true)
        String phoneNumber,

        @Schema(description = "Đường dẫn ảnh đại diện của trạm.", nullable = true)
        String imageUrl,

        @NotNull(message = "status không được để trống")
        @Schema(description = "Trạng thái hoạt động của trạm.", example = "ACTIVE")
        StationStatus status,

        @Schema(description = "Bật/tắt khả năng đặt chỗ trực tuyến cho trạm (mặc định false khi tạo mới; giữ nguyên khi bỏ trống lúc cập nhật).",
                example = "true", nullable = true)
        Boolean bookable,

        @Schema(description = "Thời điểm xác minh dữ liệu gần nhất.", nullable = true)
        Instant lastVerifiedAt,

        @Size(max = 1000, message = "note không được vượt quá 1000 ký tự")
        @Schema(description = "Ghi chú nội bộ về trạm.", nullable = true)
        String note,

        @Schema(description = "Lịch hoạt động theo từng ngày trong tuần (rỗng nếu chưa rõ).")
        List<@Valid DailyOpeningHoursRequest> openingHours,

        @NotEmpty(message = "services phải có ít nhất một dịch vụ")
        @Schema(description = "Danh sách dịch vụ tại trạm (không trùng cặp operatorId + serviceType).")
        List<@Valid StationServiceWriteRequest> services
) {
}
