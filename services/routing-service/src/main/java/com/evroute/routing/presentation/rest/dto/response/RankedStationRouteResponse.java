package com.evroute.routing.presentation.rest.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Một trạm đề xuất đã được xếp hạng kèm tuyến đường thực tế và chi tiết chấm điểm")
public record RankedStationRouteResponse(
        @Schema(description = "Thứ hạng đề xuất (bắt đầu từ 1)", example = "1")
        int rank,
        @Schema(description = "Tổng điểm trọng số trong [0, 1]", example = "0.8421")
        double totalScore,
        @Schema(description = "Chi tiết điểm từng tiêu chí")
        List<CriterionScoreResponse> scoreBreakdown,
        @Schema(description = "Thông tin trạm được đề xuất")
        StationCandidateSnapshotResponse station,
        @Schema(description = "Tóm tắt tuyến đường thực tế tới trạm")
        RouteSummaryResponse route,
        @Schema(description = "Hình học tuyến đường GeoJSON LineString (null nếu includeGeometry = false)")
        GeoJsonLineStringResponse geometry
) {
}
