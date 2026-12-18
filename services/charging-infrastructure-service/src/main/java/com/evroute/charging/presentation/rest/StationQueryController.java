package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.dto.FindNearbyStationsQuery;
import com.evroute.charging.application.dto.GetStationMapPinsQuery;
import com.evroute.charging.application.dto.SearchStationsQuery;
import com.evroute.charging.application.usecase.FindNearbyStationsUseCase;
import com.evroute.charging.application.usecase.GetStationAvailabilityUseCase;
import com.evroute.charging.application.usecase.GetStationDetailUseCase;
import com.evroute.charging.application.usecase.GetStationMapPinsUseCase;
import com.evroute.charging.application.usecase.SearchStationsUseCase;
import com.evroute.charging.presentation.rest.dto.response.NearbyStationResponse;
import com.evroute.charging.presentation.rest.dto.response.ProblemDetailsResponse;
import com.evroute.charging.presentation.rest.dto.response.StationAvailabilityResponse;
import com.evroute.charging.presentation.rest.dto.response.StationDetailResponse;
import com.evroute.charging.presentation.rest.dto.response.StationMapPinResponse;
import com.evroute.charging.presentation.rest.dto.response.StationSearchResponse;
import com.evroute.charging.presentation.rest.mapper.StationFilterParamParser;
import com.evroute.charging.presentation.rest.mapper.StationFilterParamParser.RawStationFilterParams;
import com.evroute.charging.presentation.rest.mapper.StationRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/stations")
@RequiredArgsConstructor
@Tag(name = "Stations", description = "Tìm kiếm, lọc đa tiêu chí, bản đồ marker, tìm gần PostGIS và chi tiết trạm.")
public class StationQueryController {

    private final SearchStationsUseCase searchStationsUseCase;
    private final GetStationMapPinsUseCase getStationMapPinsUseCase;
    private final FindNearbyStationsUseCase findNearbyStationsUseCase;
    private final GetStationDetailUseCase getStationDetailUseCase;
    private final GetStationAvailabilityUseCase getStationAvailabilityUseCase;
    private final StationFilterParamParser filterParamParser;
    private final StationRestMapper stationRestMapper;

