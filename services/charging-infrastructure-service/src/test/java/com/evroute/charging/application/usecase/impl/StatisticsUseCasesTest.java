package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.GetStationDensityQuery;
import com.evroute.charging.application.dto.GetStationStatisticsQuery;
import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.BoundingBox;
import com.evroute.charging.domain.enums.StationStatisticDimension;
import com.evroute.charging.domain.model.projection.statistics.StationDensityGrid;
import com.evroute.charging.domain.model.projection.statistics.StationStatistics;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.domain.port.out.StationStatisticsPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatisticsUseCasesTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-08T03:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);

    @Mock
    private StationStatisticsPort stationStatisticsPort;

    @Test
    void getStationStatistics_shouldDelegateWithClockInstant() {
        StationFilterCriteria criteria = StationFilterCriteria.builder().build();
        GetStationStatisticsQuery query = new GetStationStatisticsQuery(
                StationStatisticDimension.OPERATOR, criteria
        );
        StationStatistics expected = new StationStatistics(
                StationStatisticDimension.OPERATOR, 100L, 120L, List.of(), FIXED_NOW
        );
        when(stationStatisticsPort.getStationStatistics(
                StationStatisticDimension.OPERATOR, criteria, FIXED_NOW
        )).thenReturn(expected);

        GetStationStatisticsUseCaseImpl useCase =
                new GetStationStatisticsUseCaseImpl(stationStatisticsPort, FIXED_CLOCK);
        StationStatistics actual = useCase.execute(query);

        assertThat(actual).isSameAs(expected);
        verify(stationStatisticsPort).getStationStatistics(
                StationStatisticDimension.OPERATOR, criteria, FIXED_NOW
        );
    }

    @Test
    void getStationStatistics_shouldRejectNullGroupByAndNullQuery() {
        assertThatThrownBy(() -> new GetStationStatisticsQuery(null, null))
                .isInstanceOf(DomainException.class)
                .extracting(ex -> ((DomainException) ex).errorCode())
                .isEqualTo(CommonErrorCode.INVALID_REQUEST);

        GetStationStatisticsUseCaseImpl useCase =
                new GetStationStatisticsUseCaseImpl(stationStatisticsPort, FIXED_CLOCK);
        assertThatThrownBy(() -> useCase.execute(null)).isInstanceOf(DomainException.class);
        verifyNoInteractions(stationStatisticsPort);
    }

    @Test
    void getStationDensity_shouldDelegateWithBoundingBoxCellSizeAndClockInstant() {
        BoundingBox bbox = new BoundingBox(105.70, 20.90, 106.00, 21.20);
        StationFilterCriteria criteria = StationFilterCriteria.builder().boundingBox(bbox).build();
        GetStationDensityQuery query = new GetStationDensityQuery(bbox, 1000, criteria);
        StationDensityGrid expected = new StationDensityGrid(bbox, 1000, 0L, List.of(), FIXED_NOW);
        when(stationStatisticsPort.getStationDensity(bbox, 1000, criteria, FIXED_NOW)).thenReturn(expected);

        GetStationDensityUseCaseImpl useCase =
                new GetStationDensityUseCaseImpl(stationStatisticsPort, FIXED_CLOCK);
        StationDensityGrid actual = useCase.execute(query);

        assertThat(actual).isSameAs(expected);
        verify(stationStatisticsPort).getStationDensity(bbox, 1000, criteria, FIXED_NOW);
    }

    @Test
    void getStationDensity_shouldRejectMissingBboxAndOutOfBoundsCellSize() {
        assertThatThrownBy(() -> new GetStationDensityQuery(null, 100, null))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).violations()).hasSize(2));

        GetStationDensityUseCaseImpl useCase =
                new GetStationDensityUseCaseImpl(stationStatisticsPort, FIXED_CLOCK);
        assertThatThrownBy(() -> useCase.execute(null)).isInstanceOf(DomainException.class);
        verifyNoInteractions(stationStatisticsPort);
    }
}
