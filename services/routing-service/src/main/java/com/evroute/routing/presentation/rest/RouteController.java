package com.evroute.routing.presentation.rest;

import com.evroute.routing.application.usecase.ComputePointToPointRouteUseCase;
import com.evroute.routing.application.usecase.FindRouteToBestStationUseCase;
import com.evroute.routing.presentation.rest.dto.request.BestStationRouteRequest;
import com.evroute.routing.presentation.rest.dto.request.PointToPointRouteRequest;
import com.evroute.routing.presentation.rest.dto.response.BestStationRouteResponse;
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
}
