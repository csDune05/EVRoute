package com.evroute.assistant.infrastructure.persistence.repository;

import com.evroute.assistant.infrastructure.persistence.entity.ConversationJpaEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConversationJpaRepository extends JpaRepository<ConversationJpaEntity, UUID> {

    Optional<ConversationJpaEntity> findByIdAndUserId(UUID id, UUID userId);

    List<ConversationJpaEntity> findByUserIdOrderByUpdatedAtDesc(UUID userId, Pageable pageable);

    long deleteByIdAndUserId(UUID id, UUID userId);
}

