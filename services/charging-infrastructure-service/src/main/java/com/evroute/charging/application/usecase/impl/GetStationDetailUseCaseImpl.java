package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.usecase.GetStationDetailUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.port.out.StationDetailPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class GetStationDetailUseCaseImpl implements GetStationDetailUseCase {

    private final StationDetailPort stationDetailPort;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public StationDetail execute(UUID stationId) {
        if (stationId == null) {
            throw DomainException.invalidField("stationId", "tham số stationId là bắt buộc");
        }

        return stationDetailPort.findStationDetailById(stationId, Instant.now(clock))
                .orElseThrow(() -> new DomainException(ChargingErrorCode.STATION_NOT_FOUND));
    }
}
