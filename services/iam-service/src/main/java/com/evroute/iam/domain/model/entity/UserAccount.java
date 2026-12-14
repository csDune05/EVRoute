package com.evroute.iam.domain.model.entity;

import com.evroute.iam.common.constants.IamDefaults;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public record UserAccount(
        UUID id,
        String email,
        String passwordHash,
        String fullName,
        String phoneNumber,
        UserRole role,
        UserStatus status,
        Instant lastLoginAt,
        Instant createdAt,
        Instant updatedAt
) {

    public UserAccount {
        Objects.requireNonNull(id, "id must not be null");
        email = normalizeEmail(email);
        if (passwordHash == null || passwordHash.isBlank()) {
            throw DomainException.invalidField("passwordHash", "không được để trống");
        }
        fullName = normalizeRequiredText(fullName, "fullName", IamDefaults.MAX_FULL_NAME_LENGTH);
        phoneNumber = normalizeOptionalText(phoneNumber, "phoneNumber", IamDefaults.MAX_PHONE_NUMBER_LENGTH);
        Objects.requireNonNull(role, "role must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    public UserAccount withProfileUpdated(String newFullName, String newPhoneNumber, Instant now) {
        return new UserAccount(
                id,
                email,
                passwordHash,
                newFullName,
                newPhoneNumber,
                role,
                status,
                lastLoginAt,
                createdAt,
                now
        );
    }

    public UserAccount withPasswordHash(String newPasswordHash, Instant now) {
        return new UserAccount(
                id,
                email,
                newPasswordHash,
                fullName,
                phoneNumber,
                role,
                status,
                lastLoginAt,
                createdAt,
                now
        );
    }

    public UserAccount withLastLogin(Instant now) {
        return new UserAccount(
                id,
                email,
                passwordHash,
                fullName,
                phoneNumber,
                role,
                status,
                now,
                createdAt,
                now
        );
    }

    public UserAccount withStatus(UserStatus newStatus, Instant now) {
        return new UserAccount(
                id,
                email,
                passwordHash,
                fullName,
                phoneNumber,
                role,
                newStatus,
                lastLoginAt,
                createdAt,
                now
        );
    }

    public UserAccount withRole(UserRole newRole, Instant now) {
        return new UserAccount(
                id,
                email,
                passwordHash,
                fullName,
                phoneNumber,
                newRole,
                status,
                lastLoginAt,
                createdAt,
                now
        );
    }

    public static String normalizeEmail(String rawEmail) {
        if (rawEmail == null || rawEmail.isBlank()) {
            throw DomainException.invalidField("email", "không được để trống");
        }

        String normalized = rawEmail.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > IamDefaults.MAX_EMAIL_LENGTH || !normalized.contains("@")) {
            throw DomainException.invalidField("email", "định dạng email không hợp lệ");
        }

        return normalized;
    }

    private static String normalizeRequiredText(String raw, String field, int maxLength) {
        if (raw == null || raw.isBlank()) {
            throw DomainException.invalidField(field, "không được để trống");
        }

        String trimmed = raw.trim();
        if (trimmed.length() > maxLength) {
            throw DomainException.invalidField(field, "vượt quá độ dài tối đa " + maxLength + " ký tự");
        }

        return trimmed;
    }

    private static String normalizeOptionalText(String raw, String field, int maxLength) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        String trimmed = raw.trim();
        if (trimmed.length() > maxLength) {
            throw DomainException.invalidField(field, "vượt quá độ dài tối đa " + maxLength + " ký tự");
        }

        return trimmed;
    }
}
