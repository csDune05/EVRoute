package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.dto.PublishStationsSnapshotCommand;
import com.evroute.charging.application.usecase.PublishStationsSnapshotUseCase;
import com.evroute.charging.domain.enums.OutboxDeliveryMode;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.model.projection.StationSnapshotSyncResult;
import com.evroute.charging.infrastructure.config.TraceIdFilter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = InternalStationSyncController.class)
@Import({GlobalExceptionHandler.class, TraceIdFilter.class})
class InternalStationSyncControllerWebMvcTest {

    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PublishStationsSnapshotUseCase publishStationsSnapshotUseCase;

    @Test
    void publishAll_shouldAcceptEmptyBodyWithDefaultsAndReturn202() throws Exception {
        UUID syncId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        when(publishStationsSnapshotUseCase.execute(any())).thenReturn(new StationSnapshotSyncResult(
                syncId, 1460L, 1460L, 1460L, OutboxDeliveryMode.TRANSACTIONAL_OUTBOX, NOW
        ));

        mockMvc.perform(post("/internal/v1/sync/stations/publish-all"))
                .andExpect(status().isAccepted())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.syncId").value(syncId.toString()))
                .andExpect(jsonPath("$.stationsEnqueued").value(1460))
                .andExpect(jsonPath("$.profileEventsEnqueued").value(1460))
                .andExpect(jsonPath("$.availabilityEventsEnqueued").value(1460))
                .andExpect(jsonPath("$.outboxDeliveryMode").value("TRANSACTIONAL_OUTBOX"))
                .andExpect(jsonPath("$.requestedAt").value(NOW.toString()));

        ArgumentCaptor<PublishStationsSnapshotCommand> captor =
                ArgumentCaptor.forClass(PublishStationsSnapshotCommand.class);
        verify(publishStationsSnapshotUseCase).execute(captor.capture());
        assertThat(captor.getValue().statuses()).isEmpty();
        assertThat(captor.getValue().includeAvailability()).isTrue();
        assertThat(captor.getValue().batchSize()).isEqualTo(200);
    }

    @Test
    void publishAll_shouldPassCustomOptionsAndRejectInvalidBatchSize() throws Exception {
        UUID syncId = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");
        when(publishStationsSnapshotUseCase.execute(any())).thenReturn(new StationSnapshotSyncResult(
                syncId, 200L, 200L, 0L, OutboxDeliveryMode.TRANSACTIONAL_OUTBOX, NOW
        ));

        String validBody = """
                {
                  "statuses": ["ACTIVE"],
                  "includeAvailability": false,
                  "batchSize": 100
                }
                """;

        mockMvc.perform(post("/internal/v1/sync/stations/publish-all")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validBody))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.availabilityEventsEnqueued").value(0));

        ArgumentCaptor<PublishStationsSnapshotCommand> captor =
                ArgumentCaptor.forClass(PublishStationsSnapshotCommand.class);
        verify(publishStationsSnapshotUseCase).execute(captor.capture());
        assertThat(captor.getValue().statuses()).containsExactly(StationStatus.ACTIVE);
        assertThat(captor.getValue().includeAvailability()).isFalse();
        assertThat(captor.getValue().batchSize()).isEqualTo(100);

        mockMvc.perform(post("/internal/v1/sync/stations/publish-all")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"batchSize\": 10}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("batchSize"));
    }
}
