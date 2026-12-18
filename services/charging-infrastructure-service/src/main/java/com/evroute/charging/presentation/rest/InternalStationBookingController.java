package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.usecase.GetStationBookingSnapshotUseCase;
import com.evroute.charging.domain.model.projection.StationBookingSnapshot;
import com.evroute.charging.presentation.rest.dto.response.StationBookingSnapshotResponse;
import com.evroute.charging.presentation.rest.mapper.StationRestMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/internal/v1/stations")
@RequiredArgsConstructor
public class InternalStationBookingController {

    private final GetStationBookingSnapshotUseCase getStationBookingSnapshotUseCase;
    private final StationRestMapper stationRestMapper;

    @GetMapping("/{stationId}/booking-snapshot")
    public StationBookingSnapshotResponse getStationBookingSnapshot(@PathVariable UUID stationId) {
        StationBookingSnapshot snapshot = getStationBookingSnapshotUseCase.execute(stationId);

        return stationRestMapper.toStationBookingSnapshotResponse(snapshot);
    }
}
