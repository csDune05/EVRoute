package com.evroute.routing.presentation.rest;

import com.evroute.routing.application.usecase.ListVehicleProfilesUseCase;
import com.evroute.routing.common.constants.TraceConstants;
import com.evroute.routing.domain.enums.VehicleProfileCode;
import com.evroute.routing.domain.model.entity.VehicleProfile;
import com.evroute.routing.infrastructure.config.TraceIdFilter;
import com.evroute.routing.presentation.rest.mapper.RoutingReferenceRestMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = VehicleProfileController.class)
@Import({RoutingReferenceRestMapper.class, GlobalExceptionHandler.class, TraceIdFilter.class})
class VehicleProfileControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ListVehicleProfilesUseCase listVehicleProfilesUseCase;

    @Test
    void listVehicleProfiles_shouldReturn200WithCarAndMotorcycleProfiles() throws Exception {
        when(listVehicleProfilesUseCase.execute()).thenReturn(List.of(
                new VehicleProfile((short) 1, VehicleProfileCode.CAR, "Ô tô", true),
                new VehicleProfile((short) 2, VehicleProfileCode.MOTORCYCLE, "Xe máy", true)
        ));

        mockMvc.perform(get("/api/v1/vehicle-profiles"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].code").value("CAR"))
                .andExpect(jsonPath("$[0].name").value("Ô tô"))
                .andExpect(jsonPath("$[0].active").value(true))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].code").value("MOTORCYCLE"))
                .andExpect(jsonPath("$[1].name").value("Xe máy"))
                .andExpect(jsonPath("$[1].active").value(true));
    }

    @Test
    void listVehicleProfiles_shouldReturn500ProblemDetailsWithoutLeakingInternalMessage() throws Exception {
        when(listVehicleProfilesUseCase.execute()).thenThrow(new IllegalStateException("secret sql detail"));

        mockMvc.perform(get("/api/v1/vehicle-profiles")
                        .header(TraceConstants.TRACE_ID_HEADER, "trace-vp-500"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.traceId").value("trace-vp-500"))
                .andExpect(jsonPath("$.detail").value("Server gặp lỗi ngoài dự kiến."));
    }
}