    @Operation(
            summary = "Tìm kiếm và lọc trạm (có phân trang)",
            description = """
                    Hỗ trợ tìm kiếm tiếng Việt không dấu (`q`), lọc vùng bản đồ (`bbox`),
                    lọc đa tiêu chí theo khu vực, nhà vận hành, loại dịch vụ, đầu nối, dòng điện,
                    công suất, giá hiệu lực và giờ mở cửa. Sắp xếp hỗ trợ `name`, `maxPowerKw`
                    (`NULLS LAST`), `updatedAt`.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Danh sách trạm phù hợp kèm thông tin phân trang."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Một hoặc nhiều query parameter không hợp lệ (gom đủ lỗi trong `errors[]`).",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @GetMapping
    public StationSearchResponse searchStations(
            @Parameter(description = "Từ khóa tìm tên/địa chỉ không dấu (2..200 ký tự).", example = "long bien")
            @RequestParam(required = false) String q,
            @Parameter(description = "Khung tọa độ `minLon,minLat,maxLon,maxLat` (WGS84).",
                    example = "105.75,20.95,105.95,21.10")
            @RequestParam(required = false) String bbox,
            @Parameter(description = "Danh sách ID khu vực hành chính, phân tách dấu phẩy.", example = "12,13")
            @RequestParam(required = false) List<String> administrativeAreaIds,
            @Parameter(description = "Danh sách UUID nhà vận hành, phân tách dấu phẩy.")
            @RequestParam(required = false) List<String> operatorIds,
            @Parameter(description = "Loại dịch vụ: `CAR_CHARGING`, `MOTORBIKE_CHARGING`, `BATTERY_SWAP`.",
                    example = "CAR_CHARGING")
            @RequestParam(required = false) List<String> serviceTypes,
            @Parameter(description = "Mã đầu nối từ `/connector-types`, phân tách dấu phẩy.", example = "CCS2")
            @RequestParam(required = false) List<String> connectorTypeCodes,
            @Parameter(description = "Loại dòng điện: `AC`, `DC`, `UNKNOWN`.", example = "DC")
            @RequestParam(required = false) List<String> currentTypes,
            @Parameter(description = "Công suất sạc tối thiểu (kW, > 0).", example = "60")
            @RequestParam(required = false) String minPowerKw,
            @Parameter(description = "Công suất sạc tối đa (kW, >= minPowerKw).", example = "180")
            @RequestParam(required = false) String maxPowerKw,
            @Parameter(description = "Đơn vị giá: `PER_KWH`, `PER_MINUTE`, `PER_SESSION`, `PER_SWAP`, `IDLE_FEE`.")
            @RequestParam(required = false) String priceType,
            @Parameter(description = "Giá tối đa bằng VND (bắt buộc kèm `priceType`).", example = "5000")
            @RequestParam(required = false) String maxPriceAmount,
            @Parameter(description = "Lọc trạm có hoặc chưa có bảng giá (`true`/`false`).")
            @RequestParam(required = false) String hasPrice,
            @Parameter(description = "Lọc trạm đang mở/đóng tại thời điểm hiện tại (`true`/`false`).")
            @RequestParam(required = false) String openNow,
            @Parameter(description = "Khi `openNow=true`, cho phép giữ cả trạm chưa rõ giờ mở cửa.", example = "false")
            @RequestParam(required = false) String includeUnknownOpeningHours,
            @Parameter(description = "Lọc trạm hỗ trợ đặt chỗ trực tuyến (`true`/`false`).")
            @RequestParam(required = false) String bookable,
            @Parameter(description = "Trạng thái trạm (mặc định `ACTIVE`).", example = "ACTIVE")
            @RequestParam(required = false) List<String> statuses,
            @Parameter(description = "Sắp xếp: `name,asc|desc`, `maxPowerKw,desc|asc`, `updatedAt,desc|asc`.",
                    example = "maxPowerKw,desc")
            @RequestParam(required = false) String sort,
            @Parameter(description = "Chỉ số trang bắt đầu từ 0.", example = "0")
            @RequestParam(required = false) String page,
            @Parameter(description = "Số phần tử mỗi trang (1..100, mặc định 20).", example = "20")
            @RequestParam(required = false) String size
    ) {
        RawStationFilterParams raw = new RawStationFilterParams(
                q, bbox, administrativeAreaIds, operatorIds, serviceTypes, connectorTypeCodes,
                currentTypes, minPowerKw, maxPowerKw, priceType, maxPriceAmount, hasPrice,
                openNow, includeUnknownOpeningHours, bookable, statuses
        );
        SearchStationsQuery query = filterParamParser.parseSearchStationsQuery(raw, sort, page, size);

        return stationRestMapper.toStationSearchResponse(searchStationsUseCase.execute(query));
    }

    @Operation(
            summary = "Lấy danh sách marker gọn nhẹ cho bản đồ",
            description = "Trả projection tối giản các trạm đã có tọa độ để vẽ marker/cluster (tối đa 2000 pin)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Danh sách marker bản đồ kèm cờ `truncated`."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Tham số lọc hoặc `limit` ngoài khoảng `[1, 2000]`.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @GetMapping("/map-pins")
    public StationMapPinResponse getStationMapPins(
            @Parameter(description = "Từ khóa tìm tên/địa chỉ không dấu (2..200 ký tự).")
            @RequestParam(required = false) String q,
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
            @Parameter(description = "Đơn vị giá.")
            @RequestParam(required = false) String priceType,
            @Parameter(description = "Giá tối đa bằng VND.")
            @RequestParam(required = false) String maxPriceAmount,
            @Parameter(description = "Có bảng giá hay không.")
            @RequestParam(required = false) String hasPrice,
            @Parameter(description = "Đang mở cửa hay không.")
            @RequestParam(required = false) String openNow,
            @Parameter(description = "Giữ trạm chưa rõ giờ mở cửa khi `openNow=true`.")
            @RequestParam(required = false) String includeUnknownOpeningHours,
            @Parameter(description = "Lọc trạm hỗ trợ đặt chỗ trực tuyến (`true`/`false`).")
            @RequestParam(required = false) String bookable,
            @Parameter(description = "Trạng thái trạm (mặc định `ACTIVE`).")
            @RequestParam(required = false) List<String> statuses,
            @Parameter(description = "Số marker tối đa (1..2000, mặc định 2000).", example = "500")
            @RequestParam(required = false) String limit
    ) {
        RawStationFilterParams raw = new RawStationFilterParams(
                q, bbox, administrativeAreaIds, operatorIds, serviceTypes, connectorTypeCodes,
                currentTypes, minPowerKw, maxPowerKw, priceType, maxPriceAmount, hasPrice,
                openNow, includeUnknownOpeningHours, bookable, statuses
        );
        GetStationMapPinsQuery query = filterParamParser.parseMapPinsQuery(raw, limit);

        return stationRestMapper.toStationMapPinResponse(getStationMapPinsUseCase.execute(query));
    }

    @Operation(
            summary = "Tìm trạm gần một tọa độ (PostGIS)",
            description = "Tìm các trạm trong bán kính đường thẳng (`ST_DWithin`) sắp xếp theo `distanceMeters` tăng dần."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Danh sách trạm gần kèm khoảng cách tính bằng mét."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Thiếu/sai tọa độ WGS84 hoặc `radiusMeters` ngoài khoảng `[100, 100000]`.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @GetMapping("/nearby")
    public NearbyStationResponse findNearbyStations(
            @Parameter(description = "Vĩ độ WGS84 (`[-90, 90]`, bắt buộc).", required = true, example = "21.028511")
            @RequestParam(required = false) String latitude,
            @Parameter(description = "Kinh độ WGS84 (`[-180, 180]`, bắt buộc).", required = true, example = "105.854165")
            @RequestParam(required = false) String longitude,
            @Parameter(description = "Bán kính tìm kiếm theo mét (100..100000, mặc định 5000).", example = "3000")
            @RequestParam(required = false) String radiusMeters,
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
            @Parameter(description = "Đơn vị giá.")
            @RequestParam(required = false) String priceType,
            @Parameter(description = "Giá tối đa bằng VND.")
            @RequestParam(required = false) String maxPriceAmount,
            @Parameter(description = "Có bảng giá hay không.")
            @RequestParam(required = false) String hasPrice,
            @Parameter(description = "Đang mở cửa hay không.")
            @RequestParam(required = false) String openNow,
            @Parameter(description = "Giữ trạm chưa rõ giờ mở cửa khi `openNow=true`.")
            @RequestParam(required = false) String includeUnknownOpeningHours,
            @Parameter(description = "Lọc trạm hỗ trợ đặt chỗ trực tuyến (`true`/`false`).")
            @RequestParam(required = false) String bookable,
            @Parameter(description = "Trạng thái trạm (mặc định `ACTIVE`).")
            @RequestParam(required = false) List<String> statuses,
            @Parameter(description = "Chỉ số trang bắt đầu từ 0.", example = "0")
            @RequestParam(required = false) String page,
            @Parameter(description = "Số phần tử mỗi trang (1..100, mặc định 20).", example = "10")
            @RequestParam(required = false) String size
    ) {
        RawStationFilterParams raw = new RawStationFilterParams(
                null, null, administrativeAreaIds, operatorIds, serviceTypes, connectorTypeCodes,
                currentTypes, minPowerKw, maxPowerKw, priceType, maxPriceAmount, hasPrice,
                openNow, includeUnknownOpeningHours, bookable, statuses
        );
        FindNearbyStationsQuery query = filterParamParser.parseNearbyStationsQuery(
                latitude, longitude, radiusMeters, raw, page, size
        );

        return stationRestMapper.toNearbyStationResponse(
                query.origin(),
                query.radiusMeters(),
                findNearbyStationsUseCase.execute(query)
        );
    }

    @Operation(
            summary = "Lấy thông tin chi tiết một trạm",
            description = "Trả đầy đủ thông tin trạm, giờ hoạt động, danh sách dịch vụ, cấu hình sạc/đổi pin và bảng giá."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Chi tiết đầy đủ của trạm."),
            @ApiResponse(
                    responseCode = "400",
                    description = "`stationId` không đúng định dạng UUID.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy trạm (`STATION_NOT_FOUND`).",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @GetMapping("/{stationId}")
    public StationDetailResponse getStationDetail(
            @Parameter(description = "UUID định danh trạm sạc.", required = true)
            @PathVariable UUID stationId
    ) {
        return stationRestMapper.toStationDetailResponse(getStationDetailUseCase.execute(stationId));
    }

    @Operation(
            summary = "Lấy trạng thái khả dụng realtime gần nhất của trạm",
            description = "Báo cáo số cổng trống và pin sẵn sàng được quan sát gần nhất; thiếu hoặc quá hạn TTL trả `UNKNOWN`."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Trạng thái khả dụng được ghi nhận gần nhất."),
            @ApiResponse(
                    responseCode = "400",
                    description = "`stationId` không đúng định dạng UUID.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy trạm (`STATION_NOT_FOUND`).",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @GetMapping("/{stationId}/availability")
    public StationAvailabilityResponse getStationAvailability(
            @Parameter(description = "UUID định danh trạm sạc.", required = true)
            @PathVariable UUID stationId
    ) {
        return stationRestMapper.toStationAvailabilityResponse(
                getStationAvailabilityUseCase.execute(stationId)
        );
    }
}
