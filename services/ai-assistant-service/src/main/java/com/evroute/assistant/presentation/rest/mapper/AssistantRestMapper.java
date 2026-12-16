package com.evroute.assistant.presentation.rest.mapper;

import com.evroute.assistant.common.model.GeoPoint;
import com.evroute.assistant.domain.model.ActiveRouteContext;
import com.evroute.assistant.domain.model.AssistantReply;
import com.evroute.assistant.domain.model.ChatMessage;
import com.evroute.assistant.domain.model.ClientMapContext;
import com.evroute.assistant.domain.model.Conversation;
import com.evroute.assistant.domain.model.ConversationDetail;
import com.evroute.assistant.domain.model.GuestHistoryTurn;
import com.evroute.assistant.domain.model.HealthStatus;
import com.evroute.assistant.domain.model.MapAction;
import com.evroute.assistant.domain.model.RecentStationReference;
import com.evroute.assistant.domain.model.ToolTrace;
import com.evroute.assistant.presentation.rest.dto.request.ActiveRouteContextRequest;
import com.evroute.assistant.presentation.rest.dto.request.ClientMapContextRequest;
import com.evroute.assistant.presentation.rest.dto.request.GeoPointRequest;
import com.evroute.assistant.presentation.rest.dto.request.GuestHistoryTurnRequest;
import com.evroute.assistant.presentation.rest.dto.request.RecentStationReferenceRequest;
import com.evroute.assistant.presentation.rest.dto.response.AssistantChatResponse;
import com.evroute.assistant.presentation.rest.dto.response.ConversationDetailResponse;
import com.evroute.assistant.presentation.rest.dto.response.ConversationMessageResponse;
import com.evroute.assistant.presentation.rest.dto.response.ConversationSummaryResponse;
import com.evroute.assistant.presentation.rest.dto.response.HealthResponse;
import com.evroute.assistant.presentation.rest.dto.response.MapActionResponse;
import com.evroute.assistant.presentation.rest.dto.response.ToolTraceResponse;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class AssistantRestMapper {

    public HealthResponse toHealthResponse(HealthStatus status) {
        List<String> providers = status.configuredProviders().stream()
                .map(Enum::name)
                .toList();

        return new HealthResponse(
                status.status(),
                status.service(),
                providers,
                status.timestamp()
        );
    }

    public ClientMapContext toClientMapContext(ClientMapContextRequest request) {
        if (request == null) {
            return null;
        }

        return new ClientMapContext(
                toGeoPoint(request.userLocation()),
                toGeoPoint(request.viewportCenter()),
                request.viewportBbox(),
                request.selectedStationId(),
                toActiveRouteContext(request.activeRoute()),
                toRecentStations(request.recentStations())
        );
    }

    private static ActiveRouteContext toActiveRouteContext(ActiveRouteContextRequest req) {
        if (req == null) {
            return null;
        }

        return new ActiveRouteContext(
                toGeoPoint(req.origin()),
                req.originLabel(),
                toGeoPoint(req.destination()),
                req.destinationLabel(),
                req.vehicleProfile(),
                req.routeObjective(),
                req.batteryCapacityKwh(),
                req.currentSocPercent(),
                req.minArrivalSocPercent(),
                req.targetChargeSocPercent(),
                req.consumptionKwhPer100Km(),
                req.maxVehicleChargePowerKw()
        );
    }

    private static List<RecentStationReference> toRecentStations(List<RecentStationReferenceRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }

        List<RecentStationReference> result = new ArrayList<>(requests.size());
        int fallbackIdx = 1;
        for (RecentStationReferenceRequest item : requests) {
            if (item == null || item.stationId() == null || item.stationId().isBlank()
                    || item.name() == null || item.name().isBlank()) {
                continue;
            }
            int idx = item.displayIndex() != null && item.displayIndex() > 0 ? item.displayIndex() : fallbackIdx;
            result.add(new RecentStationReference(
                    idx,
                    item.stationId().trim(),
                    item.name().trim(),
                    item.address(),
                    item.latitude(),
                    item.longitude()
            ));
            fallbackIdx++;
        }

        return List.copyOf(result);
    }

    public List<GuestHistoryTurn> toGuestHistory(List<GuestHistoryTurnRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return List.of();
        }
        return requests.stream()
                .map(item -> new GuestHistoryTurn(item.role(), item.content()))
                .toList();
    }

    public AssistantChatResponse toChatResponse(AssistantReply reply) {
        return new AssistantChatResponse(
                reply.conversationId(),
                reply.messageId(),
                reply.reply(),
                toToolTraces(reply.toolTraces()),
                toMapActions(reply.mapActions()),
                reply.suggestedFollowUps(),
                reply.providerUsed() != null ? reply.providerUsed().name() : null,
                reply.latencyMs(),
                reply.createdAt()
        );
    }

    public ConversationSummaryResponse toConversationSummary(Conversation conversation) {
        return new ConversationSummaryResponse(
                conversation.id(),
                conversation.title(),
                conversation.lastMessagePreview(),
                conversation.createdAt(),
                conversation.updatedAt()
        );
    }

    public ConversationDetailResponse toConversationDetail(ConversationDetail detail) {
        Conversation conv = detail.conversation();
        List<ConversationMessageResponse> messages = detail.messages().stream()
                .map(this::toConversationMessage)
                .toList();

        return new ConversationDetailResponse(
                conv.id(),
                conv.title(),
                messages,
                conv.createdAt(),
                conv.updatedAt()
        );
    }

    private ConversationMessageResponse toConversationMessage(ChatMessage msg) {
        return new ConversationMessageResponse(
                msg.id(),
                msg.role().name(),
                msg.content(),
                toToolTraces(msg.toolTraces()),
                toMapActions(msg.mapActions()),
                msg.suggestedFollowUps(),
                msg.providerUsed() != null ? msg.providerUsed().name() : null,
                msg.latencyMs(),
                msg.createdAt()
        );
    }

    private List<ToolTraceResponse> toToolTraces(List<ToolTrace> traces) {
        return traces.stream()
                .map(trace -> new ToolTraceResponse(trace.toolName(), trace.summary(), trace.succeeded()))
                .toList();
    }

    private List<MapActionResponse> toMapActions(List<MapAction> actions) {
        return actions.stream()
                .map(action -> new MapActionResponse(action.type().name(), action.label(), action.payload()))
                .toList();
    }

    private static GeoPoint toGeoPoint(GeoPointRequest req) {
        if (req == null || req.latitude() == null || req.longitude() == null) {
            return null;
        }
        return new GeoPoint(req.latitude(), req.longitude());
    }
}
