package com.evroute.routing.presentation.rest.dto.response;

import com.evroute.routing.domain.enums.CriterionDataStatus;
import com.evroute.routing.domain.enums.RankingCriterion;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Chi tiết điểm số đóng góp của từng tiêu chí")
public record CriterionScoreResponse(
        @Schema(description = "Tên tiêu chí chấm điểm", example = "TRAVEL_TIME")
        RankingCriterion criterion,
        @Schema(description = "Trọng số đã chuẩn hóa", example = "0.30")
        double weight,
        @Schema(description = "Giá trị đo được gốc (mét, giây, VND, kW, hoặc số cổng/pin trống); null nếu UNKNOWN")
        Double rawValue,
        @Schema(description = "Điểm chuẩn hóa trong [0, 1] (0.5 nếu UNKNOWN)", example = "0.875")
        double normalizedScore,
        @Schema(description = "Điểm sau nhân trọng số", example = "0.2625")
        double weightedScore,
        @Schema(description = "Trạng thái dữ liệu của tiêu chí (`KNOWN` hoặc `UNKNOWN`)", example = "KNOWN")
        CriterionDataStatus dataStatus
) {
}
