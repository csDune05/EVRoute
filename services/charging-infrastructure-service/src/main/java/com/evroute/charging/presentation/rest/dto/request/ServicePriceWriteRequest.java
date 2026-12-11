package com.evroute.charging.presentation.rest.dto.request;

import com.evroute.charging.domain.enums.ServicePriceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Mức giá tham khảo áp dụng cho một dịch vụ của trạm.")
public record ServicePriceWriteRequest(
        @NotNull(message = "priceType không được để trống")
        @Schema(description = "Loại đơn vị giá.", example = "PER_KWH")
        ServicePriceType priceType,

        @NotNull(message = "amount không được để trống")
        @DecimalMin(value = "0.0", message = "amount phải lớn hơn hoặc bằng 0")
        @Schema(description = "Đơn giá.", example = "3858")
        BigDecimal amount,

        @Size(min = 3, max = 3, message = "currency phải gồm đúng 3 ký tự")
        @Schema(description = "Mã tiền tệ ISO 4217 (mặc định VND).", example = "VND")
        String currency,

        @Pattern(
                regexp = "^([01]\\d|2[0-3]):[0-5]\\d(:[0-5]\\d)?$",
                message = "startTime phải theo định dạng HH:mm hoặc HH:mm:ss"
        )
        @Schema(description = "Giờ bắt đầu áp dụng (đi cặp với endTime).", example = "06:00:00", nullable = true)
        String startTime,

        @Pattern(
                regexp = "^([01]\\d|2[0-3]):[0-5]\\d(:[0-5]\\d)?$",
                message = "endTime phải theo định dạng HH:mm hoặc HH:mm:ss"
        )
        @Schema(description = "Giờ kết thúc áp dụng (đi cặp với startTime).", example = "22:00:00", nullable = true)
        String endTime,

        @Size(max = 255, message = "description không được vượt quá 255 ký tự")
        @Schema(description = "Mô tả khung giá.", example = "Giá sạc công cộng tiêu chuẩn", nullable = true)
        String description
) {
}
