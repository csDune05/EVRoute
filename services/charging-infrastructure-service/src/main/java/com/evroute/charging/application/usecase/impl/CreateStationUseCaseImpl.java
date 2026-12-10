package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.CreateStationCommand;
import com.evroute.charging.application.usecase.CreateStationUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.error.ChargingErrorCode;
import com.evroute.charging.domain.model.projection.StationDetail;
import com.evroute.charging.domain.port.out.StationDetailPort;
import com.evroute.charging.domain.port.out.StationWritePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CreateStationUseCaseImpl implements CreateStationUseCase {

    private final StationWritePort stationWritePort;
    private final StationDetailPort stationDetailPort;
    private final Clock clock;

    @Override
    @Transactional
    public StationDetail execute(CreateStationCommand command) {
        if (command == null) {
            throw DomainException.invalidField("station", "nội dung tạo trạm không được để trống");
        }
        Instant now = Instant.now(clock);
        UUID stationId = stationWritePort.createStation(command.spec(), now);
        return stationDetailPort.findStationDetailById(stationId, now)
                .orElseThrow(() -> new DomainException(ChargingErrorCode.STATION_NOT_FOUND));
    }
}
