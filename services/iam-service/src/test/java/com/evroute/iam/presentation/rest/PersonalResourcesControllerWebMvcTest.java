package com.evroute.iam.presentation.rest;

import com.evroute.iam.application.usecase.CreateMyVehicleUseCase;
import com.evroute.iam.application.usecase.DeleteMyVehicleUseCase;
import com.evroute.iam.application.usecase.ListMyFavoriteStationsUseCase;
import com.evroute.iam.application.usecase.ListMyVehiclesUseCase;
import com.evroute.iam.application.usecase.RemoveFavoriteStationUseCase;
import com.evroute.iam.application.usecase.SaveFavoriteStationUseCase;
import com.evroute.iam.application.usecase.UpdateMyVehicleUseCase;
import com.evroute.iam.common.constants.IdentityHeaderConstants;
import com.evroute.iam.domain.enums.UserRole;
import com.evroute.iam.domain.enums.VehicleProfileCode;
import com.evroute.iam.domain.model.entity.FavoriteStation;
import com.evroute.iam.domain.model.entity.UserVehicle;
import com.evroute.iam.infrastructure.config.TraceIdFilter;
import com.evroute.iam.presentation.rest.mapper.AuthRestMapper;
import com.evroute.iam.presentation.rest.mapper.PersonalResourcesRestMapper;
import com.evroute.iam.presentation.rest.mapper.RequestActorResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {UserVehicleController.class, UserFavoriteStationController.class})
@Import({
        AuthRestMapper.class,
        PersonalResourcesRestMapper.class,
        RequestActorResolver.class,
        GlobalExceptionHandler.class,
        TraceIdFilter.class
})
class PersonalResourcesControllerWebMvcTest {

    private static final Instant NOW = Instant.parse("2026-12-14T12:00:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ListMyVehiclesUseCase listMyVehiclesUseCase;

    @MockitoBean
    private CreateMyVehicleUseCase createMyVehicleUseCase;

    @MockitoBean
    private UpdateMyVehicleUseCase updateMyVehicleUseCase;

    @MockitoBean
    private DeleteMyVehicleUseCase deleteMyVehicleUseCase;

    @MockitoBean
    private ListMyFavoriteStationsUseCase listMyFavoriteStationsUseCase;

    @MockitoBean
    private SaveFavoriteStationUseCase saveFavoriteStationUseCase;

    @MockitoBean
    private RemoveFavoriteStationUseCase removeFavoriteStationUseCase;

    @Test
    void vehiclesEndpoints_shouldRequireAuthAndCreateVehicle() throws Exception {
        mockMvc.perform(get("/api/v1/users/me/vehicles"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));

        UUID userId = UUID.randomUUID();
        UUID vehicleId = UUID.randomUUID();
        UserVehicle vehicle = new UserVehicle(
                vehicleId,
                userId,
                "VF 8 Plus",
                VehicleProfileCode.CAR,
                new BigDecimal("87.70"),
                new BigDecimal("18.50"),
                "CCS2",
                true,
                NOW,
                NOW
        );
        when(createMyVehicleUseCase.execute(any())).thenReturn(vehicle);
        when(listMyVehiclesUseCase.execute(userId)).thenReturn(List.of(vehicle));

        mockMvc.perform(post("/api/v1/users/me/vehicles")
                        .header(IdentityHeaderConstants.USER_ID_HEADER, userId.toString())
                        .header(IdentityHeaderConstants.USER_ROLE_HEADER, UserRole.USER.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nickname": "VF 8 Plus",
                                  "vehicleProfileCode": "CAR",
                                  "batteryCapacityKwh": 87.70,
                                  "consumptionKwhPer100km": 18.50,
                                  "preferredConnectorCode": "CCS2",
                                  "isDefault": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(vehicleId.toString()))
                .andExpect(jsonPath("$.nickname").value("VF 8 Plus"))
                .andExpect(jsonPath("$.isDefault").value(true));

        mockMvc.perform(get("/api/v1/users/me/vehicles")
                        .header(IdentityHeaderConstants.USER_ID_HEADER, userId.toString())
                        .header(IdentityHeaderConstants.USER_ROLE_HEADER, UserRole.USER.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].vehicleProfileCode").value("CAR"));
    }

    @Test
    void favoritesEndpoints_shouldSupportOptionalBodyAndDelete() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID stationId = UUID.randomUUID();
        when(saveFavoriteStationUseCase.execute(any())).thenReturn(
                new FavoriteStation(userId, stationId, null, NOW)
        );

        mockMvc.perform(put("/api/v1/users/me/favorites/" + stationId)
                        .header(IdentityHeaderConstants.USER_ID_HEADER, userId.toString())
                        .header(IdentityHeaderConstants.USER_ROLE_HEADER, UserRole.USER.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stationId").value(stationId.toString()));

        mockMvc.perform(delete("/api/v1/users/me/favorites/" + stationId)
                        .header(IdentityHeaderConstants.USER_ID_HEADER, userId.toString())
                        .header(IdentityHeaderConstants.USER_ROLE_HEADER, UserRole.USER.name()))
                .andExpect(status().isNoContent());

        verify(removeFavoriteStationUseCase).execute(userId, stationId);
    }
}
