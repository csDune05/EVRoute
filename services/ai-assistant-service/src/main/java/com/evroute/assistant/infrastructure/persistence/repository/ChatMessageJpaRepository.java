package com.evroute.assistant.infrastructure.persistence.repository;

import com.evroute.assistant.infrastructure.persistence.entity.ChatMessageJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatMessageJpaRepository extends JpaRepository<ChatMessageJpaEntity, UUID> {

    List<ChatMessageJpaEntity> findByConversationIdOrderByCreatedAtAsc(UUID conversationId);
}

