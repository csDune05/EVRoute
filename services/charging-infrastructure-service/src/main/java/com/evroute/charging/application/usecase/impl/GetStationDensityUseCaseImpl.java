package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.GetStationDensityQuery;
import com.evroute.charging.application.usecase.GetStationDensityUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.model.projection.statistics.StationDensityGrid;
import com.evroute.charging.domain.port.out.StationStatisticsPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class GetStationDensityUseCaseImpl implements GetStationDensityUseCase {

    private final StationStatisticsPort stationStatisticsPort;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public StationDensityGrid execute(GetStationDensityQuery query) {
        if (query == null) {
            throw DomainException.invalidField("query", "tham số truy vấn không được rỗng");
        }

        return stationStatisticsPort.getStationDensity(
                query.boundingBox(),
                query.cellSizeMeters(),
                query.criteria(),
                Instant.now(clock)
        );
    }
}
