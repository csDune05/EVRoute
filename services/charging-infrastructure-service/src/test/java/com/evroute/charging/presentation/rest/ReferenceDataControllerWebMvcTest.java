package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.dto.ListAdministrativeAreasQuery;
import com.evroute.charging.application.dto.ListOperatorsQuery;
import com.evroute.charging.application.usecase.ListAdministrativeAreasUseCase;
import com.evroute.charging.application.usecase.ListConnectorTypesUseCase;
import com.evroute.charging.application.usecase.ListOperatorsUseCase;
import com.evroute.charging.domain.model.entity.AdministrativeArea;
import com.evroute.charging.domain.model.entity.ConnectorType;
import com.evroute.charging.domain.model.entity.Operator;
import com.evroute.charging.infrastructure.config.TraceIdFilter;
import com.evroute.charging.presentation.rest.mapper.ReferenceDataRestMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ReferenceDataController.class)
@Import({ReferenceDataRestMapper.class, GlobalExceptionHandler.class, TraceIdFilter.class})
class ReferenceDataControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ListOperatorsUseCase listOperatorsUseCase;

    @MockitoBean
    private ListConnectorTypesUseCase listConnectorTypesUseCase;

    @MockitoBean
    private ListAdministrativeAreasUseCase listAdministrativeAreasUseCase;

    @Test
    void listOperators_shouldReturnOperatorsMatchingOpenApiSchema() throws Exception {
        UUID operatorId = UUID.fromString("ec6a61f3-4924-4a3d-9230-e4ea6415d979");
        when(listOperatorsUseCase.execute(new ListOperatorsQuery("Vin"))).thenReturn(
                List.of(new Operator(operatorId, "VinFast", "https://vgreen.net/vi", "1900232389"))
        );

        mockMvc.perform(get("/api/v1/operators").param("q", "Vin"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(operatorId.toString()))
                .andExpect(jsonPath("$[0].name").value("VinFast"))
                .andExpect(jsonPath("$[0].websiteUrl").value("https://vgreen.net/vi"))
                .andExpect(jsonPath("$[0].phoneNumber").value("1900232389"));
    }

    @Test
    void listOperators_shouldReturn400ProblemDetails_whenQueryIsBlank() throws Exception {
        mockMvc.perform(get("/api/v1/operators").param("q", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("q"));
    }

    @Test
    void listConnectorTypes_shouldReturnConnectorTypesList() throws Exception {
        when(listConnectorTypesUseCase.execute()).thenReturn(
                List.of(new ConnectorType(1, "CCS2", "CCS Combo 2", null))
        );

        mockMvc.perform(get("/api/v1/connector-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].code").value("CCS2"))
                .andExpect(jsonPath("$[0].displayName").value("CCS Combo 2"))
                .andExpect(jsonPath("$[0].description").isEmpty());
    }

    @Test
    void listAdministrativeAreas_shouldDefaultActiveOnlyTrueAndSupportFiltering() throws Exception {
        when(listAdministrativeAreasUseCase.execute(new ListAdministrativeAreasQuery("Hà Nội", true)))
                .thenReturn(List.of(new AdministrativeArea(12, "LONG_BIEN", "Long Biên", "Hà Nội", "DISTRICT", true)));

        mockMvc.perform(get("/api/v1/administrative-areas").param("cityName", "Hà Nội"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(12))
                .andExpect(jsonPath("$[0].code").value("LONG_BIEN"))
                .andExpect(jsonPath("$[0].name").value("Long Biên"))
                .andExpect(jsonPath("$[0].cityName").value("Hà Nội"))
                .andExpect(jsonPath("$[0].areaType").value("DISTRICT"))
                .andExpect(jsonPath("$[0].active").value(true));
    }

    @Test
    void listAdministrativeAreas_shouldReturn400_whenCityNameIsBlank() throws Exception {
        mockMvc.perform(get("/api/v1/administrative-areas").param("cityName", ""))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.errors[0].field").value("cityName"));
    }
}
