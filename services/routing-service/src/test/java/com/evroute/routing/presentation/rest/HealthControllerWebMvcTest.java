package com.evroute.routing.presentation.rest;

import com.evroute.routing.application.dto.HealthStatusResult;
import com.evroute.routing.application.usecase.GetHealthUseCase;
import com.evroute.routing.common.constants.TraceConstants;
import com.evroute.routing.common.error.CommonErrorCode;
import com.evroute.routing.common.error.DomainException;
import com.evroute.routing.infrastructure.config.TraceIdFilter;
import com.evroute.routing.presentation.rest.mapper.RoutingReferenceRestMapper;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = HealthController.class)
@Import({RoutingReferenceRestMapper.class, GlobalExceptionHandler.class, TraceIdFilter.class})
class HealthControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetHealthUseCase getHealthUseCase;

    @Test
    void getHealth_shouldReturn200WithOpenApiFieldsOnBothApiV1AndRootAlias() throws Exception {
        Instant timestamp = Instant.parse("2026-12-11T10:15:30Z");
        when(getHealthUseCase.execute()).thenReturn(
                new HealthStatusResult("ok", "routing-service", timestamp)
        );

        mockMvc.perform(get("/api/v1/health").header(TraceConstants.TRACE_ID_HEADER, "trace-health-01"))
                .andExpect(status().isOk())
                .andExpect(header().string(TraceConstants.TRACE_ID_HEADER, "trace-health-01"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.service").value("routing-service"))
                .andExpect(jsonPath("$.timestamp").value("2026-12-11T10:15:30Z"));

        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(header().exists(TraceConstants.TRACE_ID_HEADER))
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void getHealth_shouldReturn503ProblemDetails_whenServiceUnavailable() throws Exception {
        when(getHealthUseCase.execute()).thenThrow(
                new DomainException(CommonErrorCode.SERVICE_UNAVAILABLE, "Routing DB unavailable")
        );

        mockMvc.perform(get("/api/v1/health").header(TraceConstants.TRACE_ID_HEADER, "trace-health-503"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.traceId").value("trace-health-503"));
    }
}
