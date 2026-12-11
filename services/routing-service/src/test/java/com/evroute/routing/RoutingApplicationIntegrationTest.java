package com.evroute.routing;

import com.evroute.routing.application.dto.HealthStatusResult;
import com.evroute.routing.application.usecase.GetHealthUseCase;
import com.evroute.routing.application.usecase.ListVehicleProfilesUseCase;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("integration")
@SpringBootTest
@TestPropertySource(properties = {
        "spring.kafka.listener.auto-startup=false"
})
class RoutingApplicationIntegrationTest {

    @Autowired
    private GetHealthUseCase getHealthUseCase;

    @Autowired
    private ListVehicleProfilesUseCase listVehicleProfilesUseCase;

    @Test
    void contextLoadsAndReadsLiveRoutingDatabase() {
        HealthStatusResult health = getHealthUseCase.execute();
        List<VehicleProfile> profiles = listVehicleProfilesUseCase.execute();

        assertThat(health.status()).isEqualTo("ok");
        assertThat(health.service()).isEqualTo("routing-service");
        assertThat(profiles)
                .extracting(VehicleProfile::code)
                .containsExactly(VehicleProfileCode.CAR, VehicleProfileCode.MOTORCYCLE);
    }
}
