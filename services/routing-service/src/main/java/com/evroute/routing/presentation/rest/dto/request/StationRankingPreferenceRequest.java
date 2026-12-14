package com.evroute.routing.presentation.rest.dto.request;

import com.evroute.routing.domain.enums.RankingPriorityPreset;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;

@Schema(description = "Tùy chọn bộ trọng số xếp hạng trạm đa tiêu chí")
public record StationRankingPreferenceRequest(
        @Schema(
                description = "Bộ trọng số định sẵn (`BALANCED`, `NEAREST`, `FASTEST_ARRIVAL`, `CHEAPEST`, "
                        + "`HIGHEST_POWER`, `MOST_AVAILABLE`, `CUSTOM`)",
                example = "BALANCED",
                defaultValue = "BALANCED"
        )
        RankingPriorityPreset priorityPreset,

        @Valid
        @Schema(description = "Trọng số tùy chỉnh (bắt buộc khi `priorityPreset = CUSTOM`)")
        RankingWeightsRequest weights
) {
}
