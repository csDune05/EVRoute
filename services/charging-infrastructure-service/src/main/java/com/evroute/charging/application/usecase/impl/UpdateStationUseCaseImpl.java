package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.UpdateStationCommand;
import com.evroute.charging.application.usecase.UpdateStationUseCase;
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

@Service
@RequiredArgsConstructor
public class UpdateStationUseCaseImpl implements UpdateStationUseCase {

    private final StationWritePort stationWritePort;
    private final StationDetailPort stationDetailPort;
    private final Clock clock;

    @Override
    @Transactional
    public StationDetail execute(UpdateStationCommand command) {
        if (command == null) {
            throw DomainException.invalidField("station", "nội dung cập nhật trạm không được để trống");
        }
        Instant now = Instant.now(clock);
        boolean updated = stationWritePort.updateStation(command.stationId(), command.spec(), now);
        if (!updated) {
            throw new DomainException(ChargingErrorCode.STATION_NOT_FOUND);
        }
        return stationDetailPort.findStationDetailById(command.stationId(), now)
                .orElseThrow(() -> new DomainException(ChargingErrorCode.STATION_NOT_FOUND));
    }
}
