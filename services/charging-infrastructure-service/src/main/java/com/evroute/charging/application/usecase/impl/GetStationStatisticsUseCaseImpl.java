package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.GetStationStatisticsQuery;
import com.evroute.charging.application.usecase.GetStationStatisticsUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.model.projection.statistics.StationStatistics;
import com.evroute.charging.domain.port.out.StationStatisticsPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class GetStationStatisticsUseCaseImpl implements GetStationStatisticsUseCase {

    private final StationStatisticsPort stationStatisticsPort;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public StationStatistics execute(GetStationStatisticsQuery query) {
        if (query == null) {
            throw DomainException.invalidField("query", "tham số truy vấn không được rỗng");
        }

        return stationStatisticsPort.getStationStatistics(
                query.groupBy(),
                query.criteria(),
                Instant.now(clock)
        );
    }
}
