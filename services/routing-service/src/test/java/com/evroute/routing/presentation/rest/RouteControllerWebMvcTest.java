package com.evroute.routing.presentation.rest;

import com.evroute.routing.application.dto.ComputePointToPointRouteCommand;
import com.evroute.routing.application.usecase.ComputePointToPointRouteUseCase;
import com.evroute.routing.common.constants.TraceConstants;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.common.model.GeoPoint;
import com.evroute.routing.domain.enums.RouteObjective;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.error.RouteErrorCode;
import com.evroute.routing.domain.model.entity.PointToPointRoute;
import com.evroute.routing.domain.model.valueobject.GeoLineString;
import com.evroute.routing.domain.model.valueobject.RouteSummary;
import com.evroute.routing.domain.model.valueobject.SnappedPoint;
import com.evroute.routing.infrastructure.config.TraceIdFilter;
import com.evroute.routing.presentation.rest.mapper.RouteRestMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RouteController.class)
@Import({RouteRestMapper.class, GlobalExceptionHandler.class, TraceIdFilter.class})
class RouteControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ComputePointToPointRouteUseCase computePointToPointRouteUseCase;

    @Test
    void calculatePointToPointRoute_shouldReturn200WithGeoJsonLonLatOrder() throws Exception {
        GeoPoint origin = new GeoPoint(21.028511, 105.854165);
        GeoPoint dest = new GeoPoint(21.020500, 105.764000);
        PointToPointRoute route = new PointToPointRoute(
                VehicleProfileCode.CAR,
                RouteObjective.FASTEST,
                new SnappedPoint(origin, new GeoPoint(21.02850, 105.85387), 522868L, 30.39),
                new SnappedPoint(dest, new GeoPoint(21.02051, 105.76410), 105959L, 12.14),
                new RouteSummary(10963.94, 808.52, 196),
                new GeoLineString(List.of(new GeoPoint(21.02850, 105.85387), new GeoPoint(21.02051, 105.76410))),
                List.of(),
                Instant.parse("2026-12-11T10:30:00Z")
        );
        when(computePointToPointRouteUseCase.execute(any(ComputePointToPointRouteCommand.class))).thenReturn(route);

        String requestJson = """
                {
                  "origin": { "latitude": 21.028511, "longitude": 105.854165 },
                  "destination": { "latitude": 21.020500, "longitude": 105.764000 },
                  "vehicleProfile": "CAR"
                }
                """;

        mockMvc.perform(post("/api/v1/routes/point-to-point")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.vehicleProfile").value("CAR"))
                .andExpect(jsonPath("$.objective").value("FASTEST"))
                .andExpect(jsonPath("$.originSnap.nodeId").value(522868))
                .andExpect(jsonPath("$.originSnap.snapDistanceMeters").value(30.4))
                .andExpect(jsonPath("$.summary.distanceMeters").value(10963.9))
                .andExpect(jsonPath("$.summary.durationSeconds").value(808.5))
                .andExpect(jsonPath("$.summary.edgeCount").value(196))
                .andExpect(jsonPath("$.geometry.type").value("LineString"))
                .andExpect(jsonPath("$.geometry.coordinates[0][0]").value(105.85387))
                .andExpect(jsonPath("$.geometry.coordinates[0][1]").value(21.02850));
    }

    @Test
    void calculatePointToPointRoute_shouldReturn400_whenLatitudeOutOfRange() throws Exception {
        String invalidJson = """
                {
                  "origin": { "latitude": 95.0, "longitude": 105.854165 },
                  "destination": { "latitude": 21.020500, "longitude": 105.764000 },
                  "vehicleProfile": "CAR"
                }
                """;

        mockMvc.perform(post("/api/v1/routes/point-to-point")
                        .header(TraceConstants.TRACE_ID_HEADER, "trace-p2p-400")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.traceId").value("trace-p2p-400"))
                .andExpect(jsonPath("$.errors[0].field").value("origin.latitude"));
    }

    @Test
    void calculatePointToPointRoute_shouldReturn404ProblemDetails_whenNoRouteFound() throws Exception {
        when(computePointToPointRouteUseCase.execute(any(ComputePointToPointRouteCommand.class)))
                .thenThrow(new DomainException(RouteErrorCode.ROUTE_NOT_FOUND));

        String requestJson = """
                {
                  "origin": { "latitude": 35.6762, "longitude": 139.6503 },
                  "destination": { "latitude": 21.0205, "longitude": 105.7640 },
                  "vehicleProfile": "CAR"
                }
                """;

        mockMvc.perform(post("/api/v1/routes/point-to-point")
                        .header(TraceConstants.TRACE_ID_HEADER, "trace-p2p-404")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("ROUTE_NOT_FOUND"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.traceId").value("trace-p2p-404"));
    }
}
