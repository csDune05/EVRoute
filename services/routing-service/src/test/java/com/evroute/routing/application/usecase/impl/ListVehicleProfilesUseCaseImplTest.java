package com.evroute.routing.application.usecase.impl;

import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.domain.port.out.VehicleProfileQueryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListVehicleProfilesUseCaseImplTest {

    @Mock
    private VehicleProfileQueryPort vehicleProfileQueryPort;

    @Test
    void execute_shouldReturnActiveVehicleProfilesInOrder() {
        List<VehicleProfile> expected = List.of(
                new VehicleProfile((short) 1, VehicleProfileCode.CAR, "Ô tô", true),
                new VehicleProfile((short) 2, VehicleProfileCode.MOTORCYCLE, "Xe máy", true)
        );
        when(vehicleProfileQueryPort.findActiveProfiles()).thenReturn(expected);
        ListVehicleProfilesUseCaseImpl useCase = new ListVehicleProfilesUseCaseImpl(vehicleProfileQueryPort);

        List<VehicleProfile> actual = useCase.execute();

        assertThat(actual).containsExactlyElementsOf(expected);
    }

    @Test
    void execute_shouldReturnEmptyList_whenNoActiveProfilesExist() {
        when(vehicleProfileQueryPort.findActiveProfiles()).thenReturn(List.of());
        ListVehicleProfilesUseCaseImpl useCase = new ListVehicleProfilesUseCaseImpl(vehicleProfileQueryPort);

        List<VehicleProfile> actual = useCase.execute();

        assertThat(actual).isEmpty();
    }
}
