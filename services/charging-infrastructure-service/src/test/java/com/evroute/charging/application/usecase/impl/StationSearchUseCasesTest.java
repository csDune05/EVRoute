package com.evroute.charging.application.usecase.impl;

import com.evroute.charging.application.dto.FindNearbyStationsQuery;
import com.evroute.charging.application.dto.GetStationMapPinsQuery;
import com.evroute.charging.application.dto.SearchStationsQuery;
import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.common.model.GeoPoint;
import com.evroute.charging.common.model.PageMetadata;
import com.evroute.charging.common.model.PageResult;
import com.evroute.charging.domain.model.projection.NearbyStationSummary;
import com.evroute.charging.domain.model.projection.StationMapPinResult;
import com.evroute.charging.domain.model.projection.StationSummary;
import com.evroute.charging.domain.model.valueobject.StationFilterCriteria;
import com.evroute.charging.domain.model.valueobject.StationSort;
import com.evroute.charging.domain.port.out.StationSearchPort;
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
class StationSearchUseCasesTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-08T03:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);

    @Mock
    private StationSearchPort stationSearchPort;

    @Test
    void searchStations_shouldDelegateWithClockInstantAndDefaultCriteria() {
        StationFilterCriteria criteria = StationFilterCriteria.builder().searchQuery("Long Bien").build();
        StationSort sort = StationSort.parse("maxPowerKw,desc");
        SearchStationsQuery query = new SearchStationsQuery(criteria, sort, 1, 50);
        PageResult<StationSummary> expected = new PageResult<>(List.of(), PageMetadata.of(1, 50, 0));
        when(stationSearchPort.searchStations(criteria, sort, 1, 50, FIXED_NOW)).thenReturn(expected);

        SearchStationsUseCaseImpl useCase = new SearchStationsUseCaseImpl(stationSearchPort, FIXED_CLOCK);
        PageResult<StationSummary> actual = useCase.execute(query);

        assertThat(actual).isSameAs(expected);
        verify(stationSearchPort).searchStations(criteria, sort, 1, 50, FIXED_NOW);
    }

    @Test
    void searchStations_shouldRejectOutOfBoundsPaginationAndNullQuery() {
        assertThatThrownBy(() -> new SearchStationsQuery(null, null, -1, 101))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException domainEx = (DomainException) ex;
                    assertThat(domainEx.errorCode()).isEqualTo(CommonErrorCode.INVALID_REQUEST);
                    assertThat(domainEx.violations()).hasSize(2);
                });

        SearchStationsUseCaseImpl useCase = new SearchStationsUseCaseImpl(stationSearchPort, FIXED_CLOCK);
        assertThatThrownBy(() -> useCase.execute(null)).isInstanceOf(DomainException.class);
        verifyNoInteractions(stationSearchPort);
    }

    @Test
    void getStationMapPins_shouldDelegateWithClockInstantAndRejectInvalidLimit() {
        StationFilterCriteria criteria = StationFilterCriteria.builder().build();
        GetStationMapPinsQuery query = new GetStationMapPinsQuery(criteria, 1500);
        StationMapPinResult expected = new StationMapPinResult(List.of(), 0L, false);
        when(stationSearchPort.findMapPins(criteria, 1500, FIXED_NOW)).thenReturn(expected);

        GetStationMapPinsUseCaseImpl useCase = new GetStationMapPinsUseCaseImpl(stationSearchPort, FIXED_CLOCK);
        StationMapPinResult actual = useCase.execute(query);

        assertThat(actual).isSameAs(expected);
        verify(stationSearchPort).findMapPins(criteria, 1500, FIXED_NOW);

        assertThatThrownBy(() -> new GetStationMapPinsQuery(criteria, 2001))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> useCase.execute(null))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void findNearbyStations_shouldDelegateWithOriginRadiusAndClockInstant() {
        GeoPoint origin = new GeoPoint(21.0285, 105.8048);
        StationFilterCriteria criteria = StationFilterCriteria.builder().build();
        FindNearbyStationsQuery query = new FindNearbyStationsQuery(origin, 5000, criteria, 0, 20);
        PageResult<NearbyStationSummary> expected = new PageResult<>(List.of(), PageMetadata.of(0, 20, 0));
        when(stationSearchPort.findNearbyStations(origin, 5000, criteria, 0, 20, FIXED_NOW))
                .thenReturn(expected);

        FindNearbyStationsUseCaseImpl useCase = new FindNearbyStationsUseCaseImpl(stationSearchPort, FIXED_CLOCK);
        PageResult<NearbyStationSummary> actual = useCase.execute(query);

        assertThat(actual).isSameAs(expected);
        verify(stationSearchPort).findNearbyStations(origin, 5000, criteria, 0, 20, FIXED_NOW);
    }

    @Test
    void findNearbyStations_shouldRejectInvalidRadiusAndOrigin() {
        assertThatThrownBy(() -> new FindNearbyStationsQuery(null, 50, null, -1, 101))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).violations()).hasSize(4));

        FindNearbyStationsUseCaseImpl useCase = new FindNearbyStationsUseCaseImpl(stationSearchPort, FIXED_CLOCK);
        assertThatThrownBy(() -> useCase.execute(null)).isInstanceOf(DomainException.class);
        verifyNoInteractions(stationSearchPort);
    }
}
