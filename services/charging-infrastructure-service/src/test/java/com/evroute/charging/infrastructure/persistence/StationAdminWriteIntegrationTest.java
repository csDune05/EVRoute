package com.evroute.charging.infrastructure.persistence;

import com.evroute.charging.application.dto.CreateStationCommand;
import com.evroute.charging.application.dto.UpdateStationAvailabilityCommand;
import com.evroute.charging.application.dto.UpdateStationCommand;
import com.evroute.charging.application.usecase.CreateStationUseCase;
import com.evroute.charging.application.usecase.DeactivateStationUseCase;
import com.evroute.charging.application.usecase.UpdateStationAvailabilityUseCase;
import com.evroute.charging.application.usecase.UpdateStationUseCase;
import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.domain.enums.AvailabilityFreshness;
import com.evroute.charging.domain.enums.AvailabilityState;
import com.evroute.charging.domain.enums.ChargingCurrentType;
import com.evroute.charging.domain.enums.DayOfWeekCode;
import com.evroute.charging.domain.enums.OpeningPeriodType;
import com.evroute.charging.domain.enums.ServicePriceType;
import com.evroute.charging.domain.enums.StationServiceStatus;
import com.evroute.charging.domain.enums.StationServiceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.entity.AdministrativeArea;
import com.evroute.charging.domain.model.entity.ConnectorType;
import com.evroute.charging.domain.model.entity.Operator;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.model.projection.availability.StationAvailability;
import com.evroute.charging.domain.model.valueobject.ChargingAvailabilityPatch;
import com.evroute.charging.domain.model.valueobject.ChargingCapabilityWriteSpec;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;
import com.evroute.charging.domain.model.valueobject.Money;
import com.evroute.charging.domain.model.valueobject.OpeningPeriod;
import com.evroute.charging.domain.model.valueobject.ServicePriceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationAvailabilityPatchSpec;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.domain.model.valueobject.StationServiceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationWriteSpec;
import com.evroute.charging.domain.port.out.ReferenceDataQueryPort;
import com.evroute.charging.domain.port.out.StationDetailPort;
import com.evroute.charging.domain.port.out.StationSearchPort;
import com.evroute.charging.infrastructure.messaging.OutboxEventStatus;
import com.evroute.charging.infrastructure.messaging.OutboxEventStore;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("integration")
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "evroute.charging.outbox.relay-enabled=false",
        "spring.kafka.admin.auto-create=false"
})
@Transactional
class StationAdminWriteIntegrationTest {

    @Autowired
    private CreateStationUseCase createStationUseCase;

    @Autowired
    private UpdateStationUseCase updateStationUseCase;

    @Autowired
    private DeactivateStationUseCase deactivateStationUseCase;

    @Autowired
    private UpdateStationAvailabilityUseCase updateStationAvailabilityUseCase;

    @Autowired
    private ReferenceDataQueryPort referenceDataQueryPort;

    @Autowired
    private StationDetailPort stationDetailPort;

    @Autowired
    private StationSearchPort stationSearchPort;

