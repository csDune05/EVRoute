package com.evroute.iam.domain.model;

import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.UserStatus;
import com.evroute.iam.domain.enums.VehicleProfileCode;
import com.evroute.iam.domain.model.entity.FavoriteStation;
import com.evroute.iam.domain.model.entity.RefreshTokenSession;
import com.evroute.iam.domain.model.entity.UserAccount;
import com.evroute.iam.domain.model.entity.UserVehicle;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DomainModelsInvariantTest {

    private static final Instant BASE_TIME = Instant.parse("2026-12-14T10:00:00Z");

    @Test
    void userAccount_shouldNormalizeEmailAndRejectInvalidInputs() {
        UserAccount account = new UserAccount(
                UUID.randomUUID(),
                "  Admin@EVRoute.VN  ",
                "$2a$10$hashedPasswordValue",
                "  Nguyễn Văn A  ",
                "  0912345678 ",
                UserRole.ADMIN,
                UserStatus.ACTIVE,
                null,
                BASE_TIME,
                BASE_TIME
        );

        assertThat(account.email()).isEqualTo("admin@evroute.vn");
        assertThat(account.fullName()).isEqualTo("Nguyễn Văn A");
        assertThat(account.phoneNumber()).isEqualTo("0912345678");
        assertThat(account.isActive()).isTrue();
        assertThat(account.isAdmin()).isTrue();

        assertThatThrownBy(() -> UserAccount.normalizeEmail("invalid-email"))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void refreshTokenSession_shouldCheckExpirationAndRevocation() {
        RefreshTokenSession activeSession = new RefreshTokenSession(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "a".repeat(64),
                BASE_TIME.plusSeconds(3600),
                null,
                null,
                "Mozilla/5.0",
                BASE_TIME
        );

        assertThat(activeSession.isUsableAt(BASE_TIME.plusSeconds(100))).isTrue();
        assertThat(activeSession.isUsableAt(BASE_TIME.plusSeconds(3600))).isFalse();

        UUID replacementId = UUID.randomUUID();
        RefreshTokenSession revoked = activeSession.revoke(BASE_TIME.plusSeconds(60), replacementId);

        assertThat(revoked.isRevoked()).isTrue();
        assertThat(revoked.replacedByTokenId()).isEqualTo(replacementId);
        assertThat(revoked.isUsableAt(BASE_TIME.plusSeconds(100))).isFalse();
    }

    @Test
    void userVehicle_shouldRejectNonPositiveBatteryOrConsumption() {
        assertThatThrownBy(() -> new UserVehicle(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "VF 8",
                VehicleProfileCode.CAR,
                BigDecimal.ZERO,
                new BigDecimal("18.50"),
                "CCS2",
                true,
                BASE_TIME,
                BASE_TIME
        )).isInstanceOf(DomainException.class);

        assertThatThrownBy(() -> new UserVehicle(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "VF 8",
                VehicleProfileCode.CAR,
                new BigDecimal("87.70"),
                new BigDecimal("-1.00"),
                "CCS2",
                false,
                BASE_TIME,
                BASE_TIME
        )).isInstanceOf(DomainException.class);
    }

    @Test
    void favoriteStation_shouldTrimBlankNoteToNull() {
        FavoriteStation favorite = new FavoriteStation(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "   ",
                BASE_TIME
        );

        assertThat(favorite.note()).isNull();
    }
}
