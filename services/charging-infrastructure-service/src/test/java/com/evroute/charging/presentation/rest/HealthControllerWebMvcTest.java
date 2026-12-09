package com.evroute.charging.presentation.rest;

import com.evroute.charging.application.dto.HealthStatusResult;
import com.evroute.charging.application.usecase.GetHealthUseCase;
import com.evroute.charging.common.error.CommonErrorCode;
import com.evroute.charging.common.error.DomainException;
import com.evroute.charging.infrastructure.config.TraceIdFilter;
import com.evroute.charging.presentation.rest.mapper.ReferenceDataRestMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = HealthController.class)
@Import({ReferenceDataRestMapper.class, GlobalExceptionHandler.class, TraceIdFilter.class})
class HealthControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetHealthUseCase getHealthUseCase;

    @Test
    void getHealth_shouldReturn200WithOpenApiFieldsOnBothApiV1AndRootAlias() throws Exception {
        Instant timestamp = Instant.parse("2026-12-01T10:15:30Z");
        when(getHealthUseCase.execute()).thenReturn(
                new HealthStatusResult("ok", "charging-infrastructure-service", timestamp)
        );

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.service").value("charging-infrastructure-service"))
                .andExpect(jsonPath("$.timestamp").value("2026-12-01T10:15:30Z"));

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void getHealth_shouldReturn503ProblemDetails_whenServiceUnavailable() throws Exception {
        when(getHealthUseCase.execute()).thenThrow(
                new DomainException(CommonErrorCode.SERVICE_UNAVAILABLE, "Database unavailable")
        );

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.traceId").isNotEmpty());
    }
}
