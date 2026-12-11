package com.evroute.charging.presentation.rest.dto.response;

import com.evroute.charging.domain.enums.OutboxDeliveryMode;
import com.evroute.charging.domain.model.projection.StationSnapshotSyncResult;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Kết quả ghi nhận đồng bộ toàn bộ snapshot trạm vào bảng Transactional Outbox.")
public record StationSnapshotSyncResponse(
        @Schema(description = "UUID định danh phiên đồng bộ snapshot.")
        UUID syncId,

        @Schema(description = "Tổng số trạm đã được đưa vào Outbox.", example = "1460")
        long stationsEnqueued,

        @Schema(description = "Tổng số sự kiện STATION_PROFILE_CHANGED đã ghi vào Outbox.", example = "1460")
        long profileEventsEnqueued,

        @Schema(description = "Tổng số sự kiện STATION_AVAILABILITY_CHANGED đã ghi vào Outbox.", example = "1460")
        long availabilityEventsEnqueued,

        @Schema(description = "Cơ chế phát sự kiện Kafka.", example = "TRANSACTIONAL_OUTBOX")
        OutboxDeliveryMode outboxDeliveryMode,

        @Schema(description = "Thời điểm ghi nhận yêu cầu đồng bộ.")
        Instant requestedAt
) {

    public static StationSnapshotSyncResponse from(StationSnapshotSyncResult result) {
        return new StationSnapshotSyncResponse(
                result.syncId(),
                result.stationsEnqueued(),
                result.profileEventsEnqueued(),
                result.availabilityEventsEnqueued(),
                result.outboxDeliveryMode(),
                result.requestedAt()
        );
    }
}
