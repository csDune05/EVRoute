package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.FindNearbyStationsQuery;
import com.evroute.charging.application.usecase.FindNearbyStationsUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.PageResult;
import com.evroute.charging.domain.model.projection.NearbyStationSummary;
import com.evroute.charging.domain.port.out.StationSearchPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class FindNearbyStationsUseCaseImpl implements FindNearbyStationsUseCase {

    private final StationSearchPort stationSearchPort;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public PageResult<NearbyStationSummary> execute(FindNearbyStationsQuery query) {
        if (query == null) {
            throw DomainException.invalidField("query", "tham số truy vấn không được rỗng");
        }

        return stationSearchPort.findNearbyStations(
                query.origin(),
                query.radiusMeters(),
                query.criteria(),
                query.page(),
                query.size(),
                Instant.now(clock)
        );
    }
}
