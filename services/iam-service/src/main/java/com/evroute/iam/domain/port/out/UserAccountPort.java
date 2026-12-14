package com.evroute.iam.domain.port.out;

import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.model.entity.UserAccount;

import java.util.Optional;
import java.util.UUID;

public interface UserAccountPort {

    boolean existsByEmail(String normalizedEmail);

    boolean existsByRole(UserRole role);

    Optional<UserAccount> findById(UUID userId);

    Optional<UserAccount> findByEmail(String normalizedEmail);

    UserAccount save(UserAccount account);
}
