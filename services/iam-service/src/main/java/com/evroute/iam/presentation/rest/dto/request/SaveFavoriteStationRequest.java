package com.evroute.iam.presentation.rest.dto.request;

import com.evroute.iam.common.constants.IamDefaults;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Ghi chú tùy chọn khi lưu trạm sạc yêu thích.")
public record SaveFavoriteStationRequest(
        @Size(max = IamDefaults.MAX_FAVORITE_NOTE_LENGTH, message = "ghi chú tối đa 200 ký tự")
        @Schema(example = "Gần công ty, có sạc nhanh 120kW", nullable = true)
        String note
) {
}