    @Autowired
    private OutboxEventStore outboxEventStore;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void adminStationCrudLifecycle_shouldCreateUpdateAndSoftDeactivateWithPostGisGeom() {
        Operator operator = referenceDataQueryPort.findOperators(null).getFirst();
        ConnectorType connectorType = referenceDataQueryPort.findConnectorTypes().getFirst();
        AdministrativeArea area = referenceDataQueryPort.findAdministrativeAreas(null, true).getFirst();
        GeoPoint testPoint = new GeoPoint(21.028915, 105.768112);

        StationWriteSpec createSpec = new StationWriteSpec(
                "IT Test Station Slice A2",
                "Số 1 Lê Đức Thọ, Nam Từ Liêm, Hà Nội",
                testPoint,
                area.id(),
                null,
                "Asia/Ho_Chi_Minh",
                "19001111",
                null,
                StationStatus.ACTIVE,
                true,
                null,
                "Created by Slice A2 integration test",
                List.of(new DailyOpeningHours(
                        DayOfWeekCode.MONDAY,
                        List.of(new OpeningPeriod(1, OpeningPeriodType.OPEN_24_HOURS, null, null))
                )),
                List.of(new StationServiceWriteSpec(
                        operator.id(),
                        StationServiceType.CAR_CHARGING,
                        StationServiceStatus.OPERATIONAL,
                        List.of(new ChargingCapabilityWriteSpec(
                                connectorType.code(),
                                ChargingCurrentType.DC,
                                new BigDecimal("60.00"),
                                2, 2, 4, 4, 3,
                                null,
                                null
                        )),
                        List.of(),
                        List.of(new ServicePriceWriteSpec(
                                ServicePriceType.PER_KWH,
                                new Money(new BigDecimal("3858.00"), "VND"),
                                null,
                                null,
                                "Giá tiêu chuẩn"
                        ))
                ))
        );

        StationDetail created = createStationUseCase.execute(new CreateStationCommand(createSpec));

        assertThat(created.summary().name()).isEqualTo("IT Test Station Slice A2");
        assertThat(created.summary().status()).isEqualTo(StationStatus.ACTIVE);
        assertThat(created.openingHoursKnown()).isTrue();
        assertThat(created.services()).hasSize(1);
        assertThat(created.services().getFirst().chargingCapabilities()).hasSize(1);
        assertThat(created.services().getFirst().prices()).hasSize(1);

        // Verify PostgreSQL GENERATED ALWAYS geom works immediately in PostGIS spatial query
        var nearby = stationSearchPort.findNearbyStations(
                testPoint, 500, StationFilterCriteria.builder().build(), 0, 50, Instant.now()
        );

        assertThat(nearby.items()).anyMatch(item -> item.station().id().equals(created.summary().id()));

        // Update station profile + replace opening hours and prices cleanly
        StationWriteSpec updateSpec = new StationWriteSpec(
                "IT Test Station Slice A2 Updated",
                "Số 2 Lê Đức Thọ, Nam Từ Liêm, Hà Nội",
                testPoint,
                area.id(),
                null,
                "Asia/Ho_Chi_Minh",
                "19002222",
                null,
                StationStatus.MAINTENANCE,
                false,
                null,
                "Updated by Slice A2 integration test",
                List.of(new DailyOpeningHours(
                        DayOfWeekCode.TUESDAY,
                        List.of(new OpeningPeriod(
                                1, OpeningPeriodType.TIME_RANGE, LocalTime.of(8, 0), LocalTime.of(22, 0)
                        ))
                )),
                List.of(new StationServiceWriteSpec(
                        operator.id(),
                        StationServiceType.CAR_CHARGING,
                        StationServiceStatus.MAINTENANCE,
                        List.of(new ChargingCapabilityWriteSpec(
                                connectorType.code(),
                                ChargingCurrentType.DC,
                                new BigDecimal("120.00"),
                                1, 1, 2, 2, 0,
                                null,
                                null
                        )),
                        List.of(),
                        List.of(new ServicePriceWriteSpec(
                                ServicePriceType.PER_KWH,
                                new Money(new BigDecimal("4200.00"), "VND"),
                                LocalTime.of(6, 0),
                                LocalTime.of(22, 0),
                                "Giá cao điểm"
                        ))
                ))
        );

        StationDetail updated = updateStationUseCase.execute(
                new UpdateStationCommand(created.summary().id(), updateSpec)
        );

        assertThat(updated.summary().name()).isEqualTo("IT Test Station Slice A2 Updated");
        assertThat(updated.summary().status()).isEqualTo(StationStatus.MAINTENANCE);
        assertThat(updated.summary().maximumPowerKw()).isEqualByComparingTo("120.00");
        assertThat(updated.openingHours()).hasSize(1);
        assertThat(updated.openingHours().getFirst().dayOfWeek()).isEqualTo(DayOfWeekCode.TUESDAY);

        // Soft deactivate (idempotent)
        deactivateStationUseCase.execute(created.summary().id());
        deactivateStationUseCase.execute(created.summary().id());

        StationDetail deactivated = stationDetailPort.findStationDetailById(
                created.summary().id(), Instant.now()
        ).orElseThrow();

        assertThat(deactivated.summary().status()).isEqualTo(StationStatus.INACTIVE);
        // Create (profile + availability) + Update (profile + availability) + Deactivate x2 (profile x2) = 6 outbox rows
        assertThat(outboxEventStore.countByAggregateAndStatus(
                created.summary().id(), OutboxEventStatus.PENDING
        )).isEqualTo(6L);
    }

    @Test
    void updateStationAvailability_shouldPersistFreshCountsAndEnforceTotalPortLimit() {
        Operator operator = referenceDataQueryPort.findOperators(null).getFirst();
        ConnectorType connectorType = referenceDataQueryPort.findConnectorTypes().getFirst();

        StationDetail created = createStationUseCase.execute(new CreateStationCommand(new StationWriteSpec(
                "IT Availability Station Slice A3",
                "Số 10 Xuân Thủy, Cầu Giấy, Hà Nội",
                new GeoPoint(21.036897, 105.782451),
                null,
                null,
                "Asia/Ho_Chi_Minh",
                null,
                null,
                StationStatus.ACTIVE,
                null,
                null,
                null,
                List.of(),
                List.of(new StationServiceWriteSpec(
                        operator.id(),
                        StationServiceType.CAR_CHARGING,
                        StationServiceStatus.OPERATIONAL,
                        List.of(new ChargingCapabilityWriteSpec(
                                connectorType.code(),
                                ChargingCurrentType.DC,
                                new BigDecimal("60.00"),
                                2, 2, 4, 4, null,
                                null,
                                null
                        )),
                        List.of(),
                        List.of()
                ))
        )));

        UUID stationId = created.summary().id();
        UUID capabilityId = created.services().getFirst().chargingCapabilities().getFirst().id();

        StationAvailability patched = updateStationAvailabilityUseCase.execute(
                new UpdateStationAvailabilityCommand(
                        stationId,
                        new StationAvailabilityPatchSpec(
                                null,
                                List.of(new ChargingAvailabilityPatch(capabilityId, 4, 2)),
                                List.of()
                        )
                )
        );

        assertThat(patched.state()).isEqualTo(AvailabilityState.AVAILABLE);
        assertThat(patched.services().getFirst().charging().getFirst().availablePortCount()).isEqualTo(2);
        assertThat(patched.services().getFirst().charging().getFirst().freshness())
                .isEqualTo(AvailabilityFreshness.FRESH);

        // Exceeding stored totalPortCount (4) must fail with INVALID_REQUEST
        assertThatThrownBy(() -> updateStationAvailabilityUseCase.execute(
                new UpdateStationAvailabilityCommand(
                        stationId,
                        new StationAvailabilityPatchSpec(
                                null,
                                List.of(new ChargingAvailabilityPatch(capabilityId, 5, 3)),
                                List.of()
                        )
                )
        ))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(CommonErrorCode.INVALID_REQUEST));

