package com.evroute.charging.application.dto;

import com.evroute.charging.common.constants.ChargingQueryLimits;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.enums.StationStatus;

import java.util.Set;

public record PublishStationsSnapshotCommand(
        Set<StationStatus> statuses,
        boolean includeAvailability,
        int batchSize
) {

    public PublishStationsSnapshotCommand {
        statuses = statuses == null ? Set.of() : Set.copyOf(statuses);

        if (batchSize < ChargingQueryLimits.MIN_SNAPSHOT_BATCH_SIZE
                || batchSize > ChargingQueryLimits.MAX_SNAPSHOT_BATCH_SIZE) {
            throw DomainException.invalidField(
                    "batchSize",
                    "phải nằm trong khoảng [" + ChargingQueryLimits.MIN_SNAPSHOT_BATCH_SIZE
                            + ", " + ChargingQueryLimits.MAX_SNAPSHOT_BATCH_SIZE + "]"
            );
        }
    }

    public static PublishStationsSnapshotCommand defaults() {
        return new PublishStationsSnapshotCommand(
                Set.of(),
                true,
                ChargingQueryLimits.DEFAULT_SNAPSHOT_BATCH_SIZE
        );
    }
}
