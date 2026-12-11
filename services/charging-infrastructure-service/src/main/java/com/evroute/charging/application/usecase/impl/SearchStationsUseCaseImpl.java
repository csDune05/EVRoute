package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.SearchStationsQuery;
import com.evroute.charging.application.usecase.SearchStationsUseCase;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.PageResult;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.port.out.StationSearchPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class SearchStationsUseCaseImpl implements SearchStationsUseCase {

    private final StationSearchPort stationSearchPort;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public PageResult<StationSummary> execute(SearchStationsQuery query) {
        if (query == null) {
            throw DomainException.invalidField("query", "tham số truy vấn không được rỗng");
        }

        return stationSearchPort.searchStations(
                query.criteria(),
                query.sort(),
                query.page(),
                query.size(),
                Instant.now(clock)
        );
    }
}
