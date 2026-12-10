package com.evroute.charging.application.dto;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.model.valueobject.StationWriteSpec;

import java.util.UUID;

public record UpdateStationCommand(UUID stationId, StationWriteSpec spec) {

    public UpdateStationCommand {
        if (stationId == null) {
            throw DomainException.invalidField("stationId", "tham số stationId là bắt buộc");
        }
        if (spec == null) {
            throw DomainException.invalidField("station", "nội dung cập nhật trạm không được để trống");
        }
    }
}
