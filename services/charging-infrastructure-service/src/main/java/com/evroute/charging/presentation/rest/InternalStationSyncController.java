package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.dto.PublishStationsSnapshotCommand;
import com.evroute.charging.application.usecase.PublishStationsSnapshotUseCase;
import com.evroute.charging.common.constants.ChargingQueryLimits;
import com.evroute.charging.domain.model.projection.StationSnapshotSyncResult;
import com.evroute.charging.presentation.rest.dto.request.StationSnapshotSyncRequest;
import com.evroute.charging.presentation.rest.dto.response.StationSnapshotSyncResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/sync/stations")
@RequiredArgsConstructor
public class InternalStationSyncController {

    private final PublishStationsSnapshotUseCase publishStationsSnapshotUseCase;

    @PostMapping("/publish-all")
    public ResponseEntity<StationSnapshotSyncResponse> publishAllStationsSnapshot(
            @Valid @RequestBody(required = false) StationSnapshotSyncRequest request
    ) {
        PublishStationsSnapshotCommand command = toCommand(request);
        StationSnapshotSyncResult result = publishStationsSnapshotUseCase.execute(command);

        return ResponseEntity.accepted().body(StationSnapshotSyncResponse.from(result));
    }

    private static PublishStationsSnapshotCommand toCommand(StationSnapshotSyncRequest request) {
        if (request == null) {
            return PublishStationsSnapshotCommand.defaults();
        }

        boolean includeAvailability = request.includeAvailability() == null || request.includeAvailability();
        int batchSize = request.batchSize() != null
                ? request.batchSize()
                : ChargingQueryLimits.DEFAULT_SNAPSHOT_BATCH_SIZE;

        return new PublishStationsSnapshotCommand(request.statuses(), includeAvailability, batchSize);
    }
}
