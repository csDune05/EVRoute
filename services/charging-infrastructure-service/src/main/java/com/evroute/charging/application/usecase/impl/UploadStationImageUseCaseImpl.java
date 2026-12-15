package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.UploadStationImageCommand;
import com.evroute.charging.application.usecase.UploadStationImageUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.projection.StationImageSnapshot;
import com.evroute.charging.domain.model.valueobject.StationImageUploadSpec;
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
public class UploadStationImageUseCaseImpl implements UploadStationImageUseCase {

    private final StationWritePort stationWritePort;
    private final StationImageStoragePort stationImageStoragePort;
    private final Clock clock;

    // Intentionally NOT @Transactional: MinIO network upload must stay outside DB transactions.
    @Override
    public StationImageSnapshot execute(UploadStationImageCommand command) {
        UUID stationId = command.stationId();
        StationImageSnapshot existing = stationWritePort.findStationImageSnapshot(stationId)
                .orElseThrow(() -> new DomainException(ChargingErrorCode.STATION_NOT_FOUND));

        StationImageUploadSpec image = command.image();
        String newImageUrl = stationImageStoragePort.uploadStationImage(
                stationId,
                image.content(),
                image.contentType(),
                image.extension()
        );

        boolean updated;
        try {
            updated = stationWritePort.updateStationImageUrl(stationId, newImageUrl, Instant.now(clock));
        } catch (RuntimeException ex) {
            cleanupUploadedImageSafely(newImageUrl);
            throw ex;
        }

        if (!updated) {
            cleanupUploadedImageSafely(newImageUrl);
            throw new DomainException(ChargingErrorCode.STATION_NOT_FOUND);
        }

        String previousImageUrl = existing.imageUrl();
        if (previousImageUrl != null && !previousImageUrl.equals(newImageUrl)) {
            cleanupUploadedImageSafely(previousImageUrl);
        }

        return new StationImageSnapshot(stationId, newImageUrl);
    }

    private void cleanupUploadedImageSafely(String imageUrl) {
        try {
            stationImageStoragePort.deleteByPublicUrlIfManaged(imageUrl);
        } catch (RuntimeException ex) {
            log.warn("Failed to clean up managed station image '{}': {}", imageUrl, ex.getMessage());
        }
    }
}
