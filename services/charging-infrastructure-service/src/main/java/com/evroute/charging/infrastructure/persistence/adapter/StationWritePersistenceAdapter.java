package com.evroute.charging.infrastructure.persistence.adapter;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.enums.DataSourceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.projection.StationImageSnapshot;
import com.evroute.charging.domain.model.valueobject.ChargingAvailabilityPatch;
import com.evroute.charging.domain.model.valueobject.ChargingCapabilityWriteSpec;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;
import com.evroute.charging.domain.model.valueobject.OpeningPeriod;
import com.evroute.charging.domain.model.valueobject.ServicePriceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationAvailabilityPatchSpec;
import com.evroute.charging.domain.model.valueobject.StationServiceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationWriteSpec;
import com.evroute.charging.domain.model.valueobject.SwapAvailabilityPatch;
import com.evroute.charging.domain.model.valueobject.SwapCapabilityWriteSpec;
import com.evroute.charging.domain.port.out.StationWritePort;
import com.evroute.charging.domain.service.StationEventFactory;
import com.evroute.charging.infrastructure.persistence.entity.ChargingCapabilityJpaEntity;
import com.evroute.charging.infrastructure.persistence.entity.ConnectorTypeJpaEntity;
import com.evroute.charging.infrastructure.persistence.entity.DataSourceJpaEntity;
import com.evroute.charging.infrastructure.persistence.entity.OperatorJpaEntity;
import com.evroute.charging.infrastructure.persistence.entity.ServicePriceJpaEntity;
import com.evroute.charging.infrastructure.persistence.entity.StationJpaEntity;
import com.evroute.charging.infrastructure.persistence.entity.StationOpeningPeriodJpaEntity;
import com.evroute.charging.infrastructure.persistence.entity.StationServiceJpaEntity;
import com.evroute.charging.infrastructure.persistence.entity.SwapCapabilityJpaEntity;
import com.evroute.charging.infrastructure.persistence.repository.AdministrativeAreaJpaRepository;
import com.evroute.charging.infrastructure.persistence.repository.ChargingCapabilityJpaRepository;
import com.evroute.charging.infrastructure.persistence.repository.ConnectorTypeJpaRepository;
import com.evroute.charging.infrastructure.persistence.repository.DataSourceJpaRepository;
import com.evroute.charging.infrastructure.persistence.repository.OperatorJpaRepository;
import com.evroute.charging.infrastructure.persistence.repository.ServicePriceJpaRepository;
import com.evroute.charging.infrastructure.persistence.repository.StationJpaRepository;
import com.evroute.charging.infrastructure.persistence.repository.StationOpeningPeriodJpaRepository;
import com.evroute.charging.infrastructure.persistence.repository.StationServiceJpaRepository;
import com.evroute.charging.infrastructure.persistence.repository.SwapCapabilityJpaRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class StationWritePersistenceAdapter implements StationWritePort {

    private static final String DEFAULT_MANUAL_DATA_SOURCE_NAME = "EVRoute Admin";

    private final StationJpaRepository stationJpaRepository;
    private final DataSourceJpaRepository dataSourceJpaRepository;
    private final AdministrativeAreaJpaRepository administrativeAreaJpaRepository;
    private final OperatorJpaRepository operatorJpaRepository;
    private final ConnectorTypeJpaRepository connectorTypeJpaRepository;
    private final StationOpeningPeriodJpaRepository openingPeriodJpaRepository;
    private final StationServiceJpaRepository stationServiceJpaRepository;
    private final ChargingCapabilityJpaRepository chargingCapabilityJpaRepository;
    private final SwapCapabilityJpaRepository swapCapabilityJpaRepository;
    private final ServicePriceJpaRepository servicePriceJpaRepository;
    private final EntityManager entityManager;

    @Override
    public UUID createStation(StationWriteSpec spec, Instant now) {
        UUID dataSourceId = resolveDataSourceId(spec.dataSourceId(), now);
        Short areaId = validateAndConvertAreaId(spec.administrativeAreaId());
        validateOperatorsExist(spec.services());
        Map<String, Short> connectorIdByCode = resolveConnectorTypeIds(spec.services());

        UUID stationId = UUID.randomUUID();
        StationJpaEntity station = StationJpaEntity.create(
                stationId,
                dataSourceId,
                areaId,
                spec.name(),
                spec.address(),
                toLatitude(spec),
                toLongitude(spec),
                spec.timezone(),
                spec.phoneNumber(),
                spec.imageUrl(),
                spec.status(),
                Boolean.TRUE.equals(spec.bookable()),
                spec.lastVerifiedAt(),
                spec.note(),
                now
        );
        stationJpaRepository.save(station);
        persistChildren(stationId, spec, connectorIdByCode, now);
        entityManager.flush();

        return stationId;
    }

    @Override
    public boolean updateStation(UUID stationId, StationWriteSpec spec, Instant now) {
        Optional<StationJpaEntity> existingOpt = stationJpaRepository.findById(stationId);
        if (existingOpt.isEmpty()) {
            return false;
        }

        StationJpaEntity station = existingOpt.get();
        UUID dataSourceId = spec.dataSourceId() != null
                ? resolveDataSourceId(spec.dataSourceId(), now)
                : station.getDataSourceId();
        Short areaId = validateAndConvertAreaId(spec.administrativeAreaId());
        validateOperatorsExist(spec.services());
        Map<String, Short> connectorIdByCode = resolveConnectorTypeIds(spec.services());

        boolean resolvedBookable = spec.bookable() != null ? spec.bookable() : station.isBookable();

        station.updateProfile(
                dataSourceId,
                areaId,
                spec.name(),
                spec.address(),
                toLatitude(spec),
                toLongitude(spec),
                spec.timezone(),
                spec.phoneNumber(),
                spec.imageUrl(),
                spec.status(),
                resolvedBookable,
                spec.lastVerifiedAt(),
                spec.note(),
                now
        );

        openingPeriodJpaRepository.deleteByStationId(stationId);
        stationServiceJpaRepository.deleteByStationId(stationId);
        entityManager.flush();

        persistChildren(stationId, spec, connectorIdByCode, now);
        entityManager.flush();

        return true;
    }

    @Override
    public boolean deactivateStation(UUID stationId, Instant now) {
        Optional<StationJpaEntity> existingOpt = stationJpaRepository.findById(stationId);
        if (existingOpt.isEmpty()) {
            return false;
        }

        StationJpaEntity station = existingOpt.get();
        if (station.getStatus() != StationStatus.INACTIVE) {
            station.deactivate(now);
            entityManager.flush();
        }

        return true;
    }

    @Override
    public boolean updateStationAvailability(UUID stationId, StationAvailabilityPatchSpec patch, Instant now) {
        if (!stationJpaRepository.existsById(stationId)) {
            return false;
        }

        List<UUID> serviceIds = stationServiceJpaRepository.findByStationId(stationId).stream()
                .map(StationServiceJpaEntity::getId)
                .toList();
        Instant effectiveObservedAt = patch.observedAt() != null ? patch.observedAt() : now;

        applyChargingAvailabilityPatches(serviceIds, patch.charging(), effectiveObservedAt, now);
        applySwapAvailabilityPatches(serviceIds, patch.batterySwap(), effectiveObservedAt, now);

        entityManager.flush();

        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StationImageSnapshot> findStationImageSnapshot(UUID stationId) {
        return stationJpaRepository.findById(stationId)
                .map(entity -> new StationImageSnapshot(entity.getId(), entity.getImageUrl()));
    }

    @Override
    @Transactional
    public boolean updateStationImageUrl(UUID stationId, String imageUrl, Instant now) {
        Optional<StationJpaEntity> existingOpt = stationJpaRepository.findById(stationId);
        if (existingOpt.isEmpty()) {
            return false;
        }

        existingOpt.get().updateImageUrl(imageUrl, now);
        entityManager.flush();

        return true;
    }

    @Override
    public boolean isCoordinateConfidenceLow(UUID stationId) {
        return stationJpaRepository.findById(stationId)
                .map(StationJpaEntity::getNote)
                .map(note -> note != null && note.contains(StationEventFactory.LOW_COORDINATE_CONFIDENCE_MARKER))
                .orElse(false);
    }

    private void applyChargingAvailabilityPatches(
            List<UUID> serviceIds,
            List<ChargingAvailabilityPatch> patches,
            Instant effectiveObservedAt,
            Instant now
    ) {
        if (patches.isEmpty()) {
            return;
        }

        Map<UUID, ChargingCapabilityJpaEntity> chargingById = serviceIds.isEmpty()
                ? Map.of()
                : chargingCapabilityJpaRepository.findByStationServiceIdIn(serviceIds).stream()
                .collect(Collectors.toMap(ChargingCapabilityJpaEntity::getId, entity -> entity));

        for (ChargingAvailabilityPatch item : patches) {
            ChargingCapabilityJpaEntity entity = chargingById.get(item.capabilityId());
            if (entity == null) {
                throw new DomainException(
                        ChargingErrorCode.REFERENCE_NOT_FOUND,
                        "Không tìm thấy năng lực sạc có mã '" + item.capabilityId() + "' thuộc trạm này."
                );
            }

            entity.updateAvailability(
                    item.operationalPortCount(),
                    item.availablePortCount(),
                    effectiveObservedAt,
                    now
            );
        }
    }

    private void applySwapAvailabilityPatches(
            List<UUID> serviceIds,
            List<SwapAvailabilityPatch> patches,
            Instant effectiveObservedAt,
            Instant now
    ) {
        if (patches.isEmpty()) {
            return;
        }

        Map<UUID, SwapCapabilityJpaEntity> swapById = serviceIds.isEmpty()
                ? Map.of()
                : swapCapabilityJpaRepository.findByStationServiceIdIn(serviceIds).stream()
                .collect(Collectors.toMap(SwapCapabilityJpaEntity::getId, entity -> entity));

        for (SwapAvailabilityPatch item : patches) {
            SwapCapabilityJpaEntity entity = swapById.get(item.capabilityId());
            if (entity == null) {
                throw new DomainException(
                        ChargingErrorCode.REFERENCE_NOT_FOUND,
                        "Không tìm thấy tủ đổi pin có mã '" + item.capabilityId() + "' thuộc trạm này."
                );
            }

            entity.updateAvailability(
                    item.operationalSlotCount(),
                    item.readyBatteryCount(),
                    effectiveObservedAt,
                    now
            );
        }
    }

    private UUID resolveDataSourceId(UUID requestedDataSourceId, Instant now) {
        if (requestedDataSourceId != null) {
            if (!dataSourceJpaRepository.existsById(requestedDataSourceId)) {
                throw new DomainException(
                        ChargingErrorCode.REFERENCE_NOT_FOUND,
                        "Không tìm thấy nguồn dữ liệu có mã '" + requestedDataSourceId + "'."
                );
            }

            return requestedDataSourceId;
        }

        return dataSourceJpaRepository.findFirstBySourceTypeOrderByCreatedAtAsc(DataSourceType.MANUAL)
                .map(DataSourceJpaEntity::getId)
                .orElseGet(() -> {
                    DataSourceJpaEntity created = DataSourceJpaEntity.createManual(
                            UUID.randomUUID(),
                            DEFAULT_MANUAL_DATA_SOURCE_NAME,
                            now
                    );
                    dataSourceJpaRepository.save(created);
                    return created.getId();
                });
    }

    private Short validateAndConvertAreaId(Integer administrativeAreaId) {
        if (administrativeAreaId == null) {
            return null;
        }

        if (administrativeAreaId > Short.MAX_VALUE) {
            throw new DomainException(
                    ChargingErrorCode.REFERENCE_NOT_FOUND,
                    "Không tìm thấy khu vực hành chính có mã '" + administrativeAreaId + "'."
            );
        }

        short id = administrativeAreaId.shortValue();
        if (!administrativeAreaJpaRepository.existsById(id)) {
            throw new DomainException(
                    ChargingErrorCode.REFERENCE_NOT_FOUND,
                    "Không tìm thấy khu vực hành chính có mã '" + administrativeAreaId + "'."
            );
        }

        return id;
    }

    private void validateOperatorsExist(List<StationServiceWriteSpec> services) {
        Set<UUID> requestedIds = services.stream()
                .map(StationServiceWriteSpec::operatorId)
                .collect(Collectors.toSet());
        if (requestedIds.isEmpty()) {
            return;
        }

        Set<UUID> foundIds = operatorJpaRepository.findAllById(requestedIds).stream()
                .map(OperatorJpaEntity::getId)
                .collect(Collectors.toSet());

        for (UUID requestedId : requestedIds) {
            if (!foundIds.contains(requestedId)) {
                throw new DomainException(
                        ChargingErrorCode.REFERENCE_NOT_FOUND,
                        "Không tìm thấy nhà vận hành có mã '" + requestedId + "'."
                );
            }
        }
    }

    private Map<String, Short> resolveConnectorTypeIds(List<StationServiceWriteSpec> services) {
        Set<String> requestedCodes = new HashSet<>();
        for (StationServiceWriteSpec service : services) {
            for (ChargingCapabilityWriteSpec capability : service.chargingCapabilities()) {
                if (capability.connectorTypeCode() != null) {
                    requestedCodes.add(capability.connectorTypeCode());
                }
            }
        }
        if (requestedCodes.isEmpty()) {
            return Map.of();
        }

        Map<String, Short> idByCode = new HashMap<>();
        for (ConnectorTypeJpaEntity entity : connectorTypeJpaRepository.findByCodeIn(requestedCodes)) {
            idByCode.put(entity.getCode(), entity.getId());
        }

        for (String code : requestedCodes) {
            if (!idByCode.containsKey(code)) {
                throw new DomainException(
                        ChargingErrorCode.REFERENCE_NOT_FOUND,
                        "Không tìm thấy loại đầu nối có mã '" + code + "'."
                );
            }
        }

        return idByCode;
    }

    private void persistChildren(
            UUID stationId,
            StationWriteSpec spec,
            Map<String, Short> connectorIdByCode,
            Instant now
    ) {
        List<StationOpeningPeriodJpaEntity> openingEntities = buildOpeningPeriodEntities(
                stationId, spec.openingHours()
        );
        if (!openingEntities.isEmpty()) {
            openingPeriodJpaRepository.saveAll(openingEntities);
        }

        List<StationServiceJpaEntity> serviceEntities = new ArrayList<>();
        List<ChargingCapabilityJpaEntity> chargingEntities = new ArrayList<>();
        List<SwapCapabilityJpaEntity> swapEntities = new ArrayList<>();
        List<ServicePriceJpaEntity> priceEntities = new ArrayList<>();

        for (StationServiceWriteSpec serviceSpec : spec.services()) {
            UUID serviceId = UUID.randomUUID();
            serviceEntities.add(StationServiceJpaEntity.create(
                    serviceId,
                    stationId,
                    serviceSpec.operatorId(),
                    serviceSpec.serviceType(),
                    serviceSpec.status(),
                    now
            ));

            collectChargingEntities(serviceId, serviceSpec.chargingCapabilities(), connectorIdByCode, now,
                    chargingEntities);
            collectSwapEntities(serviceId, serviceSpec.swapCapabilities(), now, swapEntities);
            collectPriceEntities(serviceId, serviceSpec.prices(), now, priceEntities);
        }

        if (!serviceEntities.isEmpty()) {
            stationServiceJpaRepository.saveAll(serviceEntities);
        }
        if (!chargingEntities.isEmpty()) {
            chargingCapabilityJpaRepository.saveAll(chargingEntities);
        }
        if (!swapEntities.isEmpty()) {
            swapCapabilityJpaRepository.saveAll(swapEntities);
        }
        if (!priceEntities.isEmpty()) {
            servicePriceJpaRepository.saveAll(priceEntities);
        }
    }

    private static void collectChargingEntities(
            UUID serviceId,
            List<ChargingCapabilityWriteSpec> capabilities,
            Map<String, Short> connectorIdByCode,
            Instant now,
            List<ChargingCapabilityJpaEntity> target
    ) {
        for (ChargingCapabilityWriteSpec cap : capabilities) {
            Short connectorTypeId = cap.connectorTypeCode() == null
                    ? null
                    : connectorIdByCode.get(cap.connectorTypeCode());
            Instant observedAt = cap.availabilityObservedAt() != null
                    ? cap.availabilityObservedAt()
                    : (cap.availablePortCount() != null ? now : null);

            target.add(ChargingCapabilityJpaEntity.create(
                    UUID.randomUUID(),
                    serviceId,
                    connectorTypeId,
                    cap.currentType(),
                    cap.maxPowerKw(),
                    cap.totalChargerCount(),
                    cap.operationalChargerCount(),
                    cap.totalPortCount(),
                    cap.operationalPortCount(),
                    cap.availablePortCount(),
                    observedAt,
                    cap.note(),
                    now
            ));
        }
    }

    private static void collectSwapEntities(
            UUID serviceId,
            List<SwapCapabilityWriteSpec> capabilities,
            Instant now,
            List<SwapCapabilityJpaEntity> target
    ) {
        for (SwapCapabilityWriteSpec cap : capabilities) {
            Instant observedAt = cap.availabilityObservedAt() != null
                    ? cap.availabilityObservedAt()
                    : (cap.readyBatteryCount() != null ? now : null);

            target.add(SwapCapabilityJpaEntity.create(
                    UUID.randomUUID(),
                    serviceId,
                    cap.compatibleBatteryType(),
                    cap.batteryCapacityKwh(),
                    cap.totalCabinetCount(),
                    cap.operationalCabinetCount(),
                    cap.totalSlotCount(),
                    cap.operationalSlotCount(),
                    cap.readyBatteryCount(),
                    observedAt,
                    cap.note(),
                    now
            ));
        }
    }

    private static void collectPriceEntities(
            UUID serviceId,
            List<ServicePriceWriteSpec> prices,
            Instant now,
            List<ServicePriceJpaEntity> target
    ) {
        for (ServicePriceWriteSpec price : prices) {
            target.add(ServicePriceJpaEntity.create(
                    UUID.randomUUID(),
                    serviceId,
                    price.priceType(),
                    price.money().amount(),
                    price.money().currency(),
                    price.startTime(),
                    price.endTime(),
                    price.description(),
                    now
            ));
        }
    }

    private static List<StationOpeningPeriodJpaEntity> buildOpeningPeriodEntities(
            UUID stationId,
            List<DailyOpeningHours> openingHours
    ) {
        List<StationOpeningPeriodJpaEntity> entities = new ArrayList<>();
        for (DailyOpeningHours daily : openingHours) {
            for (OpeningPeriod period : daily.periods()) {
                entities.add(StationOpeningPeriodJpaEntity.create(
                        UUID.randomUUID(),
                        stationId,
                        daily.dayOfWeek(),
                        (short) period.periodNumber(),
                        period.type(),
                        period.opensAt(),
                        period.closesAt()
                ));
            }
        }

        return entities;
    }

    private static BigDecimal toLatitude(StationWriteSpec spec) {
        return spec.location() == null ? null : BigDecimal.valueOf(spec.location().latitude());
    }

    private static BigDecimal toLongitude(StationWriteSpec spec) {
        return spec.location() == null ? null : BigDecimal.valueOf(spec.location().longitude());
    }
}
