package com.evroute.charging.infrastructure.persistence.adapter;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.enums.DataSourceType;
import com.evroute.charging.domain.enums.StationStatus;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.valueobject.ChargingCapabilityWriteSpec;
import com.evroute.charging.domain.model.valueobject.DailyOpeningHours;
import com.evroute.charging.domain.model.valueobject.OpeningPeriod;
import com.evroute.charging.domain.model.valueobject.ServicePriceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationServiceWriteSpec;
import com.evroute.charging.domain.model.valueobject.StationWriteSpec;
import com.evroute.charging.domain.model.valueobject.SwapCapabilityWriteSpec;
import com.evroute.charging.domain.port.out.StationWritePort;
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
            for (ChargingCapabilityWriteSpec cap : serviceSpec.chargingCapabilities()) {
                Short connectorTypeId = cap.connectorTypeCode() == null
                        ? null
                        : connectorIdByCode.get(cap.connectorTypeCode());
                Instant observedAt = cap.availabilityObservedAt() != null
                        ? cap.availabilityObservedAt()
                        : (cap.availablePortCount() != null ? now : null);
                chargingEntities.add(ChargingCapabilityJpaEntity.create(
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
            for (SwapCapabilityWriteSpec cap : serviceSpec.swapCapabilities()) {
                Instant observedAt = cap.availabilityObservedAt() != null
                        ? cap.availabilityObservedAt()
                        : (cap.readyBatteryCount() != null ? now : null);
                swapEntities.add(SwapCapabilityJpaEntity.create(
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
            for (ServicePriceWriteSpec price : serviceSpec.prices()) {
                priceEntities.add(ServicePriceJpaEntity.create(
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
