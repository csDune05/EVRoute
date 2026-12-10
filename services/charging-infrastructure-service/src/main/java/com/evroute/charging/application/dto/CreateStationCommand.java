package com.evroute.charging.application.dto;

import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.domain.model.valueobject.StationWriteSpec;

public record CreateStationCommand(StationWriteSpec spec) {

    public CreateStationCommand {
        if (spec == null) {
            throw DomainException.invalidField("station", "nội dung tạo trạm không được để trống");
        }
    }
}
