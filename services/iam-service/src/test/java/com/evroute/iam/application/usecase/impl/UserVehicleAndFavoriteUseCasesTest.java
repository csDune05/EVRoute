package com.evroute.iam.application.usecase.impl;

import com.evroute.iam.application.dto.SaveFavoriteStationCommand;
import com.evroute.iam.application.dto.UpsertUserVehicleCommand;
import com.evroute.iam.common.error.DomainException;
import com.evroute.iam.domain.enums.VehicleProfileCode;
import com.evroute.iam.domain.error.IamErrorCode;
import com.evroute.iam.domain.model.entity.FavoriteStation;
import com.evroute.iam.domain.model.entity.UserVehicle;
import com.evroute.iam.domain.port.out.FavoriteStationPort;
import com.evroute.iam.domain.port.out.UserVehiclePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserVehicleAndFavoriteUseCasesTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-14T12:00:00Z");

    @Mock
    private UserVehiclePort userVehiclePort;

    @Mock
    private FavoriteStationPort favoriteStationPort;

    private CreateMyVehicleUseCaseImpl createVehicleUseCase;
    private UpdateMyVehicleUseCaseImpl updateVehicleUseCase;
    private DeleteMyVehicleUseCaseImpl deleteVehicleUseCase;
    private SaveFavoriteStationUseCaseImpl saveFavoriteUseCase;
    private RemoveFavoriteStationUseCaseImpl removeFavoriteUseCase;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        createVehicleUseCase = new CreateMyVehicleUseCaseImpl(userVehiclePort, clock);
        updateVehicleUseCase = new UpdateMyVehicleUseCaseImpl(userVehiclePort, clock);
        deleteVehicleUseCase = new DeleteMyVehicleUseCaseImpl(userVehiclePort);
        saveFavoriteUseCase = new SaveFavoriteStationUseCaseImpl(favoriteStationPort, clock);
        removeFavoriteUseCase = new RemoveFavoriteStationUseCaseImpl(favoriteStationPort);
    }

    @Test
    void createVehicle_shouldClearExistingDefaultBeforeSavingWhenIsDefaultTrue() {
        UUID userId = UUID.randomUUID();
        when(userVehiclePort.save(any(UserVehicle.class))).thenAnswer(inv -> inv.getArgument(0));

        UserVehicle created = createVehicleUseCase.execute(new UpsertUserVehicleCommand(
                userId,
                null,
                "VF 8 Plus",
                VehicleProfileCode.CAR,
                new BigDecimal("87.70"),
                new BigDecimal("18.50"),
                "CCS2",
                true
        ));

        InOrder order = inOrder(userVehiclePort);
        order.verify(userVehiclePort).clearDefaultByUserId(userId);
        order.verify(userVehiclePort).save(any(UserVehicle.class));
        assertThat(created.isDefault()).isTrue();
        assertThat(created.createdAt()).isEqualTo(FIXED_NOW);
    }

    @Test
    void updateAndDeleteVehicle_shouldEnforceOwnership() {
        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        when(userVehiclePort.findByIdAndUserId(vehicleId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> updateVehicleUseCase.execute(new UpsertUserVehicleCommand(
                userId,
                vehicleId,
                "VF 5",
                VehicleProfileCode.CAR,
                new BigDecimal("37.23"),
                new BigDecimal("13.00"),
                "CCS2",
                false
        )))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(IamErrorCode.VEHICLE_NOT_FOUND));

        assertThatThrownBy(() -> deleteVehicleUseCase.execute(userId, vehicleId))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> assertThat(((DomainException) ex).errorCode())
                        .isEqualTo(IamErrorCode.VEHICLE_NOT_FOUND));
    }

    @Test
    void saveFavorite_shouldPreserveOriginalCreatedAtWhenUpdatingNote() {
        UUID userId = UUID.randomUUID();
        UUID stationId = UUID.randomUUID();
        Instant earlier = FIXED_NOW.minusSeconds(7200);
        FavoriteStation existing = new FavoriteStation(userId, stationId, "Cũ", earlier);

        when(favoriteStationPort.findByUserIdAndStationId(userId, stationId))
                .thenReturn(Optional.of(existing));
        when(favoriteStationPort.save(any(FavoriteStation.class))).thenAnswer(inv -> inv.getArgument(0));

        FavoriteStation saved = saveFavoriteUseCase.execute(
                new SaveFavoriteStationCommand(userId, stationId, "Gần nhà")
        );

        assertThat(saved.createdAt()).isEqualTo(earlier);
        assertThat(saved.note()).isEqualTo("Gần nhà");

        removeFavoriteUseCase.execute(userId, stationId);
        verify(favoriteStationPort).deleteByUserIdAndStationId(userId, stationId);
    }
}
