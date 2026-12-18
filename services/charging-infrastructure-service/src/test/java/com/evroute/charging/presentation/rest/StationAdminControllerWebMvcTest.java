package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.usecase.CreateStationUseCase;
import com.evroute.charging.application.usecase.DeactivateStationUseCase;
import com.evroute.charging.application.usecase.DeleteStationImageUseCase;
import com.evroute.charging.application.usecase.UpdateStationAvailabilityUseCase;
import com.evroute.charging.application.usecase.UpdateStationUseCase;
import com.evroute.charging.application.usecase.UploadStationImageUseCase;
import com.evroute.charging.domain.model.projection.StationImageSnapshot;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.OpeningStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.infrastructure.config.TraceIdFilter;
import com.evroute.charging.presentation.rest.mapper.StationAdminRestMapper;
import com.evroute.charging.presentation.rest.mapper.StationRestMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = StationAdminController.class)
@Import({
        StationAdminRestMapper.class,
        StationRestMapper.class,
        GlobalExceptionHandler.class,
        TraceIdFilter.class
})
class StationAdminControllerWebMvcTest {

    private static final Instant NOW = Instant.parse("2026-12-10T10:00:00Z");
    private static final UUID STATION_ID = UUID.fromString("9cd54d5c-8998-4d8c-a564-37d73a65b971");
    private static final String VALID_BODY = """
            {
              "name": "Trạm sạc nhanh VinFast Mỹ Đình",
              "address": "Số 1 Lê Đức Thọ, Nam Từ Liêm, Hà Nội",
              "location": {
                "latitude": 21.028915,
                "longitude": 105.768112
              },
              "administrativeAreaId": 9,
              "timezone": "Asia/Ho_Chi_Minh",
              "status": "ACTIVE",
              "bookable": true,
              "openingHours": [
                {
                  "dayOfWeek": "MONDAY",
                  "periods": [
                    {
                      "periodNumber": 1,
                      "type": "OPEN_24_HOURS"
                    }
                  ]
                }
              ],
              "services": [
                {
                  "operatorId": "ec6a61f3-4924-4a3d-9230-e4ea6415d979",
                  "serviceType": "CAR_CHARGING",
                  "status": "OPERATIONAL",
                  "chargingCapabilities": [
                    {
                      "connectorTypeCode": "CCS2",
                      "currentType": "DC",
                      "maxPowerKw": 60,
                      "totalPortCount": 4,
                      "operationalPortCount": 4,
                      "availablePortCount": 3
                    }
                  ],
                  "prices": [
                    {
                      "priceType": "PER_KWH",
                      "amount": 3858,
                      "currency": "VND"
                    }
                  ]
                }
              ]
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CreateStationUseCase createStationUseCase;

    @MockitoBean
    private UpdateStationUseCase updateStationUseCase;

    @MockitoBean
    private DeactivateStationUseCase deactivateStationUseCase;

    @MockitoBean
    private UpdateStationAvailabilityUseCase updateStationAvailabilityUseCase;

    @MockitoBean
    private UploadStationImageUseCase uploadStationImageUseCase;

    @MockitoBean
    private DeleteStationImageUseCase deleteStationImageUseCase;

    @Test
    void createStation_shouldReturn201WithLocationHeaderAndDetailBody() throws Exception {
        when(createStationUseCase.execute(any())).thenReturn(sampleDetail(STATION_ID));

        mockMvc.perform(post("/api/v1/admin/stations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/stations/" + STATION_ID))
                .andExpect(jsonPath("$.id").value(STATION_ID.toString()))
                .andExpect(jsonPath("$.name").value("Trạm sạc nhanh VinFast Mỹ Đình"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.bookable").value(true));
    }

    @Test
    void createStation_shouldReturn400WhenBeanValidationFails() throws Exception {
        String invalidBody = """
                {
                  "name": "",
                  "address": "abc",
                  "status": "ACTIVE",
                  "services": []
                }
                """;

        mockMvc.perform(post("/api/v1/admin/stations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void createStation_shouldReturn409WhenDuplicateOperatorServicePair() throws Exception {
        String conflictBody = """
                {
                  "name": "Trạm trùng dịch vụ",
                  "address": "Số 1 Lê Đức Thọ, Hà Nội",
                  "location": { "latitude": 21.028915, "longitude": 105.768112 },
                  "status": "ACTIVE",
                  "services": [
                    { "operatorId": "ec6a61f3-4924-4a3d-9230-e4ea6415d979", "serviceType": "CAR_CHARGING" },
                    { "operatorId": "ec6a61f3-4924-4a3d-9230-e4ea6415d979", "serviceType": "CAR_CHARGING" }
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/admin/stations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(conflictBody))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("RESOURCE_CONFLICT"));
    }

    @Test
    void createStation_shouldReturn404WhenReferenceMissing() throws Exception {
        when(createStationUseCase.execute(any()))
                .thenThrow(new DomainException(ChargingErrorCode.REFERENCE_NOT_FOUND, "Không tìm thấy nhà vận hành."));

        mockMvc.perform(post("/api/v1/admin/stations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("REFERENCE_NOT_FOUND"));
    }

    @Test
    void updateStation_shouldReturn200WhenFoundAnd404WhenMissing() throws Exception {
        when(updateStationUseCase.execute(any())).thenReturn(sampleDetail(STATION_ID));

        mockMvc.perform(put("/api/v1/admin/stations/{stationId}", STATION_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(STATION_ID.toString()));

        when(updateStationUseCase.execute(any()))
                .thenThrow(new DomainException(ChargingErrorCode.STATION_NOT_FOUND));

        mockMvc.perform(put("/api/v1/admin/stations/{stationId}", STATION_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STATION_NOT_FOUND"));
    }

    @Test
    void deactivateStation_shouldReturn204WhenFound404WhenMissingAnd400WhenInvalidUuid() throws Exception {
        doNothing().when(deactivateStationUseCase).execute(STATION_ID);

        mockMvc.perform(delete("/api/v1/admin/stations/{stationId}", STATION_ID))
                .andExpect(status().isNoContent());

        doThrow(new DomainException(ChargingErrorCode.STATION_NOT_FOUND))
                .when(deactivateStationUseCase).execute(STATION_ID);

        mockMvc.perform(delete("/api/v1/admin/stations/{stationId}", STATION_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STATION_NOT_FOUND"));

        mockMvc.perform(delete("/api/v1/admin/stations/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void updateStationAvailability_shouldReturn200AndHandleValidationAndNotFoundErrors() throws Exception {
        StationAvailability availability = new StationAvailability(
                STATION_ID,
                StationStatus.ACTIVE,
                AvailabilityState.AVAILABLE,
                List.of(),
                NOW
        );
        when(updateStationAvailabilityUseCase.execute(any())).thenReturn(availability);

        String patchBody = """
                {
                  "observedAt": "2026-12-10T10:30:00Z",
                  "charging": [
                    {
                      "capabilityId": "2a5c3d1e-7a4b-4b11-9d2f-10c3e4567890",
                      "operationalPortCount": 4,
                      "availablePortCount": 2
                    }
                  ]
                }
                """;

        mockMvc.perform(patch("/api/v1/admin/stations/{stationId}/availability", STATION_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stationId").value(STATION_ID.toString()))
                .andExpect(jsonPath("$.state").value("AVAILABLE"));

        mockMvc.perform(patch("/api/v1/admin/stations/{stationId}/availability", STATION_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        when(updateStationAvailabilityUseCase.execute(any()))
                .thenThrow(new DomainException(ChargingErrorCode.REFERENCE_NOT_FOUND, "Không tìm thấy capability."));

        mockMvc.perform(patch("/api/v1/admin/stations/{stationId}/availability", STATION_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchBody))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("REFERENCE_NOT_FOUND"));
    }

    @Test
    void uploadAndDeleteStationImage_shouldValidateFileAndReturnGatewayMediaUrl() throws Exception {
        byte[] jpegHeader = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
        MockMultipartFile validFile = new MockMultipartFile("file", "station.jpg", "image/jpeg", jpegHeader);
        String expectedUrl = "http://localhost:8080/media/stations/" + STATION_ID + "/img.jpg";

        when(uploadStationImageUseCase.execute(any()))
                .thenReturn(new StationImageSnapshot(STATION_ID, expectedUrl));

        mockMvc.perform(multipart("/api/v1/admin/stations/{stationId}/image", STATION_ID).file(validFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stationId").value(STATION_ID.toString()))
                .andExpect(jsonPath("$.imageUrl").value(expectedUrl));

        MockMultipartFile fakeFile = new MockMultipartFile("file", "bad.jpg", "image/jpeg", "not-an-image".getBytes());
        mockMvc.perform(multipart("/api/v1/admin/stations/{stationId}/image", STATION_ID).file(fakeFile))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        mockMvc.perform(delete("/api/v1/admin/stations/{stationId}/image", STATION_ID))
                .andExpect(status().isNoContent());
    }

    private static StationDetail sampleDetail(UUID stationId) {
        StationSummary summary = new StationSummary(
                stationId,
                "Trạm sạc nhanh VinFast Mỹ Đình",
                "Số 1 Lê Đức Thọ, Nam Từ Liêm, Hà Nội",
                new GeoPoint(21.028915, 105.768112),
                null,
                "Asia/Ho_Chi_Minh",
                StationStatus.ACTIVE,
                true,
                List.of(StationServiceType.CAR_CHARGING),
                List.of(),
                List.of(),
                new BigDecimal("60"),
                OpeningStatus.OPEN,
                List.of(),
                "1900232389",
                null,
                null,
                NOW
        );

        return new StationDetail(summary, true, List.of(), List.of(), NOW);
    }
}
