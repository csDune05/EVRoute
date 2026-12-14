package com.evroute.iam.infrastructure.persistence.adapter;

import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.port.out.UserAccountPort;
import com.evroute.iam.infrastructure.persistence.entity.UserJpaEntity;
import com.evroute.iam.infrastructure.persistence.repository.UserJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class UserAccountPersistenceAdapter implements UserAccountPort {

    private final UserJpaRepository userJpaRepository;

    @Override
    public boolean existsByEmail(String normalizedEmail) {
        return userJpaRepository.existsByEmail(normalizedEmail);
    }

    @Override
    public boolean existsByRole(UserRole role) {
        return userJpaRepository.existsByRole(role);
    }

    @Override
    public Optional<UserAccount> findById(UUID userId) {
        return userJpaRepository.findById(userId).map(UserJpaEntity::toDomain);
    }

    @Override
    public Optional<UserAccount> findByEmail(String normalizedEmail) {
        return userJpaRepository.findByEmail(normalizedEmail).map(UserJpaEntity::toDomain);
    }

    @Override
    public UserAccount save(UserAccount account) {
        UserJpaEntity saved = userJpaRepository.save(UserJpaEntity.fromDomain(account));

        return saved.toDomain();
    }
}
