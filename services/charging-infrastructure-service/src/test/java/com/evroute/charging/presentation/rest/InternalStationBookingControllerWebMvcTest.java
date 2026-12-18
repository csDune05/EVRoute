package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.usecase.GetStationBookingSnapshotUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.projection.BookableCapabilitySnapshot;
import com.evroute.charging.domain.model.projection.StationBookingSnapshot;
import com.evroute.charging.infrastructure.config.TraceIdFilter;
import com.evroute.charging.presentation.rest.mapper.StationRestMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = InternalStationBookingController.class)
@Import({
        StationRestMapper.class,
        GlobalExceptionHandler.class,
        TraceIdFilter.class
})
class InternalStationBookingControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetStationBookingSnapshotUseCase getStationBookingSnapshotUseCase;

    @Test
    void getStationBookingSnapshot_shouldReturn200WithBookableCapabilities() throws Exception {
        UUID stationId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID serviceId = UUID.fromString("22222222-2222-2222-2222-222222222222");
        UUID capabilityId = UUID.fromString("44444444-4444-4444-4444-444444444444");

        StationBookingSnapshot snapshot = new StationBookingSnapshot(
                stationId,
                "EVsafe Cầu Giấy",
                "Số 10 Xuân Thủy, Hà Nội",
                StationStatus.ACTIVE,
                true,
                "Asia/Ho_Chi_Minh",
                List.of(new BookableCapabilitySnapshot(
                        capabilityId,
                        serviceId,
                        StationServiceType.MOTORBIKE_CHARGING,
                        StationServiceStatus.OPERATIONAL,
                        "AC_SOCKET",
                        ChargingCurrentType.AC,
                        new BigDecimal("2.20"),
                        null,
                        6,
                        6,
                        4,
                        ServicePriceType.PER_KWH,
                        new BigDecimal("5000.00"),
                        "VND"
                ))
        );
        when(getStationBookingSnapshotUseCase.execute(stationId)).thenReturn(snapshot);

        mockMvc.perform(get("/internal/v1/stations/{stationId}/booking-snapshot", stationId))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.stationId").value(stationId.toString()))
                .andExpect(jsonPath("$.bookable").value(true))
                .andExpect(jsonPath("$.capabilities.length()").value(1))
                .andExpect(jsonPath("$.capabilities[0].capabilityId").value(capabilityId.toString()))
                .andExpect(jsonPath("$.capabilities[0].totalCount").value(6))
                .andExpect(jsonPath("$.capabilities[0].referencePriceAmount").value(5000.00));
    }

    @Test
    void getStationBookingSnapshot_shouldReturn404WhenStationMissing() throws Exception {
        UUID stationId = UUID.fromString("99999999-9999-9999-9999-999999999999");
        when(getStationBookingSnapshotUseCase.execute(stationId))
                .thenThrow(new DomainException(ChargingErrorCode.STATION_NOT_FOUND));

        mockMvc.perform(get("/internal/v1/stations/{stationId}/booking-snapshot", stationId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("STATION_NOT_FOUND"));
    }
}