        // Unknown capabilityId must fail with REFERENCE_NOT_FOUND
        assertThatThrownBy(() -> updateStationAvailabilityUseCase.execute(
                new UpdateStationAvailabilityCommand(
                        stationId,
                        new StationAvailabilityPatchSpec(
                                null,
                                List.of(new ChargingAvailabilityPatch(UUID.randomUUID(), 2, 1)),
                                List.of()
                        )
                )
        ))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(ChargingErrorCode.REFERENCE_NOT_FOUND));
    }

    @Test
    void createStation_shouldThrowReferenceNotFoundForUnknownOperatorOrConnector() {
        Operator operator = referenceDataQueryPort.findOperators(null).getFirst();

        StationWriteSpec missingOperatorSpec = new StationWriteSpec(
                "Invalid Operator Station",
                "Số 1 Lê Đức Thọ, Hà Nội",
                new GeoPoint(21.028915, 105.768112),
                null,
                null,
                "Asia/Ho_Chi_Minh",
                null,
                null,
                StationStatus.ACTIVE,
                null,
                null,
                null,
                List.of(),
                List.of(new StationServiceWriteSpec(
                        UUID.randomUUID(), StationServiceType.CAR_CHARGING, StationServiceStatus.OPERATIONAL,
                        List.of(), List.of(), List.of()
                ))
        );

        assertThatThrownBy(() -> createStationUseCase.execute(new CreateStationCommand(missingOperatorSpec)))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(ChargingErrorCode.REFERENCE_NOT_FOUND));

        StationWriteSpec missingConnectorSpec = new StationWriteSpec(
                "Invalid Connector Station",
                "Số 1 Lê Đức Thọ, Hà Nội",
                new GeoPoint(21.028915, 105.768112),
                null,
                null,
                "Asia/Ho_Chi_Minh",
                null,
                null,
                StationStatus.ACTIVE,
                null,
                null,
                null,
                List.of(),
                List.of(new StationServiceWriteSpec(
                        operator.id(),
                        StationServiceType.CAR_CHARGING,
                        StationServiceStatus.OPERATIONAL,
                        List.of(new ChargingCapabilityWriteSpec(
                                "NON_EXISTENT_PLUG", ChargingCurrentType.DC, new BigDecimal("60"),
                                1, 1, 2, 2, 1, null, null
                        )),
                        List.of(),
                        List.of()
                ))
        );

        assertThatThrownBy(() -> createStationUseCase.execute(new CreateStationCommand(missingConnectorSpec)))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(ChargingErrorCode.REFERENCE_NOT_FOUND));
    }

    @Test
    void openApiDocs_shouldExposeAdminStationEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.version").value("1.1.0"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/stations'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/stations/{stationId}'].put").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/stations/{stationId}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/v1/admin/stations/{stationId}/availability'].patch").exists())
                .andExpect(jsonPath("$.paths['/internal/v1/sync/stations/publish-all']").doesNotExist());
    }

    @Test
    void publishAllSnapshotEndpoint_shouldEnqueueAllStationsIntoTransactionalOutbox() throws Exception {
        mockMvc.perform(post("/internal/v1/sync/stations/publish-all")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"statuses\":[\"MAINTENANCE\"],\"includeAvailability\":true,\"batchSize\":50}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.syncId").isNotEmpty())
                .andExpect(jsonPath("$.outboxDeliveryMode").value("TRANSACTIONAL_OUTBOX"))
                .andExpect(jsonPath("$.stationsEnqueued").isNumber())
                .andExpect(jsonPath("$.profileEventsEnqueued").isNumber())
                .andExpect(jsonPath("$.availabilityEventsEnqueued").isNumber());
    }
}
