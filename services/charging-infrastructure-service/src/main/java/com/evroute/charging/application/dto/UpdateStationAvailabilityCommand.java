package com.evroute.charging.application.dto;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.model.valueobject.StationAvailabilityPatchSpec;

import java.util.UUID;

public record UpdateStationAvailabilityCommand(
        UUID stationId,
        StationAvailabilityPatchSpec patch
) {

    public UpdateStationAvailabilityCommand {
        if (stationId == null) {
            throw DomainException.invalidField("stationId", "tham số stationId là bắt buộc");
        }
        if (patch == null) {
            throw DomainException.invalidField("availability", "nội dung cập nhật khả dụng không được để trống");
        }
    }
}
