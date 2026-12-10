package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.usecase.DeactivateStationUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.port.out.StationWritePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeactivateStationUseCaseImpl implements DeactivateStationUseCase {

    private final StationWritePort stationWritePort;
    private final Clock clock;

    @Override
    @Transactional
    public void execute(UUID stationId) {
        if (stationId == null) {
            throw DomainException.invalidField("stationId", "tham số stationId là bắt buộc");
        }
        boolean deactivated = stationWritePort.deactivateStation(stationId, Instant.now(clock));
        if (!deactivated) {
            throw new DomainException(ChargingErrorCode.STATION_NOT_FOUND);
        }
    }
}
