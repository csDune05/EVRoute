package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.usecase.DeleteStationImageUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.projection.StationImageSnapshot;
import com.evroute.charging.domain.port.out.StationImageStoragePort;
import com.evroute.charging.domain.port.out.StationWritePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeleteStationImageUseCaseImpl implements DeleteStationImageUseCase {

    private final StationWritePort stationWritePort;
    private final StationImageStoragePort stationImageStoragePort;
    private final Clock clock;

    // Intentionally NOT @Transactional: MinIO delete runs after short DB update transaction commits.
    @Override
    public void execute(UUID stationId) {
        StationImageSnapshot existing = stationWritePort.findStationImageSnapshot(stationId)
                .orElseThrow(() -> new DomainException(ChargingErrorCode.STATION_NOT_FOUND));

        boolean updated = stationWritePort.updateStationImageUrl(stationId, null, Instant.now(clock));
        if (!updated) {
            throw new DomainException(ChargingErrorCode.STATION_NOT_FOUND);
        }

        if (existing.imageUrl() != null && !existing.imageUrl().isBlank()) {
            try {
                stationImageStoragePort.deleteByPublicUrlIfManaged(existing.imageUrl());
            } catch (RuntimeException ex) {
                log.warn("Failed to delete previous managed station image '{}': {}", existing.imageUrl(), ex.getMessage());
            }
        }
    }
}
