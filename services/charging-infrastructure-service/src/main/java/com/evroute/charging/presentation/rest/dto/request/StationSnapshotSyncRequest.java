package com.evroute.charging.presentation.rest.dto.request;

import com.evroute.charging.common.constants.ChargingQueryLimits;
import com.evroute.charging.domain.enums.StationStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.Set;

@Schema(description = "Tham số tùy chọn khi kích hoạt đồng bộ toàn bộ snapshot trạm lên Kafka qua Outbox.")
public record StationSnapshotSyncRequest(
        @Schema(description = "Tùy chọn lọc trạng thái trạm cần đẩy snapshot; bỏ trống để đồng bộ toàn bộ.")
        Set<StationStatus> statuses,

        @Schema(description = "Có đồng thời đẩy sự kiện STATION_AVAILABILITY_CHANGED hay không.", example = "true")
        Boolean includeAvailability,

        @Min(value = ChargingQueryLimits.MIN_SNAPSHOT_BATCH_SIZE,
                message = "batchSize phải nằm trong khoảng [50, 500]")
        @Max(value = ChargingQueryLimits.MAX_SNAPSHOT_BATCH_SIZE,
                message = "batchSize phải nằm trong khoảng [50, 500]")
        @Schema(description = "Kích thước mỗi lô đọc và ghi vào bảng outbox_events (50..500).", example = "200")
        Integer batchSize
) {
}
