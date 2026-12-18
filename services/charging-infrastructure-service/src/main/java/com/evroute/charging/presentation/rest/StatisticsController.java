package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.dto.GetStationDensityQuery;
import com.evroute.charging.application.dto.GetStationStatisticsQuery;
import com.evroute.charging.application.usecase.GetStationDensityUseCase;
import com.evroute.charging.application.usecase.GetStationStatisticsUseCase;
import com.evroute.charging.presentation.rest.dto.response.ProblemDetailsResponse;
import com.evroute.charging.presentation.rest.dto.response.StationDensityResponse;
import com.evroute.charging.presentation.rest.dto.response.StationStatisticsResponse;
import com.evroute.charging.presentation.rest.mapper.StationFilterParamParser;
import com.evroute.charging.presentation.rest.mapper.StationFilterParamParser.RawStationFilterParams;
import com.evroute.charging.presentation.rest.mapper.StatisticsRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/statistics")
@RequiredArgsConstructor
@Tag(name = "Statistics", description = "Thống kê tổng hợp số lượng trạm/dịch vụ và bản đồ nhiệt mật độ trạm.")
public class StatisticsController {

    private final GetStationStatisticsUseCase getStationStatisticsUseCase;
    private final GetStationDensityUseCase getStationDensityUseCase;
    private final StationFilterParamParser filterParamParser;
    private final StatisticsRestMapper statisticsRestMapper;

    @Operation(
            summary = "Lấy thống kê trạm theo nhóm",
            description = "Tổng hợp số lượng trạm và dịch vụ theo một chiều: khu vực, nhà vận hành, loại dịch vụ hoặc đầu nối."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Kết quả thống kê theo các nhóm."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Thiếu hoặc sai `groupBy` / tham số lọc.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @GetMapping("/stations")
    public StationStatisticsResponse getStationStatistics(
            @Parameter(
                    description = "Chiều gom nhóm: `ADMINISTRATIVE_AREA`, `OPERATOR`, `SERVICE_TYPE`, `CONNECTOR_TYPE`.",
                    required = true,
                    example = "OPERATOR"
            )
            @RequestParam(required = false) String groupBy,
            @Parameter(description = "Khung tọa độ `minLon,minLat,maxLon,maxLat` (WGS84).",
                    example = "105.75,20.95,105.95,21.10")
            @RequestParam(required = false) String bbox,
            @Parameter(description = "Danh sách ID khu vực hành chính.")
            @RequestParam(required = false) List<String> administrativeAreaIds,
            @Parameter(description = "Danh sách UUID nhà vận hành.")
            @RequestParam(required = false) List<String> operatorIds,
            @Parameter(description = "Danh sách loại dịch vụ.")
            @RequestParam(required = false) List<String> serviceTypes,
            @Parameter(description = "Danh sách mã đầu nối.")
            @RequestParam(required = false) List<String> connectorTypeCodes,
            @Parameter(description = "Danh sách loại dòng điện.")
            @RequestParam(required = false) List<String> currentTypes,
            @Parameter(description = "Công suất tối thiểu (kW).")
            @RequestParam(required = false) String minPowerKw,
            @Parameter(description = "Công suất tối đa (kW).")
            @RequestParam(required = false) String maxPowerKw,
            @Parameter(description = "Lọc trạm hỗ trợ đặt chỗ trực tuyến (`true`/`false`).")
            @RequestParam(required = false) String bookable,
            @Parameter(description = "Trạng thái trạm (mặc định `ACTIVE`).")
            @RequestParam(required = false) List<String> statuses
    ) {
        RawStationFilterParams raw = new RawStationFilterParams(
                null, bbox, administrativeAreaIds, operatorIds, serviceTypes, connectorTypeCodes,
                currentTypes, minPowerKw, maxPowerKw, null, null, null, null, null, bookable, statuses
        );
        GetStationStatisticsQuery query = filterParamParser.parseStatisticsQuery(groupBy, raw);

        return statisticsRestMapper.toStatisticsResponse(getStationStatisticsUseCase.execute(query));
    }

    @Operation(
            summary = "Lấy lưới mật độ trạm (Heatmap PostGIS)",
            description = "Gom trạm theo ô lưới `EPSG:3857` với kích thước `cellSizeMeters` trong vùng `bbox` để vẽ heatmap."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Danh sách ô lưới mật độ kèm tọa độ tâm WGS84."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Thiếu/sai `bbox` hoặc `cellSizeMeters` ngoài khoảng `[250, 10000]`.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @GetMapping("/station-density")
    public StationDensityResponse getStationDensity(
            @Parameter(
                    description = "Khung tọa độ `minLon,minLat,maxLon,maxLat` (WGS84, bắt buộc).",
                    required = true,
                    example = "105.75,20.95,105.95,21.10"
            )
            @RequestParam(required = false) String bbox,
            @Parameter(description = "Kích thước cạnh ô lưới theo mét (250..10000, mặc định 1000).", example = "1000")
            @RequestParam(required = false) String cellSizeMeters,
            @Parameter(description = "Danh sách ID khu vực hành chính.")
            @RequestParam(required = false) List<String> administrativeAreaIds,
            @Parameter(description = "Danh sách UUID nhà vận hành.")
            @RequestParam(required = false) List<String> operatorIds,
            @Parameter(description = "Danh sách loại dịch vụ.")
            @RequestParam(required = false) List<String> serviceTypes,
            @Parameter(description = "Danh sách mã đầu nối.")
            @RequestParam(required = false) List<String> connectorTypeCodes,
            @Parameter(description = "Danh sách loại dòng điện.")
            @RequestParam(required = false) List<String> currentTypes,
            @Parameter(description = "Công suất tối thiểu (kW).")
            @RequestParam(required = false) String minPowerKw,
            @Parameter(description = "Công suất tối đa (kW).")
            @RequestParam(required = false) String maxPowerKw,
            @Parameter(description = "Lọc trạm hỗ trợ đặt chỗ trực tuyến (`true`/`false`).")
            @RequestParam(required = false) String bookable,
            @Parameter(description = "Trạng thái trạm (mặc định `ACTIVE`).")
            @RequestParam(required = false) List<String> statuses
    ) {
        RawStationFilterParams raw = new RawStationFilterParams(
                null, bbox, administrativeAreaIds, operatorIds, serviceTypes, connectorTypeCodes,
                currentTypes, minPowerKw, maxPowerKw, null, null, null, null, null, bookable, statuses
        );
        GetStationDensityQuery query = filterParamParser.parseDensityQuery(cellSizeMeters, raw);

        return statisticsRestMapper.toDensityResponse(getStationDensityUseCase.execute(query));
    }
}
