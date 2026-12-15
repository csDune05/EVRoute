package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.UploadStationImageCommand;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.projection.StationImageSnapshot;
import com.evroute.charging.domain.model.valueobject.StationImageUploadSpec;
import com.evroute.charging.domain.port.out.StationImageStoragePort;
import com.evroute.charging.domain.port.out.StationWritePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UploadAndDeleteStationImageUseCaseTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-15T10:00:00Z");
    private static final byte[] PNG_BYTES = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    @Mock
    private StationWritePort stationWritePort;

    @Mock
    private StationImageStoragePort stationImageStoragePort;

    private UploadStationImageUseCaseImpl uploadUseCase;
    private DeleteStationImageUseCaseImpl deleteUseCase;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        uploadUseCase = new UploadStationImageUseCaseImpl(stationWritePort, stationImageStoragePort, clock);
        deleteUseCase = new DeleteStationImageUseCaseImpl(stationWritePort, stationImageStoragePort, clock);
    }

    @Test
    void upload_shouldUploadUpdateDbAndCleanUpPreviousManagedImage() {
        UUID stationId = UUID.randomUUID();
        String oldUrl = "http://localhost:8080/media/stations/" + stationId + "/old.png";
        String newUrl = "http://localhost:8080/media/stations/" + stationId + "/new.png";

        when(stationWritePort.findStationImageSnapshot(stationId))
                .thenReturn(Optional.of(new StationImageSnapshot(stationId, oldUrl)));
        when(stationImageStoragePort.uploadStationImage(eq(stationId), any(), eq("image/png"), eq("png")))
                .thenReturn(newUrl);
        when(stationWritePort.updateStationImageUrl(stationId, newUrl, FIXED_NOW)).thenReturn(true);

        StationImageSnapshot result = uploadUseCase.execute(
                new UploadStationImageCommand(stationId, StationImageUploadSpec.of(PNG_BYTES, "image/png"))
        );

        assertThat(result.stationId()).isEqualTo(stationId);
        assertThat(result.imageUrl()).isEqualTo(newUrl);
        verify(stationImageStoragePort).deleteByPublicUrlIfManaged(oldUrl);
    }

    @Test
    void upload_shouldRejectMissingStationBeforeUploadingToMinio() {
        UUID stationId = UUID.randomUUID();
        when(stationWritePort.findStationImageSnapshot(stationId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> uploadUseCase.execute(
                new UploadStationImageCommand(stationId, StationImageUploadSpec.of(PNG_BYTES, "image/png"))
        ))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(ChargingErrorCode.STATION_NOT_FOUND));

        verify(stationImageStoragePort, never()).uploadStationImage(any(), any(), any(), any());
    }

    @Test
    void upload_shouldCleanUpNewlyUploadedImageWhenDbUpdateFails() {
        UUID stationId = UUID.randomUUID();
        String newUrl = "http://localhost:8080/media/stations/" + stationId + "/orphan.png";

        when(stationWritePort.findStationImageSnapshot(stationId))
                .thenReturn(Optional.of(new StationImageSnapshot(stationId, null)));
        when(stationImageStoragePort.uploadStationImage(eq(stationId), any(), eq("image/png"), eq("png")))
                .thenReturn(newUrl);
        when(stationWritePort.updateStationImageUrl(stationId, newUrl, FIXED_NOW))
                .thenThrow(new IllegalStateException("DB failure"));

        assertThatThrownBy(() -> uploadUseCase.execute(
                new UploadStationImageCommand(stationId, StationImageUploadSpec.of(PNG_BYTES, "image/png"))
        )).isInstanceOf(IllegalStateException.class);

        verify(stationImageStoragePort).deleteByPublicUrlIfManaged(newUrl);
    }

    @Test
    void delete_shouldClearDbUrlAndDeleteManagedObject() {
        UUID stationId = UUID.randomUUID();
        String existingUrl = "http://localhost:8080/media/stations/" + stationId + "/pic.png";

        when(stationWritePort.findStationImageSnapshot(stationId))
                .thenReturn(Optional.of(new StationImageSnapshot(stationId, existingUrl)));
        when(stationWritePort.updateStationImageUrl(stationId, null, FIXED_NOW)).thenReturn(true);

        deleteUseCase.execute(stationId);

        verify(stationWritePort).updateStationImageUrl(stationId, null, FIXED_NOW);
        verify(stationImageStoragePort).deleteByPublicUrlIfManaged(existingUrl);
    }
}

