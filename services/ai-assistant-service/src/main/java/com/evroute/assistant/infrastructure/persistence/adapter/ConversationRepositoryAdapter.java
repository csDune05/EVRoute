package com.evroute.assistant.infrastructure.persistence.adapter;

import com.evroute.assistant.domain.enums.LlmProviderType;
import com.evroute.assistant.domain.enums.MapActionType;
import com.evroute.assistant.domain.enums.MessageRole;
import com.evroute.assistant.domain.model.ChatMessage;
import com.evroute.assistant.domain.model.Conversation;
import com.evroute.assistant.domain.model.MapAction;
import com.evroute.assistant.domain.model.ToolTrace;
import com.evroute.assistant.domain.port.out.ConversationRepositoryPort;
import com.evroute.assistant.infrastructure.persistence.entity.ChatMessageJpaEntity;
import com.evroute.assistant.infrastructure.persistence.entity.ConversationJpaEntity;
import com.evroute.assistant.infrastructure.persistence.repository.ChatMessageJpaRepository;
import com.evroute.assistant.infrastructure.persistence.repository.ConversationJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class ConversationRepositoryAdapter implements ConversationRepositoryPort {

    private final ConversationJpaRepository conversationRepository;
    private final ChatMessageJpaRepository chatMessageRepository;

    @Override
    @Transactional
    public Conversation createConversation(Conversation conversation) {
        ConversationJpaEntity entity = new ConversationJpaEntity(
                conversation.id(),
                conversation.userId(),
                conversation.title(),
                conversation.lastMessagePreview(),
                conversation.createdAt(),
                conversation.updatedAt()
        );
        return toDomain(conversationRepository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Conversation> findConversationByIdAndUserId(UUID conversationId, UUID userId) {
        return conversationRepository.findByIdAndUserId(conversationId, userId)
                .map(ConversationRepositoryAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Conversation> findRecentConversationsByUserId(UUID userId, int limit) {
        return conversationRepository.findByUserIdOrderByUpdatedAtDesc(userId, PageRequest.of(0, limit))
                .stream()
                .map(ConversationRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatMessage> findMessagesByConversationId(UUID conversationId) {
        return chatMessageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId)
                .stream()
                .map(ConversationRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public void appendTurnAndUpdateConversation(
            UUID conversationId,
            UUID userId,
            ChatMessage userMessage,
            ChatMessage assistantMessage,
            String lastMessagePreview
    ) {
        ConversationJpaEntity conversation = conversationRepository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new IllegalStateException(
                        "Conversation not found for persistence: " + conversationId
                ));

        chatMessageRepository.save(toEntity(userMessage));
        chatMessageRepository.save(toEntity(assistantMessage));
        conversation.recordLatestActivity(lastMessagePreview, assistantMessage.createdAt());
        conversationRepository.save(conversation);
    }

    @Override
    @Transactional
    public boolean deleteConversationByIdAndUserId(UUID conversationId, UUID userId) {
        return conversationRepository.deleteByIdAndUserId(conversationId, userId) > 0;
    }

    private static Conversation toDomain(ConversationJpaEntity entity) {
        return new Conversation(
                entity.getId(),
                entity.getUserId(),
                entity.getTitle(),
                entity.getLastMessagePreview(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private static ChatMessageJpaEntity toEntity(ChatMessage message) {
        List<Map<String, Object>> traceMaps = message.toolTraces().stream()
                .map(ConversationRepositoryAdapter::toTraceMap)
                .toList();
        List<Map<String, Object>> actionMaps = message.mapActions().stream()
                .map(ConversationRepositoryAdapter::toActionMap)
                .toList();

        return new ChatMessageJpaEntity(
                message.id(),
                message.conversationId(),
                message.role().name(),
                message.content(),
                traceMaps,
                actionMaps,
                message.suggestedFollowUps(),
                message.providerUsed() != null ? message.providerUsed().name() : null,
                message.latencyMs(),
                message.createdAt()
        );
    }

    private static ChatMessage toDomain(ChatMessageJpaEntity entity) {
        List<ToolTrace> traces = entity.getToolTracesJson() == null
                ? List.of()
                : entity.getToolTracesJson().stream()
                .map(ConversationRepositoryAdapter::fromTraceMap)
                .toList();
        List<MapAction> actions = entity.getMapActionsJson() == null
                ? List.of()
                : entity.getMapActionsJson().stream()
                .map(ConversationRepositoryAdapter::fromActionMap)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .toList();
        LlmProviderType provider = parseProvider(entity.getProviderUsed());

        return new ChatMessage(
                entity.getId(),
                entity.getConversationId(),
                MessageRole.valueOf(entity.getRole()),
                entity.getContent(),
                traces,
                actions,
                entity.getSuggestedFollowUpsJson(),
                provider,
                entity.getLatencyMs(),
                entity.getCreatedAt()
        );
    }

    private static Map<String, Object> toTraceMap(ToolTrace trace) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("toolName", trace.toolName());
        map.put("summary", trace.summary());
        map.put("succeeded", trace.succeeded());
        return map;
    }

    private static ToolTrace fromTraceMap(Map<String, Object> map) {
        String toolName = String.valueOf(map.getOrDefault("toolName", "tool"));
        String summary = String.valueOf(map.getOrDefault("summary", ""));
        boolean succeeded = Boolean.TRUE.equals(map.get("succeeded"));
        return new ToolTrace(toolName, summary, succeeded);
    }

    private static Map<String, Object> toActionMap(MapAction action) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("type", action.type().name());
        map.put("label", action.label());
        map.put("payload", action.payload());
        return map;
    }

    @SuppressWarnings("unchecked")
    private static Optional<MapAction> fromActionMap(Map<String, Object> map) {
        Object rawType = map.get("type");
        if (rawType == null) {
            return Optional.empty();
        }
        try {
            MapActionType type = MapActionType.valueOf(rawType.toString());
            String label = String.valueOf(map.getOrDefault("label", ""));
            Object rawPayload = map.get("payload");
            Map<String, Object> payload = rawPayload instanceof Map<?, ?> payloadMap
                    ? (Map<String, Object>) payloadMap
                    : Map.of();
            return Optional.of(new MapAction(type, label, payload));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private static LlmProviderType parseProvider(String rawProvider) {
        if (rawProvider == null || rawProvider.isBlank()) {
            return null;
        }
        try {
            return LlmProviderType.valueOf(rawProvider);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
