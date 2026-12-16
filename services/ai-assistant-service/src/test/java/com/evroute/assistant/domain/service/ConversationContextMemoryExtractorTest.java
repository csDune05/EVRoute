package com.evroute.assistant.domain.service;

import com.evroute.assistant.common.model.GeoPoint;
import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.enums.MapActionType;
import com.evroute.assistant.domain.enums.MessageRole;
import com.evroute.assistant.domain.model.ChatMessage;
import com.evroute.assistant.domain.model.ClientMapContext;
import com.evroute.assistant.domain.model.MapAction;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ConversationContextMemoryExtractorTest {

    @Test
    void enrich_shouldExtractRecentStationsAndActiveRouteFromStoredMapActions() {
        MapAction routeAction = new MapAction(
                MapActionType.SHOW_EV_TRIP_PLAN,
                "Trip",
                Map.of(
                        "origin", Map.of("latitude", 21.0285, "longitude", 105.8542),
                        "originLabel", "Hoàn Kiếm",
                        "destination", Map.of("latitude", 21.2187, "longitude", 105.8067),
                        "destinationLabel", "Nội Bài",
                        "vehicleProfile", "CAR",
                        "routeObjective", "FASTEST",
                        "vehicleEnergy", Map.of(
                                "batteryCapacityKwh", 41.9,
                                "currentSocPercent", 20.0,
                                "consumptionKwhPer100Km", 15.0
                        )
                )
        );
        MapAction highlightAction = new MapAction(
                MapActionType.HIGHLIGHT_STATIONS,
                "Highlight",
                Map.of(
                        "stations", List.of(
                                Map.of(
                                        "stationId", "11111111-1111-1111-1111-111111111111",
                                        "name", "Trạm Cầu Giấy",
                                        "address", "Cầu Giấy",
                                        "location", Map.of("latitude", 21.03, "longitude", 105.78)
                                )
                        )
                )
        );

        ChatMessage assistantMsg = new ChatMessage(
                UUID.randomUUID(),
                UUID.randomUUID(),
                MessageRole.ASSISTANT,
                "Đã gợi ý trạm",
                List.of(),
                List.of(routeAction, highlightAction),
                List.of(),
                LlmProviderType.GEMINI,
                320,
                Instant.parse("2026-12-16T08:00:00Z")
        );

        ClientMapContext enriched = ConversationContextMemoryExtractor.enrich(
                new ClientMapContext(new GeoPoint(21.02, 105.85), null, null, null),
                List.of(assistantMsg)
        );

        assertThat(enriched.activeRoute()).isNotNull();
        assertThat(enriched.activeRoute().originLabel()).isEqualTo("Hoàn Kiếm");
        assertThat(enriched.activeRoute().destinationLabel()).isEqualTo("Nội Bài");
        assertThat(enriched.activeRoute().currentSocPercent()).isEqualTo(20.0);
        assertThat(enriched.recentStations()).hasSize(1);
        assertThat(enriched.recentStations().getFirst().displayIndex()).isEqualTo(1);
        assertThat(enriched.recentStations().getFirst().stationId()).isEqualTo("11111111-1111-1111-1111-111111111111");
    }
}
