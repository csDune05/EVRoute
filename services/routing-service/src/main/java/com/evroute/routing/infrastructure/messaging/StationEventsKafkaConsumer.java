package com.evroute.routing.infrastructure.messaging;

import com.evroute.routing.application.usecase.SyncStationAvailabilityUseCase;
import com.evroute.routing.application.usecase.SyncStationProfileUseCase;
import com.evroute.routing.common.constants.TraceConstants;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.domain.enums.StationSyncOutcome;
import com.evroute.routing.domain.model.valueobject.StationAvailabilitySyncPayload;
import com.evroute.routing.domain.model.valueobject.StationProfileSyncPayload;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.MDC;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;

import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class StationEventsKafkaConsumer {

    private static final String HEADER_EVENT_ID = "eventId";

    private final StationEventPayloadMapper payloadMapper;
    private final SyncStationProfileUseCase syncStationProfileUseCase;
    private final SyncStationAvailabilityUseCase syncStationAvailabilityUseCase;

    @KafkaListener(
            topics = "${evroute.routing.kafka.station-profile-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onStationProfileChanged(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) {
        String traceId = resolveTraceId(record);
        MDC.put(TraceConstants.MDC_TRACE_ID_KEY, traceId);

        try {
            StationProfileSyncPayload payload = parseProfileOrAckInvalid(record, acknowledgment);
            if (payload == null) {
                return;
            }

            StationSyncOutcome outcome = syncStationProfileUseCase.execute(payload);
            acknowledgment.acknowledge();
            log.info(
                    "Processed station-profile event [stationId={}, eventId={}, outcome={}, partition={}, offset={}]",
                    payload.stationId(),
                    payload.eventId(),
                    outcome,
                    record.partition(),
                    record.offset()
            );
        } finally {
            MDC.remove(TraceConstants.MDC_TRACE_ID_KEY);
        }
    }

    @KafkaListener(
            topics = "${evroute.routing.kafka.station-availability-topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onStationAvailabilityChanged(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) {
        String traceId = resolveTraceId(record);
        MDC.put(TraceConstants.MDC_TRACE_ID_KEY, traceId);

        try {
            StationAvailabilitySyncPayload payload = parseAvailabilityOrAckInvalid(record, acknowledgment);
            if (payload == null) {
                return;
            }

            StationSyncOutcome outcome = syncStationAvailabilityUseCase.execute(payload);
            acknowledgment.acknowledge();
            log.info(
                    "Processed station-availability event [stationId={}, eventId={}, outcome={}, partition={}, offset={}]",
                    payload.stationId(),
                    payload.eventId(),
                    outcome,
                    record.partition(),
                    record.offset()
            );
        } finally {
            MDC.remove(TraceConstants.MDC_TRACE_ID_KEY);
        }
    }

    private StationProfileSyncPayload parseProfileOrAckInvalid(
            ConsumerRecord<String, String> record,
            Acknowledgment acknowledgment
    ) {
        try {
            return payloadMapper.parseProfileEvent(record.value());
        } catch (JacksonException | DomainException ex) {
            log.error(
                    "Skipping invalid station-profile message [topic={}, partition={}, offset={}, key={}]: {}",
                    record.topic(),
                    record.partition(),
                    record.offset(),
                    record.key(),
                    ex.getMessage()
            );
            acknowledgment.acknowledge();
            return null;
        }
    }

    private StationAvailabilitySyncPayload parseAvailabilityOrAckInvalid(
            ConsumerRecord<String, String> record,
            Acknowledgment acknowledgment
    ) {
        try {
            return payloadMapper.parseAvailabilityEvent(record.value());
        } catch (JacksonException | DomainException ex) {
            log.error(
                    "Skipping invalid station-availability message [topic={}, partition={}, offset={}, key={}]: {}",
                    record.topic(),
                    record.partition(),
                    record.offset(),
                    record.key(),
                    ex.getMessage()
            );
            acknowledgment.acknowledge();
            return null;
        }
    }

    private static String resolveTraceId(ConsumerRecord<String, String> record) {
        Header header = record.headers().lastHeader(HEADER_EVENT_ID);
        if (header != null && header.value() != null) {
            String value = new String(header.value(), StandardCharsets.UTF_8).trim();
            if (TraceConstants.isValidTraceId(value)) {
                return value;
            }
        }

        return TraceConstants.generateTraceId();
    }
}
