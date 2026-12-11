package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.GetStationMapPinsQuery;
import com.evroute.charging.application.usecase.GetStationMapPinsUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.model.projection.StationMapPinResult;
import com.evroute.charging.domain.port.out.StationSearchPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class GetStationMapPinsUseCaseImpl implements GetStationMapPinsUseCase {

    private final StationSearchPort stationSearchPort;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public StationMapPinResult execute(GetStationMapPinsQuery query) {
        if (query == null) {
            throw DomainException.invalidField("query", "tham số truy vấn không được rỗng");
        }

        return stationSearchPort.findMapPins(
                query.criteria(),
                query.limit(),
                Instant.now(clock)
        );
    }
}
