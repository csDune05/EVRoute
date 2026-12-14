package com.evroute.iam.infrastructure.persistence.entity;

import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.model.entity.UserAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private UserStatus status;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static UserJpaEntity fromDomain(UserAccount account) {
        UserJpaEntity entity = new UserJpaEntity();
        entity.id = account.id();
        entity.email = account.email();
        entity.passwordHash = account.passwordHash();
        entity.fullName = account.fullName();
        entity.phoneNumber = account.phoneNumber();
        entity.role = account.role();
        entity.status = account.status();
        entity.lastLoginAt = account.lastLoginAt();
        entity.createdAt = account.createdAt();
        entity.updatedAt = account.updatedAt();

        return entity;
    }

    public UserAccount toDomain() {
        return new UserAccount(
                id,
                email,
                passwordHash,
                fullName,
                phoneNumber,
                role,
                status,
                lastLoginAt,
                createdAt,
                updatedAt
        );
    }
}
