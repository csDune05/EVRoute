package com.evroute.routing.presentation.rest;

import com.evroute.routing.application.usecase.ComputePointToPointRouteUseCase;
import com.evroute.routing.application.usecase.FindCorridorStationsUseCase;
import com.evroute.routing.application.usecase.FindRouteToBestStationUseCase;
import com.evroute.routing.application.usecase.PlanEvTripUseCase;
import com.evroute.routing.presentation.rest.dto.request.BestStationRouteRequest;
import com.evroute.routing.presentation.rest.dto.request.CorridorStationsRequest;
import com.evroute.routing.presentation.rest.dto.request.EvTripPlanRequest;
import com.evroute.routing.presentation.rest.dto.request.PointToPointRouteRequest;
import com.evroute.routing.presentation.rest.dto.response.BestStationRouteResponse;
import com.evroute.routing.presentation.rest.dto.response.CorridorStationsResponse;
import com.evroute.routing.presentation.rest.dto.response.EvTripPlanResponse;
import com.evroute.routing.presentation.rest.dto.response.PointToPointRouteResponse;
import com.evroute.routing.presentation.rest.dto.response.ProblemDetailsResponse;
import com.evroute.routing.presentation.rest.mapper.RouteRestMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/routes")
@RequiredArgsConstructor
@Tag(
        name = "Routing",
        description = "Tính tuyến đường điểm-tới-điểm, tìm tuyến tới trạm tốt nhất đa tiêu chí và lập hành trình EV."
)
public class RouteController {

    private final ComputePointToPointRouteUseCase computePointToPointRouteUseCase;
    private final FindRouteToBestStationUseCase findRouteToBestStationUseCase;
    private final PlanEvTripUseCase planEvTripUseCase;
    private final FindCorridorStationsUseCase findCorridorStationsUseCase;
    private final RouteRestMapper routeRestMapper;

    @Operation(
            summary = "Tính tuyến đường điểm-tới-điểm trên đồ thị mạng đường",
            description = "Snap điểm xuất phát và điểm đích vào cụm liên thông chính (`is_main_component = true`) "
                    + "và tính tuyến tối ưu (`FASTEST` hoặc `SHORTEST`) bằng `pgRouting` (`pgr_bdDijkstra`)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tuyến đường tìm được kèm khoảng cách, ETA và GeoJSON."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Tham số hoặc tọa độ không hợp lệ.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy tuyến đường hoặc tọa độ nằm ngoài vùng phủ sóng.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Lỗi hệ thống ngoài dự kiến.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @PostMapping("/point-to-point")
    public PointToPointRouteResponse calculatePointToPointRoute(
            @Valid @RequestBody PointToPointRouteRequest request
    ) {
        return routeRestMapper.toPointToPointResponse(
                computePointToPointRouteUseCase.execute(routeRestMapper.toCommand(request))
        );
    }

    @Operation(
            summary = "Tìm và xếp hạng tuyến đường tới các trạm sạc/đổi pin tối ưu đa tiêu chí",
            description = "Lọc trạm ứng viên từ bản sao cục bộ `routing.station_read_model`, chạy "
                    + "`1-to-Many pgr_dijkstra` một lượt duyệt đồ thị và chấm điểm trọng số động trên 5 tiêu chí "
                    + "(`DISTANCE`, `TRAVEL_TIME`, `PRICE`, `POWER`, `AVAILABILITY`) kèm `scoreBreakdown` minh bạch."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Danh sách Top trạm được xếp hạng kèm tuyến đường."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Tham số lọc hoặc trọng số không hợp lệ.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy trạm phù hợp hoặc tọa độ nằm ngoài vùng phủ sóng.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Lỗi hệ thống ngoài dự kiến.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @PostMapping("/to-best-station")
    public BestStationRouteResponse findRouteToBestStation(
            @Valid @RequestBody BestStationRouteRequest request
    ) {
        return routeRestMapper.toBestStationResponse(
                findRouteToBestStationUseCase.execute(routeRestMapper.toBestStationCommand(request))
        );
    }

    @Operation(
            summary = "Lập kế hoạch hành trình EV có tính pin và chèn điểm dừng sạc/đổi pin",
            description = "Ước lượng tiêu hao năng lượng trên tuyến trực tiếp; nếu đủ pin trả hành trình đi thẳng "
                    + "(`chargingRequired = false`), ngược lại tự động tìm và chèn điểm dừng sạc tối ưu dọc hành lang tuyến."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Kế hoạch hành trình EV hoàn chỉnh kèm các chặng và điểm dừng."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Tham số năng lượng hoặc tọa độ không hợp lệ.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy tuyến đường trên đồ thị.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "422",
                    description = "Không đủ pin để tới bất kỳ trạm sạc phù hợp nào hoặc vượt quá maxStops.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Lỗi hệ thống ngoài dự kiến.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @PostMapping("/plan-trip")
    public EvTripPlanResponse planEvTrip(@Valid @RequestBody EvTripPlanRequest request) {
        return routeRestMapper.toEvTripPlanResponse(
                planEvTripUseCase.execute(routeRestMapper.toPlanEvTripCommand(request))
        );
    }

    @Operation(
            summary = "Tìm các trạm sạc/đổi pin dọc hành lang tuyến kèm độ lệch thực tế",
            description = "Tính tuyến cơ sở `origin → destination`, quét các trạm trong hành lang PostGIS "
                    + "(`corridorBufferMeters`) và dùng `1-to-Many` + `Many-to-1 pgr_dijkstra` tính độ lệch "
                    + "quãng đường (`detourDistanceMeters`) và thời gian (`detourDurationSeconds`) thực tế."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Danh sách trạm dọc hành lang tuyến sắp xếp theo độ lệch tăng dần."),
            @ApiResponse(
                    responseCode = "400",
                    description = "Tham số hoặc tọa độ không hợp lệ.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "404",
                    description = "Không tìm thấy tuyến cơ sở giữa điểm đi và điểm đến.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Lỗi hệ thống ngoài dự kiến.",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetailsResponse.class)
                    )
            )
    })
    @PostMapping("/corridor-stations")
    public CorridorStationsResponse findCorridorStations(
            @Valid @RequestBody CorridorStationsRequest request
    ) {
        return routeRestMapper.toCorridorStationsResponse(
                findCorridorStationsUseCase.execute(routeRestMapper.toCorridorStationsCommand(request))
        );
    }
}
